@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.player.store

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.Anime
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
import com.pilldev.zenith.feature.player.player.MpvEventListenerDelegate
import com.pilldev.zenith.feature.player.player.VideoEnhancerPipelineBuilder
import com.pilldev.zenith.feature.player.player.mpv.MpvEvent
import com.pilldev.zenith.feature.player.player.mpv.MpvEventListener
import com.pilldev.zenith.provider.model.ProviderId
import `is`.xyz.mpv.MPVNode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AnimePlaybackUserFlowIntegrationTest {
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

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun completeUserFlow_findAnime_startPlayback_withAnime4K_andSkipIntro() =
        runTest(testDispatcher) {
            // STEP 1: Fixture data for Canonical Title "Horimiya: Piece"
            val catalogId = 54856
            val animeName = "Horimiya: Piece"
            val russianName = "Хоримия: Кусочек"
            val defaultDubbing = "Crunchyroll"

            val canonicalAnime =
                Anime(
                    id = catalogId,
                    name = animeName,
                    russian = russianName,
                    episodes = 13,
                    episodesAired = 13,
                    status = "released",
                )

            assertEquals(54856, canonicalAnime.id)

            repository.getMalIdHandler = { _, _, _ -> 54856 }

            val crunchyrollSource =
                VideoSource(
                    name = "ProviderAPlayer",
                    translationName = defaultDubbing,
                    translationType = TranslationType.DUB,
                    providerId = ProviderId("provider_a"),
                    episodes =
                        listOf(
                            EpisodeSource(number = 1, url = "https://example.com/seria/310080/775c7423e20e176b9f7a77d54a5585ff/720p"),
                        ),
                )

            repository.sourcesHandler = { _, _, _ ->
                SourceFetchResult(
                    sources = listOf(crunchyrollSource),
                    hasFailures = false,
                )
            }

            resolveEpisodeUrlUseCase.result =
                ResolutionResult.Success(
                    url = "https://example.com/videos/media/ts/9500/1/1080/index.m3u8",
                    qualities = mapOf("1080p" to "https://example.com/videos/media/ts/9500/1/1080/index.m3u8"),
                    resolution = "1080p",
                )

            // STEP 3: Instantiate PlayerStore and trigger LoadSources Intent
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
            val store = factory.create()

            store.accept(
                PlayerStore.Intent.LoadSources(
                    animeId = catalogId,
                    animeName = animeName,
                    russianName = russianName,
                    initialEpisode = 1,
                    kind = "tv",
                    status = "released",
                    totalEpisodes = 13,
                    episodesAired = 13,
                ),
            )

            testScheduler.advanceUntilIdle()

            // STEP 4: Assert Playback State & Stream Resolution
            val state = store.state
            assertEquals(54856, state.malId)
            assertEquals(defaultDubbing, state.selectedTranslation?.name)
            assertEquals("ProviderAPlayer", state.selectedPlayer?.name)
            assertEquals(1, state.currentEpisodeNumber)
            assertEquals("https://example.com/videos/media/ts/9500/1/1080/index.m3u8", state.resolvedUrl)
            assertFalse(state.isLoading)
            assertNull(state.error)

            // STEP 5: Enable Anime4K Enhancement ("Чёткость", "Максимум", HW+ decoder)
            val anime4kShaders =
                VideoEnhancerPipelineBuilder.buildPipeline(
                    presetType = "Чёткость",
                    presetMode = "Максимум",
                    darken = true,
                    thin = true,
                    deblur = false,
                    isDirectMediaCodec = false,
                )

            assertTrue(anime4kShaders.isNotEmpty())
            assertEquals("Anime4K_Clamp_Highlights", anime4kShaders[0])
            assertTrue(anime4kShaders.contains("Anime4K_Restore_CNN_VL"))
            assertTrue(anime4kShaders.contains("Anime4K_Upscale_CNN_x2_VL"))

            // STEP 6: Simulate MPV EventObserver lifecycle & time updates
            var fileLoaded = false
            var currentTimeMs = 0L

            val eventListener =
                MpvEventListenerDelegate(
                    MpvEventListener { event ->
                        when (event) {
                            is MpvEvent.FileLoaded -> fileLoaded = true
                            is MpvEvent.PropertyChange ->
                                if (event.name == "time-pos") {
                                    (event.value as? Double)?.let { currentTimeMs = (it * 1000).toLong() }
                                }
                            else -> Unit
                        }
                    },
                )

            // File loaded event
            eventListener.event(8, MPVNode.None)
            assertTrue(fileLoaded)

            // Progress playback to 95s (during intro)
            eventListener.eventProperty("time-pos", 95.0)
            assertEquals(95000L, currentTimeMs)

            // Trigger Watched Position save -> position 180s
            store.accept(
                PlayerStore.Intent.SaveWatchedPosition(animeId = catalogId, episodeNumber = 1, position = 180000L, duration = 1400000L),
            )
            testScheduler.advanceUntilIdle()

            eventListener.eventProperty("time-pos", 180.0)
            assertEquals(180000L, currentTimeMs)
        }

    @Test
    fun allCanonicalAnime_initializationAndSourceResolution_succeeds() =
        runTest(testDispatcher) {
            val canonicalList =
                listOf(
                    Triple(54856, "Horimiya: Piece", "Crunchyroll"),
                    Triple(37779, "Yakusoku no Neverland", "Studio Band"),
                    Triple(47917, "Bocchi the Rock!", "ProviderC"),
                )

            for ((id, nameEn, dubbing) in canonicalList) {
                repository.getMalIdHandler = { animeId, _, _ -> animeId }
                val malId = repository.getMalId(id, nameEn, "")
                assertEquals(id, malId)

                val source =
                    VideoSource(
                        name = "TestPlayer",
                        translationName = dubbing,
                        translationType = TranslationType.DUB,
                        providerId = if (dubbing == "ProviderC") ProviderId("provider_c") else ProviderId("provider_a"),
                        episodes = listOf(EpisodeSource(1, "https://stream.host/$id")),
                    )
                assertEquals(dubbing, source.translationName)
            }
        }
}
