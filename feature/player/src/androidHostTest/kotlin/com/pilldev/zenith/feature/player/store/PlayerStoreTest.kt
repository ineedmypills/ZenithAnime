@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.player.store

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class PlayerStoreTest {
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

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        val factory =
            PlayerStoreFactory(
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

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `when LoadSources is processed it updates malId and sources`() =
        runTest(testDispatcher) {
            val catalogId = 12345
            val animeName = "Test Anime"
            val russianName = "Тестовое аниме"

            repository.getMalIdHandler = { _, _, _ -> 999 }
            repository.sourcesHandler = { _, _, _ ->
                SourceFetchResult(
                    sources =
                        listOf(
                            VideoSource(
                                name = "ProviderAPlayer",
                                translationName = "Dubbing Team",
                                translationType = TranslationType.DUB,
                                providerId = ProviderId("provider_a"),
                                episodes = listOf(EpisodeSource(number = 1, url = "https://example.com/episode1")),
                            ),
                        ),
                    hasFailures = false,
                )
            }

            resolveEpisodeUrlUseCase.result =
                ResolutionResult.Success(
                    url = "https://resolved.com/video.mp4",
                    qualities = mapOf("1080p" to "https://resolved.com/video.mp4"),
                    resolution = "1080p",
                )

            store.accept(
                PlayerStore.Intent.LoadSources(
                    animeId = catalogId,
                    animeName = animeName,
                    russianName = russianName,
                    initialEpisode = 1,
                    kind = "tv",
                    status = "ongoing",
                    totalEpisodes = 12,
                    episodesAired = 6,
                ),
            )

            testScheduler.advanceUntilIdle()

            val state = store.state
            assertEquals(999, state.malId)
            assertEquals(PlaybackMode.STREAMING, state.playbackMode)
            assertEquals("Dubbing Team", state.selectedTranslation?.name)
            assertEquals("ProviderAPlayer", state.selectedPlayer?.name)
            assertEquals(1, state.currentEpisodeNumber)
            assertEquals("https://resolved.com/video.mp4", state.resolvedUrl)
            assertEquals(false, state.isLoading)
            assertEquals(null, state.error)
        }

    @Test
    fun `when LoadSources fails to find sources it updates state with error`() =
        runTest(testDispatcher) {
            val catalogId = 12345
            val animeName = "Test Anime"
            val russianName = "Тестовое аниме"

            repository.getMalIdHandler = { _, _, _ -> 999 }
            repository.sourcesHandler = { _, _, _ ->
                SourceFetchResult(
                    sources = emptyList(),
                    hasFailures = false,
                )
            }

            store.accept(
                PlayerStore.Intent.LoadSources(
                    animeId = catalogId,
                    animeName = animeName,
                    russianName = russianName,
                    initialEpisode = 1,
                    kind = "tv",
                    status = "ongoing",
                    totalEpisodes = 12,
                    episodesAired = 6,
                ),
            )

            testScheduler.advanceUntilIdle()

            val state = store.state
            assertEquals(999, state.malId)
            assertEquals(true, state.error?.contains("Источники не найдены") == true)
            assertEquals(false, state.isLoading)
        }

    @Test
    fun `when PreloadEpisode is processed successfully it adds to cache`() =
        runTest(testDispatcher) {
            val nextEpisode = 2
            val videoSource =
                VideoSource(
                    name = "ProviderAPlayer",
                    translationName = "Dubbing Team",
                    translationType = TranslationType.DUB,
                    providerId = ProviderId("provider_a"),
                    episodes =
                        listOf(
                            EpisodeSource(number = 1, url = "https://example.com/episode1"),
                            EpisodeSource(number = 2, url = "https://example.com/episode2"),
                        ),
                )

            val catalogId = 12345
            val animeName = "Test Anime"
            val russianName = "Тестовое аниме"

            repository.getMalIdHandler = { _, _, _ -> 999 }
            repository.sourcesHandler = { _, _, _ ->
                SourceFetchResult(
                    sources = listOf(videoSource),
                    hasFailures = false,
                )
            }
            resolveEpisodeUrlUseCase.result =
                ResolutionResult.Success(
                    url = "https://resolved.com/video2.mp4",
                    qualities = mapOf("1080p" to "https://resolved.com/video2.mp4"),
                    resolution = "1080p",
                )

            store.accept(
                PlayerStore.Intent.LoadSources(
                    animeId = catalogId,
                    animeName = animeName,
                    russianName = russianName,
                    initialEpisode = 1,
                ),
            )
            testScheduler.advanceUntilIdle()

            store.accept(PlayerStore.Intent.PreloadEpisode(nextEpisode))
            testScheduler.advanceUntilIdle()

            val state = store.state
            assertEquals(true, state.resolvedUrlsCache.containsKey(nextEpisode))
            assertEquals("https://resolved.com/video2.mp4", state.resolvedUrlsCache[nextEpisode]?.url)
            assertEquals(true, state.failedPreloads.isEmpty())
        }

    @Test
    fun `when PreloadEpisode fails it adds to failedPreloads`() =
        runTest(testDispatcher) {
            val nextEpisode = 2
            val videoSource =
                VideoSource(
                    name = "ProviderAPlayer",
                    translationName = "Dubbing Team",
                    translationType = TranslationType.DUB,
                    providerId = ProviderId("provider_a"),
                    episodes = listOf(EpisodeSource(1, "https://example.com/ep1"), EpisodeSource(2, "https://example.com/ep2")),
                )

            val catalogId = 12345
            val animeName = "Test Anime"
            val russianName = "Тестовое аниме"

            repository.getMalIdHandler = { _, _, _ -> 999 }
            repository.sourcesHandler = { _, _, _ -> SourceFetchResult(listOf(videoSource), false) }
            resolveEpisodeUrlUseCase.result = ResolutionResult.Error("Failed to resolve")

            store.accept(
                PlayerStore.Intent.LoadSources(
                    animeId = catalogId,
                    animeName = animeName,
                    russianName = russianName,
                    initialEpisode = 1,
                ),
            )
            testScheduler.advanceUntilIdle()

            store.accept(PlayerStore.Intent.PreloadEpisode(nextEpisode))
            testScheduler.advanceUntilIdle()

            val state = store.state
            assertEquals(false, state.resolvedUrlsCache.containsKey(nextEpisode))
            assertEquals(true, state.failedPreloads.contains(nextEpisode))
        }
}
