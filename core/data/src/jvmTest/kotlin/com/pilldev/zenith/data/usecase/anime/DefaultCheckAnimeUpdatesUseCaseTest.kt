package com.pilldev.zenith.data.usecase.anime

import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithBookmarkDao
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.data.local.entity.BookmarkEntity
import com.pilldev.zenith.data.repository.NotificationSettingsRepositoryImpl
import com.pilldev.zenith.data.testing.FakeAppNotificationManager
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.AnimeUpdateEvent
import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.domain.model.RelatedAnime
import com.pilldev.zenith.domain.model.SourceFetchResult
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import com.pilldev.zenith.domain.testing.FakeAuthRepository
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DefaultCheckAnimeUpdatesUseCaseTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            encodeDefaults = true
        }

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = Dispatchers.Unconfined
            override val io: CoroutineDispatcher = Dispatchers.Unconfined
            override val default: CoroutineDispatcher = Dispatchers.Unconfined
            override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
        }

    private lateinit var database: ZenithDatabase
    private lateinit var bookmarkDao: ZenithBookmarkDao
    private lateinit var settingsDao: ZenithSettingsDao
    private lateinit var notificationSettingsRepository: NotificationSettingsRepositoryImpl

    private val authRepository = FakeAuthRepository()
    private val playerSettingsRepository = FakePlayerSettingsRepository()
    private val animeRepository = FakeAnimeRepository()

    private val fakeNotificationManager = FakeAppNotificationManager()
    private val notifiedEpisodes get() = fakeNotificationManager.newEpisodeEvents
    private val notifiedSeasons get() = fakeNotificationManager.newSeasonEvents

    private lateinit var useCase: DefaultCheckAnimeUpdatesUseCase

    @Before
    fun setup() {
        fakeNotificationManager.newEpisodeEvents.clear()
        fakeNotificationManager.newSeasonEvents.clear()

        database = createInMemoryTestDatabase()
        bookmarkDao = database.bookmarkDao()
        settingsDao = database.settingsDao()
        notificationSettingsRepository = NotificationSettingsRepositoryImpl(settingsDao, testAppDispatchers)

        useCase =
            DefaultCheckAnimeUpdatesUseCase(
                bookmarkDao = bookmarkDao,
                settingsDao = settingsDao,
                authRepository = authRepository,
                playerSettingsRepository = playerSettingsRepository,
                animeRepository = animeRepository,
                notificationSettingsRepository = notificationSettingsRepository,
                updateNotificationManager = fakeNotificationManager,
                appDispatchers = testAppDispatchers,
                json = json,
            )
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun checkNewEpisodes_detectsAiringEpisodeAndNotifiesWithAntiSpoilerResume() =
        runTest {
            val horimiya =
                Anime(
                    id = 54856,
                    name = "Horimiya: Piece",
                    russian = "Хоримия: Кусочек",
                    status = "ongoing",
                    episodes = 13,
                    episodesAired = 5,
                )
            bookmarkDao.insertBookmark(
                BookmarkEntity(
                    mediaId = horimiya.mediaId.value,
                    status = "watching",
                    animeJson = json.encodeToString(horimiya),
                    timestamp = 1000L,
                ),
            )

            animeRepository.getAnimeDetailsHandler = { if (it == 54856) horimiya else Anime(id = it, name = "") }
            authRepository.lastVoiceovers[54856] = "Crunchyroll"
            playerSettingsRepository.customLastWatchedEpisodes[54856] = 2
            animeRepository.sourcesResult =
                SourceFetchResult(
                    sources =
                        listOf(
                            VideoSource(
                                name = "Crunchyroll",
                                translationName = "Crunchyroll",
                                episodes = listOf(EpisodeSource(number = 5, url = "https://example.com/ep5")),
                            ),
                        ),
                    hasFailures = false,
                )
            animeRepository.relatedAnimes = emptyMap()

            val events = useCase()

            assertEquals(1, events.size)
            val epEvent = events[0] as AnimeUpdateEvent.NewEpisode
            assertEquals(5, epEvent.episodeNumber)
            assertEquals("Crunchyroll", epEvent.voiceover)
            assertEquals(3, epEvent.resumeEpisode) // Anti-spoiler: 2 + 1 = 3
            assertEquals(1, notifiedEpisodes.size)

            // Second run should suppress duplicate notification
            val secondEvents = useCase()
            assertEquals(0, secondEvents.size)
        }

    @Test
    fun checkNewSeasons_detectsSequelAndNotifies() =
        runTest {
            val neverland =
                Anime(
                    id = 37779,
                    name = "Yakusoku no Neverland",
                    russian = "Обещанный Неверленд",
                    status = "released",
                    episodes = 12,
                )
            bookmarkDao.insertBookmark(
                BookmarkEntity(
                    mediaId = neverland.mediaId.value,
                    status = "completed",
                    animeJson = json.encodeToString(neverland),
                    timestamp = 1000L,
                ),
            )

            val sequelAnime =
                Anime(
                    id = 39617,
                    name = "Yakusoku no Neverland 2nd Season",
                    russian = "Обещанный Неверленд 2",
                    status = "anons",
                )
            val related =
                RelatedAnime(
                    relation = "sequel",
                    relationRussian = "Продолжение",
                    anime = sequelAnime,
                )

            animeRepository.getAnimeDetailsHandler = { if (it == 37779) neverland else Anime(id = it, name = "") }
            animeRepository.relatedAnimes = mapOf(37779 to listOf(related))

            val events = useCase()

            assertEquals(1, events.size)
            val seasonEvent = events[0] as AnimeUpdateEvent.NewSeason
            assertEquals(39617, seasonEvent.sequelAnime.id)
            assertFalse(seasonEvent.isAiring)
            assertEquals(1, notifiedSeasons.size)

            // Repeat check should suppress duplicate notification
            val secondEvents = useCase()
            assertEquals(0, secondEvents.size)
        }

    @Test
    fun checkNewEpisodes_ignoresDroppedAnime() =
        runTest {
            val bocchi =
                Anime(
                    id = 47917,
                    name = "Bocchi the Rock!",
                    russian = "Одинокий рокер!",
                    status = "ongoing",
                    episodesAired = 8,
                )
            bookmarkDao.insertBookmark(
                BookmarkEntity(
                    mediaId = bocchi.mediaId.value,
                    status = "dropped",
                    animeJson = json.encodeToString(bocchi),
                    timestamp = 1000L,
                ),
            )

            val events = useCase()
            assertEquals(0, events.size)
            assertEquals(0, notifiedEpisodes.size)
            assertEquals(0, notifiedSeasons.size)
        }

    @Test
    fun notificationsDisabled_skipsCheckCompletely() =
        runTest {
            notificationSettingsRepository.setNotificationsEnabled(false)

            val events = useCase()
            assertTrue(events.isEmpty())
            assertEquals(0, notifiedEpisodes.size)
            assertEquals(0, notifiedSeasons.size)
        }
}
