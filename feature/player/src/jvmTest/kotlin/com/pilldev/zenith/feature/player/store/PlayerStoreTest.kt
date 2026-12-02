@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.player.store

import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.model.EpisodeSource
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
import com.pilldev.zenith.domain.testing.FakeProviderRegistry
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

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

    @BeforeTest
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

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `when LoadSources is processed with canonical anime it loads source and resolves URL`() =
        runTest(testDispatcher) {
            val anime = CanonicalAnimeFixtures.HORIMIYA
            repository.sourcesResult =
                SourceFetchResult(
                    sources =
                        listOf(
                            VideoSource(
                                name = "Crunchyroll Player",
                                translationName = "Crunchyroll",
                                translationType = TranslationType.DUB,
                                providerId = ProviderId("provider_a"),
                                episodes = listOf(EpisodeSource(number = 1, url = "https://cdn.example.com/ep1")),
                            ),
                        ),
                    hasFailures = false,
                )
            resolveEpisodeUrlUseCase.result =
                ResolutionResult.Success(
                    url = "https://cdn.example.com/horimiya-ep1.m3u8",
                    qualities = mapOf("1080p" to "https://cdn.example.com/horimiya-ep1.m3u8"),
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

            val state = store.state
            assertEquals(anime.id, state.animeId)
            assertEquals(1, state.currentEpisodeNumber)
            assertEquals("https://cdn.example.com/horimiya-ep1.m3u8", state.resolvedUrl)
            assertFalse(state.isLoading)
            assertNull(state.error)
        }

    @Test
    fun `when PreloadEpisode is requested it resolves and caches URL`() =
        runTest(testDispatcher) {
            val anime = CanonicalAnimeFixtures.NEVERLAND
            repository.sourcesResult =
                SourceFetchResult(
                    sources =
                        listOf(
                            VideoSource(
                                name = "Studio Band Player",
                                translationName = "Studio Band",
                                translationType = TranslationType.DUB,
                                providerId = ProviderId("provider_c"),
                                episodes =
                                    listOf(
                                        EpisodeSource(number = 1, url = "https://cdn.example.com/ep1"),
                                        EpisodeSource(number = 2, url = "https://cdn.example.com/ep2"),
                                    ),
                            ),
                        ),
                    hasFailures = false,
                )
            resolveEpisodeUrlUseCase.result =
                ResolutionResult.Success(
                    url = "https://cdn.example.com/neverland-ep2.mp4",
                    qualities = mapOf("1080p" to "https://cdn.example.com/neverland-ep2.mp4"),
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

            store.accept(PlayerStore.Intent.PreloadEpisode(2))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = store.state
            assertTrue(state.resolvedUrlsCache.containsKey(2))
            assertEquals("https://cdn.example.com/neverland-ep2.mp4", state.resolvedUrlsCache[2]?.url)
        }

    @Test
    fun `when error is received and dismissed state updates properly`() {
        assertNull(store.state.error)

        store.accept(PlayerStore.Intent.OnError("Connection lost"))
        assertEquals("Connection lost", store.state.error)

        store.accept(PlayerStore.Intent.DismissError)
        assertNull(store.state.error)
    }

    @Test
    fun `when UpdateAnime4kConfig is sent it updates store state`() {
        val config = com.pilldev.zenith.feature.player.model.Anime4kConfig(
            type = "Чёткость",
            mode = "Высокое",
            strength = 1.8f,
            debandEnabled = true,
        )
        store.accept(PlayerStore.Intent.UpdateAnime4kConfig(config))
        assertEquals(config, store.state.anime4kConfig)
    }

    @Test
    fun `when UpdatePosition is sent with isPausedOrEnded it immediately saves progress`() =
        runTest(testDispatcher) {
            val anime = CanonicalAnimeFixtures.HORIMIYA
            store.accept(
                PlayerStore.Intent.LoadSources(
                    animeId = anime.id,
                    animeName = anime.name,
                    russianName = anime.russian,
                    initialEpisode = 1,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            store.accept(
                PlayerStore.Intent.UpdatePosition(
                    position = 45000L,
                    duration = 120000L,
                    isPausedOrEnded = true,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val savedPos = playerSettingsManager.getPosition(anime.id, 1)
            val savedDur = playerSettingsManager.getDuration(anime.id, 1)
            assertEquals(45000L, savedPos)
            assertEquals(120000L, savedDur)
        }

    @Test
    fun `when provider availability changes then store updates subtitle and skip capabilities`() =
        runTest(testDispatcher) {
            val registry = FakeProviderRegistry()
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
                    providerRegistry = registry,
                )
            val customStore = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            // Default fake registry has no providers
            assertFalse(customStore.state.hasSubtitleProvider)
            assertFalse(customStore.state.hasSkipTimingsProvider)
        }

    @Test
    fun `when LoadSources has direct videoUrl it bypasses providers and emits PlayUrl immediately`() =
        runTest(testDispatcher) {
            repository.sourcesResult = SourceFetchResult(sources = emptyList(), hasFailures = false)
            val directUrl = "https://cdn.example.com/direct-deeplink.m3u8"

            store.labels.test {
                store.accept(
                    PlayerStore.Intent.LoadSources(
                        animeId = 77701,
                        animeName = "Sample Stream",
                        russianName = null,
                        initialEpisode = 2,
                        videoUrl = directUrl,
                    ),
                )
                testDispatcher.scheduler.advanceUntilIdle()

                val label = awaitItem()
                assertEquals(PlayerStore.Label.PlayUrl(directUrl, 77701, 2), label)

                val state = store.state
                assertEquals(directUrl, state.videoUrl)
                assertEquals(directUrl, state.resolvedUrl)
                assertEquals(2, state.currentEpisodeNumber)
                assertEquals(ProviderId("direct"), state.selectedPlayer?.providerId)
                assertFalse(state.isLoading)
                assertFalse(state.isResolving)
                assertNull(state.error)

                // Retry on direct stream also bypasses provider search and re-emits PlayUrl
                store.accept(PlayerStore.Intent.OnError("Transient network drop"))
                testDispatcher.scheduler.advanceUntilIdle()
                assertEquals("Transient network drop", store.state.error)

                store.accept(PlayerStore.Intent.Retry)
                testDispatcher.scheduler.advanceUntilIdle()

                val retryLabel = awaitItem()
                assertEquals(PlayerStore.Label.PlayUrl(directUrl, 77701, 2), retryLabel)
                assertEquals(directUrl, store.state.resolvedUrl)
                assertNull(store.state.error)
            }
        }
}
