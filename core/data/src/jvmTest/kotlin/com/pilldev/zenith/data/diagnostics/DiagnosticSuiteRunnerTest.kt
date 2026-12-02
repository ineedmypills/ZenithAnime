package com.pilldev.zenith.data.diagnostics

import com.pilldev.zenith.data.repository.DefaultProviderRegistry
import com.pilldev.zenith.domain.model.DiagnosticSuiteProgress
import com.pilldev.zenith.domain.model.PlaybackStatus
import com.pilldev.zenith.domain.model.ResolutionResult
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeCatalogProvider
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.domain.testing.FakeResolveEpisodeUrlUseCase
import com.pilldev.zenith.provider.BaseZenithProvider
import com.pilldev.zenith.provider.CatalogMediaDetails
import com.pilldev.zenith.provider.CatalogMediaItem
import com.pilldev.zenith.provider.MediaSourceProvider
import com.pilldev.zenith.provider.SkipTimingsProvider
import com.pilldev.zenith.provider.TorrentSourceProvider
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderEpisode
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderMediaStream
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderTorrentSource
import com.pilldev.zenith.provider.model.ProviderTranslationType
import com.pilldev.zenith.provider.model.ProviderVideoSource
import com.pilldev.zenith.provider.model.SkipInterval
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticSuiteRunnerTest {
    private val testDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = Dispatchers.Unconfined
            override val io: CoroutineDispatcher = Dispatchers.Unconfined
            override val default: CoroutineDispatcher = Dispatchers.Unconfined
            override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
        }

    private val mockClient =
        HttpClient(
            MockEngine {
                respond(
                    content = "#EXTM3U\nhttps://stream.host/chunk.ts",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/vnd.apple.mpegurl"),
                )
            },
        )

    private val fakeCatalog = FakeCatalogProvider(id = "catalog", name = "Catalog")
    private val resolveEpisodeUrlUseCase =
        FakeResolveEpisodeUrlUseCase(
            result =
                ResolutionResult.Success(
                    "https://stream.host/master.m3u8",
                    qualities = mapOf("720p" to "https://stream.host/master.m3u8"),
                ),
        )
    private val playerSettings = FakePlayerSettingsRepository()
    private val prober = HeadlessMediaProbeEngine(mockClient)

    private class FakeProviderAMediaProvider :
        BaseZenithProvider(),
        MediaSourceProvider {
        override val manifest: PluginManifest = PluginManifest(
            id = ProviderId("provider_a"),
            name = "ProviderA",
            version = "1.0.0",
            capabilities = setOf(ProviderCapability.MEDIA_SOURCE),
        )

        override suspend fun getSources(mediaRef: com.pilldev.zenith.provider.model.MediaRef): ProviderResult<List<ProviderVideoSource>> {
            val source = ProviderVideoSource(
                name = "ProviderA",
                translationName = "Crunchyroll",
                translationType = ProviderTranslationType.VO,
                episodes = listOf(ProviderEpisode(1, "https://example.com/ep1")),
            )
            return ProviderResult.Success(listOf(source))
        }

        override suspend fun resolveStream(episode: ProviderEpisode): ProviderResult<List<ProviderMediaStream>> = ProviderResult.Success(listOf(ProviderMediaStream(url = "https://stream.host/master.m3u8")))
    }

    private class FakeTorrentProvider :
        BaseZenithProvider(),
        TorrentSourceProvider {
        override val manifest: PluginManifest = PluginManifest(
            id = ProviderId("tracker_b"),
            name = "TrackerB",
            version = "1.0.0",
            capabilities = setOf(ProviderCapability.TORRENT_SOURCE),
        )

        override suspend fun search(mediaRef: com.pilldev.zenith.provider.model.MediaRef): ProviderResult<List<ProviderTorrentSource>> = ProviderResult.Success(emptyList())
    }

    private class FakeSkipProvider :
        BaseZenithProvider(),
        SkipTimingsProvider {
        override val manifest: PluginManifest = PluginManifest(
            id = ProviderId("skip_provider_a"),
            name = "SkipProviderA",
            version = "1.0.0",
            capabilities = setOf(ProviderCapability.SKIP_TIMINGS),
        )

        override suspend fun getSkipTimes(
            mediaRef: com.pilldev.zenith.provider.model.MediaRef,
            episodeNumber: Int,
            episodeLength: Double?,
            translationName: String?
        ): ProviderResult<List<SkipInterval>> = ProviderResult.Success(listOf(SkipInterval(90.0, 180.0, "op", episodeLength)))
    }

    private val providerRegistry = DefaultProviderRegistry(
        listOf(fakeCatalog, FakeProviderAMediaProvider(), FakeTorrentProvider(), FakeSkipProvider()),
    )

    private val metadataProber = DiagnosticMetadataProber(providerRegistry, playerSettings)
    private val postersProber = DiagnosticPostersProber(mockClient, providerRegistry, playerSettings)
    private val timecodesProber = DiagnosticTimecodesProber(providerRegistry)
    private val subtitlesProber = DiagnosticSubtitlesProber()
    private val torrentsProber = DiagnosticTorrentsProber(playerSettings, providerRegistry)
    private val sourcesProber = DiagnosticSourcesProber(resolveEpisodeUrlUseCase, prober)
    private val playerProber = DiagnosticPlayerProber(playerSettings)

    private val runner = DefaultDiagnosticSuiteRunner(
        metadataProber = metadataProber,
        postersProber = postersProber,
        timecodesProber = timecodesProber,
        subtitlesProber = subtitlesProber,
        torrentsProber = torrentsProber,
        sourcesProber = sourcesProber,
        resolveEpisodeUrlUseCase = resolveEpisodeUrlUseCase,
        headlessMediaProbeEngine = prober,
        playerProber = playerProber,
        appDispatchers = testDispatchers,
        providerRegistry = providerRegistry,
    )

    @Test
    fun runPlayerAndGpuDiagnostics_probesEngineFeatures() =
        runBlocking {
            playerSettings._playbackMode.value = com.pilldev.zenith.domain.model.PlaybackMode.STREAMING
            playerSettings._anime4kType.value = "Чёткость"
            playerSettings._useGpuNext.value = true
            playerSettings._useVulkan.value = true
            playerSettings._decoderType.value = "auto-safe"
            playerSettings._debandingEnabled.value = true
            playerSettings._volumeNormalization.value = true

            val events = runner.runDiagnostics(com.pilldev.zenith.domain.model.DiagnosticGroup.PLAYER_AND_GPU, 54856, "Horimiya: Piece", "Хоримия: Кусочек").toList()
            assertTrue(events.isNotEmpty())
            val last = events.last() as DiagnosticSuiteProgress.Completed
            assertEquals(8, last.report.items.size)
            assertTrue(last.report.items.any { it.id == "player_engine_core" })
            assertTrue(last.report.items.any { it.id == "player_gpu_renderer" })
        }

    @Test
    fun runFullDiagnostics_completesAndGeneratesMarkdownReport() =
        runBlocking {
            playerSettings._playbackMode.value = com.pilldev.zenith.domain.model.PlaybackMode.STREAMING
            playerSettings._anime4kType.value = "Чёткость"
            playerSettings._useGpuNext.value = true
            playerSettings._useVulkan.value = true
            playerSettings._decoderType.value = "auto-safe"
            playerSettings._debandingEnabled.value = true
            playerSettings._volumeNormalization.value = true

            fakeCatalog.searchResults.clear()
            fakeCatalog.searchResults.add(
                CatalogMediaItem(
                    mediaRef = MediaRef(MediaId("54856")),
                    title = "Horimiya: Piece",
                    originalTitle = "Хоримия: Кусочек",
                    posterUrl = "https://example.com/poster.jpg",
                ),
            )
            fakeCatalog.detailsMap["54856"] = CatalogMediaDetails(
                mediaRef = MediaRef(MediaId("54856")),
                title = "Horimiya: Piece",
                originalTitle = "Хоримия: Кусочек",
                posterUrl = "https://example.com/poster.jpg",
                episodesCount = 13,
                score = 8.5,
            )

            resolveEpisodeUrlUseCase.result =
                ResolutionResult.Success("https://stream.host/master.m3u8", qualities = mapOf("720p" to "https://stream.host/master.m3u8"))

            val events = runner.runFullDiagnostics(54856, "Horimiya: Piece", "Хоримия: Кусочек").toList()
            assertTrue(events.isNotEmpty())

            val lastEvent = events.last()
            assertTrue(lastEvent is DiagnosticSuiteProgress.Completed)

            val report = (lastEvent as DiagnosticSuiteProgress.Completed).report
            assertTrue(report.totalCount >= 3)
            assertEquals(54856, report.canonicalId)

            val markdown = report.toMarkdownTable()
            assertTrue(markdown.contains("Zenith.App Full Media & Engine Diagnostic Report"))
            assertTrue(markdown.contains("Catalog"))
            assertTrue(markdown.contains("ProviderA"))
        }

    @Test
    fun probeSpecificEpisode_resolvesAndProbesStream() =
        runBlocking {
            resolveEpisodeUrlUseCase.result = ResolutionResult.Success("https://stream.host/video.m3u8")

            val result = runner.probeSpecificEpisode(
                animeId = 54856,
                sourceName = "ProviderA",
                translationName = "Crunchyroll",
                episodeNumber = 1,
                customUrl = "https://stream.host/video.m3u8",
            )

            assertEquals("ProviderA", result.name)
            assertEquals("Crunchyroll", result.translationName)
            assertEquals(1, result.episodeNumber)
            assertEquals(PlaybackStatus.PLAYING, result.playbackStatus)
        }

    @Test
    fun probeSpecificEpisode_allThreeCanonicalAnime_probesSuccessfully() =
        runBlocking {
            val animeList = listOf(
                Triple(54856, "Crunchyroll", "Horimiya: Piece"),
                Triple(37779, "Studio Band", "Yakusoku no Neverland"),
                Triple(47917, "ProviderC", "Bocchi the Rock!"),
            )

            for ((id, dubbing, title) in animeList) {
                resolveEpisodeUrlUseCase.result = ResolutionResult.Success("https://stream.host/$id.m3u8")

                val result = runner.probeSpecificEpisode(
                    animeId = id,
                    sourceName = "ProviderA",
                    translationName = dubbing,
                    episodeNumber = 1,
                    customUrl = "https://stream.host/$id.m3u8",
                )

                assertEquals("ProviderA", result.name)
                assertEquals(dubbing, result.translationName)
                assertEquals(1, result.episodeNumber)
                assertEquals(PlaybackStatus.PLAYING, result.playbackStatus)
            }
        }
}
