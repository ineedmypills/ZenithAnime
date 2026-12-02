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
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ProviderToPlayerEndToEndIntegrationTest {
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
    fun testFullPipelineFromMultiBalancerAggregationToPlaybackAndTranslationSwitch() =
        runTest(testDispatcher) {
            val anime = CanonicalAnimeFixtures.HORIMIYA
            val providerAVoiceGroupEp1 = EpisodeSource(number = 1, url = "https://example.com/voice_group/ep1")
            val providerAVoiceGroupEp2 = EpisodeSource(number = 2, url = "https://example.com/voice_group/ep2")
            val providerBStudioBandEp1 = EpisodeSource(number = 1, url = "https://example.com/studioband/ep1")
            val providerCEp1 = EpisodeSource(number = 1, url = "https://example.com/al/ep1")

            val sunDubSource = VideoSource(
                name = "ProviderA Player",
                translationName = "VoiceGroup & VOX-S",
                translationType = TranslationType.DUB,
                providerId = ProviderId("provider_a"),
                episodes = listOf(providerAVoiceGroupEp1, providerAVoiceGroupEp2),
            )
            val studioBandSource = VideoSource(
                name = "ProviderB Player",
                translationName = "Studio Band (Студийная Банда)",
                translationType = TranslationType.DUB,
                providerId = ProviderId("provider_b"),
                episodes = listOf(providerBStudioBandEp1),
            )
            val providerCSource = VideoSource(
                name = "ProviderC Native",
                translationName = "ProviderC",
                translationType = TranslationType.VO,
                providerId = ProviderId("provider_c"),
                episodes = listOf(providerCEp1),
            )

            repository.sourcesResult = SourceFetchResult(
                sources = listOf(sunDubSource, studioBandSource, providerCSource),
                hasFailures = false,
            )

            resolveEpisodeUrlUseCase.result = ResolutionResult.Success(
                url = "https://stream.example.com/master.m3u8",
                qualities = mapOf("1080p" to "https://stream.example.com/1080.m3u8", "720p" to "https://stream.example.com/720.m3u8"),
                resolution = "1080p",
            )

            store.labels.test {
                // 1. Initial source loading
                store.accept(
                    PlayerStore.Intent.LoadSources(
                        animeId = anime.id,
                        animeName = anime.name,
                        russianName = anime.russian,
                        initialEpisode = 1,
                    ),
                )
                testDispatcher.scheduler.advanceUntilIdle()

                val firstPlayLabel = awaitItem()
                assertTrue(firstPlayLabel is PlayerStore.Label.PlayUrl)
                assertEquals(anime.id, firstPlayLabel.animeId)
                assertEquals(1, firstPlayLabel.episodeNumber)

                val stateAfterLoad = store.state
                assertEquals(3, stateAfterLoad.translationGroups.size)
                assertNotNull(stateAfterLoad.selectedTranslation)
                assertEquals("1080p", stateAfterLoad.resolvedResolution)

                // 2. Select VoiceGroup & VOX-S translation
                val sunDubGroup = stateAfterLoad.translationGroups.find { it.name.contains("VoiceGroup", ignoreCase = true) }
                assertNotNull(sunDubGroup)

                resolveEpisodeUrlUseCase.result = ResolutionResult.Success(
                    url = "https://stream.voice_group.example.com/1080.m3u8",
                    qualities = mapOf("1080p" to "https://stream.voice_group.example.com/1080.m3u8"),
                    resolution = "1080p",
                )

                store.accept(
                    PlayerStore.Intent.SelectTranslation(
                        translation = sunDubGroup,
                        currentPositionMs = 15000L,
                    ),
                )
                testDispatcher.scheduler.advanceUntilIdle()

                val sunDubPlayLabel = awaitItem()
                assertTrue(sunDubPlayLabel is PlayerStore.Label.PlayUrl)
                assertEquals("https://stream.voice_group.example.com/1080.m3u8", sunDubPlayLabel.url)

                // 3. Select Episode 2
                resolveEpisodeUrlUseCase.result = ResolutionResult.Success(
                    url = "https://stream.voice_group.example.com/ep2_1080.m3u8",
                    qualities = mapOf("1080p" to "https://stream.voice_group.example.com/ep2_1080.m3u8"),
                    resolution = "1080p",
                )

                store.accept(PlayerStore.Intent.SelectEpisode(episodeNumber = 2))
                testDispatcher.scheduler.advanceUntilIdle()

                val ep2PlayLabel = awaitItem()
                assertTrue(ep2PlayLabel is PlayerStore.Label.PlayUrl)
                assertEquals(2, ep2PlayLabel.episodeNumber)
                assertEquals(2, store.state.currentEpisodeNumber)
                assertEquals("https://stream.voice_group.example.com/ep2_1080.m3u8", store.state.resolvedUrl)
            }
        }

    @Test
    fun testQualitySwitchingPreservesPositionAndUpdatesStream() =
        runTest(testDispatcher) {
            val anime = CanonicalAnimeFixtures.BOCCHI
            val ep1 = EpisodeSource(number = 1, url = "https://example.com/bocchi/ep1")
            repository.sourcesResult = SourceFetchResult(
                sources = listOf(
                    VideoSource(
                        name = "ProviderC",
                        translationName = "ProviderC",
                        translationType = TranslationType.VO,
                        providerId = ProviderId("provider_c"),
                        episodes = listOf(ep1),
                    ),
                ),
                hasFailures = false,
            )

            resolveEpisodeUrlUseCase.result = ResolutionResult.Success(
                url = "https://stream.example.com/1080p.m3u8",
                qualities = mapOf(
                    "1080p" to "https://stream.example.com/1080p.m3u8",
                    "720p" to "https://stream.example.com/720p.m3u8",
                    "480p" to "https://stream.example.com/480p.m3u8",
                ),
                resolution = "1080p",
            )

            store.labels.test {
                store.accept(
                    PlayerStore.Intent.LoadSources(
                        animeId = anime.id,
                        animeName = anime.name,
                        russianName = anime.russian,
                        initialEpisode = 1,
                    ),
                )
                testDispatcher.scheduler.advanceUntilIdle()

                val initialLabel = awaitItem()
                assertTrue(initialLabel is PlayerStore.Label.PlayUrl)
                assertEquals("https://stream.example.com/1080p.m3u8", initialLabel.url)

                // Change to 720p
                store.accept(
                    PlayerStore.Intent.ChangeQuality(
                        resolution = "720p",
                        url = "https://stream.example.com/720p.m3u8",
                        currentPositionMs = 45000L,
                    ),
                )
                testDispatcher.scheduler.advanceUntilIdle()

                val qualityLabel = awaitItem()
                assertTrue(qualityLabel is PlayerStore.Label.PlayUrl)
                assertEquals("https://stream.example.com/720p.m3u8", qualityLabel.url)
                assertEquals("720p", store.state.resolvedResolution)
                assertEquals(45000L, store.state.startPositionMs)
            }
        }
}
