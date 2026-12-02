@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.player.store

import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.ResolutionResult
import com.pilldev.zenith.domain.model.SourceFetchResult
import com.pilldev.zenith.domain.model.TranslationType
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import com.pilldev.zenith.domain.testing.FakeAnimeSkipManager
import com.pilldev.zenith.domain.testing.FakeAuthRepository
import com.pilldev.zenith.domain.testing.FakeDownloadRepository
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.domain.testing.FakeResolveEpisodeUrlUseCase
import com.pilldev.zenith.domain.testing.FakeTorrentClient
import com.pilldev.zenith.domain.usecase.player.GroupSourcesUseCase
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayerStoreAdvancedTest {
    private val testDispatcher = StandardTestDispatcher()
    private val repository = FakeAnimeRepository()
    private val authManager = FakeAuthRepository()
    private val playerSettingsManager = FakePlayerSettingsRepository()
    private val torrentEngine = FakeTorrentClient()
    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }
    private val groupSourcesUseCase = GroupSourcesUseCase(playerSettingsManager, testAppDispatchers)
    private val resolveEpisodeUrlUseCase = FakeResolveEpisodeUrlUseCase()
    private val animeSkipManager = FakeAnimeSkipManager()
    private val downloadRepository = FakeDownloadRepository()

    private lateinit var store: PlayerStore

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val factory = PlayerStoreFactory(
            storeFactory = DefaultStoreFactory(),
            repository = repository,
            authManager = authManager,
            playerSettingsManager = playerSettingsManager,
            downloadRepository = downloadRepository,
            torrentEngine = torrentEngine,
            groupSourcesUseCase = groupSourcesUseCase,
            resolveEpisodeUrlUseCase = resolveEpisodeUrlUseCase,
            animeSkipManager = animeSkipManager,
            appDispatchers = testAppDispatchers,
        )
        store = factory.create()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testSelectEpisodeSwitchesEpisodeAndResolvesUrl() =
        runTest(testDispatcher) {
            val anime = CanonicalAnimeFixtures.HORIMIYA
            val ep1Source = EpisodeSource(number = 1, url = "https://cdn.example.com/ep1")
            val ep2Source = EpisodeSource(number = 2, url = "https://cdn.example.com/ep2")
            repository.sourcesResult = SourceFetchResult(
                sources = listOf(
                    VideoSource(
                        name = "Crunchyroll Player",
                        translationName = "Crunchyroll",
                        translationType = TranslationType.DUB,
                        providerId = ProviderId("provider_a"),
                        episodes = listOf(ep1Source, ep2Source),
                    ),
                ),
                hasFailures = false,
            )
            resolveEpisodeUrlUseCase.result = ResolutionResult.Success(
                url = "https://cdn.example.com/ep1.m3u8",
                qualities = mapOf("1080p" to "https://cdn.example.com/ep1.m3u8"),
                resolution = "1080p",
            )

            store.accept(
                PlayerStore.Intent.LoadSources(
                    animeId = anime.id,
                    animeName = anime.name,
                    russianName = anime.russian,
                    initialEpisode = 1,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(1, store.state.currentEpisodeNumber)

            // Now user selects Episode 2
            resolveEpisodeUrlUseCase.result = ResolutionResult.Success(
                url = "https://cdn.example.com/ep2.m3u8",
                qualities = mapOf("1080p" to "https://cdn.example.com/ep2.m3u8"),
                resolution = "1080p",
            )
            store.accept(PlayerStore.Intent.SelectEpisode(2))
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(2, store.state.currentEpisodeNumber)
            assertEquals("https://cdn.example.com/ep2.m3u8", store.state.resolvedUrl)
            assertFalse(store.state.isLoading)
        }

    @Test
    fun testSelectQualityUpdatesResolvedUrlPreservingPosition() =
        runTest(testDispatcher) {
            val anime = CanonicalAnimeFixtures.HORIMIYA
            repository.sourcesResult = SourceFetchResult(
                sources = listOf(
                    VideoSource(
                        name = "ProviderA",
                        translationName = "AnimeVost",
                        translationType = TranslationType.DUB,
                        providerId = ProviderId("provider_a"),
                        episodes = listOf(EpisodeSource(number = 1, url = "https://cdn.example.com/ep1")),
                    ),
                ),
                hasFailures = false,
            )
            resolveEpisodeUrlUseCase.result = ResolutionResult.Success(
                url = "https://cdn.example.com/360.m3u8",
                qualities = mapOf(
                    "360p" to "https://cdn.example.com/360.m3u8",
                    "720p" to "https://cdn.example.com/720.m3u8",
                    "1080p" to "https://cdn.example.com/1080.m3u8",
                ),
                resolution = "360p",
            )

            store.accept(
                PlayerStore.Intent.LoadSources(
                    animeId = anime.id,
                    animeName = anime.name,
                    russianName = anime.russian,
                    initialEpisode = 1,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals("https://cdn.example.com/360.m3u8", store.state.resolvedUrl)

            // User switches quality to 1080p preserving position
            store.accept(
                PlayerStore.Intent.ChangeQuality(
                    resolution = "1080p",
                    url = "https://cdn.example.com/1080.m3u8",
                    currentPositionMs = 42000L,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("https://cdn.example.com/1080.m3u8", store.state.resolvedUrl)
            assertEquals("1080p", store.state.resolvedResolution)
            assertEquals(42000L, store.state.startPositionMs)
        }

    @Test
    fun testPlayModeLoadsTorrentsWhenConfigured() =
        runTest(testDispatcher) {
            assertEquals(PlaybackMode.STREAMING, store.state.playbackMode)

            val anime = CanonicalAnimeFixtures.HORIMIYA
            playerSettingsManager.setPlaybackMode(PlaybackMode.TORRENTS)

            val torrentSource = VideoSource(
                name = "TrackerA 1080p",
                translationName = "Original Sub",
                translationType = TranslationType.SUB,
                providerId = ProviderId("torrent"),
                episodes = listOf(EpisodeSource(number = 1, url = "magnet:?xt=urn:btih:test")),
            )
            repository.sourcesResult = SourceFetchResult(
                sources = listOf(torrentSource),
                hasFailures = false,
            )

            store.accept(
                PlayerStore.Intent.LoadSources(
                    animeId = anime.id,
                    animeName = anime.name,
                    russianName = anime.russian,
                    initialEpisode = 1,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(PlaybackMode.TORRENTS, store.state.playbackMode)
            assertTrue(store.state.torrentSources.isNotEmpty())
        }

    @Test
    fun testReplayCurrentEpisodeResetsPosition() =
        runTest(testDispatcher) {
            val anime = CanonicalAnimeFixtures.HORIMIYA
            repository.sourcesResult = SourceFetchResult(
                sources = listOf(
                    VideoSource(
                        name = "ProviderA",
                        translationName = "AnimeVost",
                        translationType = TranslationType.DUB,
                        providerId = ProviderId("provider_a"),
                        episodes = listOf(EpisodeSource(number = 1, url = "https://cdn.example.com/ep1")),
                    ),
                ),
                hasFailures = false,
            )
            resolveEpisodeUrlUseCase.result = ResolutionResult.Success(
                url = "https://cdn.example.com/stream.m3u8",
                qualities = mapOf("1080p" to "https://cdn.example.com/stream.m3u8"),
                resolution = "1080p",
            )

            store.accept(
                PlayerStore.Intent.LoadSources(
                    animeId = anime.id,
                    animeName = anime.name,
                    russianName = anime.russian,
                    initialEpisode = 1,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            store.accept(PlayerStore.Intent.ReplayCurrentEpisode)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(0L, store.state.startPositionMs)
            assertFalse(store.state.isAnimeCompleted)
        }

    @Test
    fun testSelectTranslationEmitsPlayUrlLabel() =
        runTest(testDispatcher) {
            val anime = CanonicalAnimeFixtures.HORIMIYA
            val animeVostSource = VideoSource(
                name = "ProviderA",
                translationName = "AniDUB",
                translationType = TranslationType.VO,
                providerId = ProviderId("provider_a"),
                episodes = listOf(EpisodeSource(number = 1, url = "https://example.com/anidub_ep1")),
            )
            val sunDubSource = VideoSource(
                name = "ProviderA",
                translationName = "VoiceGroup & VOX-S",
                translationType = TranslationType.VO,
                providerId = ProviderId("provider_a"),
                episodes = listOf(EpisodeSource(number = 1, url = "https://example.com/voiceGroup_ep1")),
            )
            repository.sourcesResult = SourceFetchResult(
                sources = listOf(animeVostSource, sunDubSource),
                hasFailures = false,
            )
            resolveEpisodeUrlUseCase.result = ResolutionResult.Success(
                url = "https://cdn.example.com/voiceGroup_ep1.m3u8",
                qualities = mapOf("720p" to "https://cdn.example.com/voiceGroup_ep1.m3u8"),
                resolution = "720p",
            )

            store.accept(
                PlayerStore.Intent.LoadSources(
                    animeId = anime.id,
                    animeName = anime.name,
                    russianName = anime.russian,
                    initialEpisode = 1,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val targetGroup = store.state.translationGroups.find { it.name == "VoiceGroup & VOX-S" }
            kotlin.test.assertNotNull(targetGroup)

            store.labels.test {
                store.accept(PlayerStore.Intent.SelectTranslation(targetGroup, currentPositionMs = 5000L))
                testDispatcher.scheduler.advanceUntilIdle()

                val playLabel = awaitItem() as PlayerStore.Label.PlayUrl
                assertEquals("https://cdn.example.com/voiceGroup_ep1.m3u8", playLabel.url)
                assertEquals(1, playLabel.episodeNumber)
                assertEquals("VoiceGroup & VOX-S", store.state.selectedTranslation?.name)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
