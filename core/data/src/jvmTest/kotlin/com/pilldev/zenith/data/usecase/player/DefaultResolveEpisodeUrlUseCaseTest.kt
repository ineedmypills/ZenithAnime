package com.pilldev.zenith.data.usecase.player

import com.pilldev.zenith.data.repository.DefaultProviderRegistry
import com.pilldev.zenith.domain.model.ResolutionResult
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import com.pilldev.zenith.domain.testing.FakeTorrentClient
import com.pilldev.zenith.provider.BaseZenithProvider
import com.pilldev.zenith.provider.DefaultStreamExtractorRegistry
import com.pilldev.zenith.provider.MediaSourceProvider
import com.pilldev.zenith.provider.StreamExtractor
import com.pilldev.zenith.provider.context.ProviderContext
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderEpisode
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderMediaStream
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderVideoSource
import io.ktor.client.HttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultResolveEpisodeUrlUseCaseTest {
    private val testAppDispatchers =
        object : AppDispatchers {
            override val main = Dispatchers.Unconfined
            override val io = Dispatchers.Unconfined
            override val default = Dispatchers.Unconfined
            override val unconfined = Dispatchers.Unconfined
        }

    private val repository = FakeAnimeRepository()
    private val torrentEngine = FakeTorrentClient()

    private class FakeHostAExtractor : StreamExtractor {
        override val name = "HostA"

        override suspend fun canExtract(url: String): ProviderResult<Boolean> = ProviderResult.Success(url.contains("example.com/shell.php"))

        override suspend fun extract(
            url: String,
            referer: String?,
            context: ProviderContext?,
        ): ProviderResult<List<ProviderMediaStream>> =
            ProviderResult.Success(
                listOf(
                    ProviderMediaStream(
                        url = "https://example.com/direct_video.mp4",
                        headers = mapOf("Referer" to "https://example.com/"),
                    ),
                ),
            )
    }

    private val extractorRegistry = DefaultStreamExtractorRegistry(listOf(FakeHostAExtractor()))

    private class FakeMediaProvider :
        BaseZenithProvider(),
        MediaSourceProvider {
        override val manifest = PluginManifest(
            id = ProviderId("custom_media"),
            name = "CustomMedia",
            version = "1.0",
            capabilities = setOf(ProviderCapability.MEDIA_SOURCE),
        )

        override suspend fun getSources(mediaRef: com.pilldev.zenith.provider.model.MediaRef): ProviderResult<List<ProviderVideoSource>> = ProviderResult.Success(emptyList())

        override suspend fun resolveStream(episode: ProviderEpisode): ProviderResult<List<ProviderMediaStream>> =
            ProviderResult.Success(
                listOf(
                    ProviderMediaStream(
                        url = "https://custom.stream/1080p.m3u8",
                        quality = "1080p",
                        headers = mapOf("X-Custom" to "HeaderValue"),
                        isHls = true,
                    ),
                ),
            )
    }

    private class FakeMultiQualitiesProvider :
        BaseZenithProvider(),
        MediaSourceProvider {
        override val manifest = PluginManifest(
            id = ProviderId("multi_qualities"),
            name = "MultiQualities",
            version = "1.0",
            capabilities = setOf(ProviderCapability.MEDIA_SOURCE),
        )

        override suspend fun getSources(mediaRef: com.pilldev.zenith.provider.model.MediaRef): ProviderResult<List<ProviderVideoSource>> = ProviderResult.Success(emptyList())

        override suspend fun resolveStream(episode: ProviderEpisode): ProviderResult<List<ProviderMediaStream>> =
            ProviderResult.Success(
                listOf(
                    ProviderMediaStream(url = "https://custom.stream/360p.m3u8", quality = "360p", isHls = true),
                    ProviderMediaStream(url = "https://custom.stream/480p.m3u8", quality = "480p", isHls = true),
                    ProviderMediaStream(url = "https://custom.stream/1080p.m3u8", quality = "1080p", isHls = true),
                    ProviderMediaStream(url = "https://custom.stream/720p.m3u8", quality = "720p", isHls = true),
                ),
            )
    }

    private val providerRegistry = DefaultProviderRegistry(
        listOf(FakeMediaProvider(), FakeMultiQualitiesProvider()),
    )

    private val useCase =
        DefaultResolveEpisodeUrlUseCase(
            repository = repository,
            torrentEngine = torrentEngine,
            appDispatchers = testAppDispatchers,
            httpClient = HttpClient(),
            providerRegistry = providerRegistry,
            streamExtractorRegistry = extractorRegistry,
        )

    @Test
    fun invoke_directUrl_returnsSuccessWithHeaders() =
        runTest {
            val result =
                useCase(
                    mediaId = MediaId("54856"),
                    url = "https://example.com/videos/media/ts/9500/1/1080/index.m3u8",
                    episodeNumber = 1,
                    providerId = ProviderId("direct_cdn"),
                )

            assertTrue(result is ResolutionResult.Success)
            val success = result as ResolutionResult.Success
            assertEquals("https://example.com/videos/media/ts/9500/1/1080/index.m3u8", success.url)
            assertEquals("https://example.com/", success.headers["Referer"])
        }

    @Test
    fun invoke_localFileUrl_returnsLanguageNeutralAutoQualityKey() =
        runTest {
            val tempFile = kotlin.io.path
                .createTempFile("zenith_local_test", ".mkv")
                .toFile()
            try {
                val fileUrl = "file://${tempFile.absolutePath}"
                val result =
                    useCase(
                        mediaId = MediaId("54856"),
                        url = fileUrl,
                        episodeNumber = 1,
                        providerId = ProviderId("local"),
                    )

                assertTrue(result is ResolutionResult.Success)
                val success = result as ResolutionResult.Success
                assertEquals(fileUrl, success.url)
                assertTrue(success.qualities.containsKey("Auto"))
                assertTrue(success.qualities.keys.none { key -> key.any { it in '\u0400'..'\u04FF' } })
            } finally {
                tempFile.delete()
            }
        }

    @Test
    fun invoke_torrentMagnet_startsTorrentEngine() =
        runTest {
            val magnetUrl = "magnet:?xt=urn:btih:775c7423e20e176b9f7a77d54a5585ff"

            val result =
                useCase(
                    mediaId = MediaId("54856"),
                    url = magnetUrl,
                    episodeNumber = 1,
                    providerId = ProviderId("torrent"),
                )

            assertEquals(ResolutionResult.TorrentStarted, result)
            assertEquals(magnetUrl, torrentEngine.startedMagnetUri)
            assertEquals(1, torrentEngine.startedTargetEpisode)
        }

    @Test
    fun invoke_extractorUrl_resolvesViaStreamExtractor() =
        runTest {
            val result = useCase(
                mediaId = MediaId("54856"),
                url = "https://example.com/shell.php?videoid=12345",
                episodeNumber = 1,
                providerId = ProviderId("host_a"),
            )

            assertTrue(result is ResolutionResult.Success)
            val success = result as ResolutionResult.Success
            assertEquals("https://example.com/direct_video.mp4", success.url)
            assertEquals("https://example.com/", success.headers["Referer"])
        }

    @Test
    fun invoke_withProviderInRegistry_resolvesViaProviderStream() =
        runTest {
            val result =
                useCase(
                    mediaId = MediaId("54856"),
                    url = "https://custom.stream/ep1",
                    episodeNumber = 1,
                    providerId = ProviderId("custom_media"),
                )

            assertTrue(result is ResolutionResult.Success)
            val success = result as ResolutionResult.Success
            assertEquals("https://custom.stream/1080p.m3u8", success.url)
            assertEquals("1080p", success.resolution)
            assertEquals("HeaderValue", success.headers["X-Custom"])
        }

    @Test
    fun invoke_withMultipleQualities_sortsDescendingAndSelectsHighestQualityByDefault() =
        runTest {
            val result =
                useCase(
                    mediaId = MediaId("54856"),
                    url = "https://custom.stream/ep1",
                    episodeNumber = 1,
                    providerId = ProviderId("multi_qualities"),
                )

            assertTrue(result is ResolutionResult.Success)
            val success = result as ResolutionResult.Success
            assertEquals("https://custom.stream/1080p.m3u8", success.url)
            assertEquals("1080p", success.resolution)
            assertEquals(listOf("1080p", "720p", "480p", "360p"), success.qualities.keys.toList())
        }

    @Test
    fun invoke_unresolvableWebUrl_returnsLanguageNeutralExtractionError() =
        runTest {
            val targetUrl = "https://example.com/seria/999999/deadbeef/720p"
            val result =
                useCase(
                    mediaId = MediaId("54856"),
                    url = targetUrl,
                    episodeNumber = 1,
                    providerId = ProviderId("provider_a"),
                )

            assertTrue(result is ResolutionResult.Error)
            val error = result as ResolutionResult.Error
            assertEquals("Failed to extract video stream from provider_a ($targetUrl)", error.message)
            assertTrue(error.message.none { it in '\u0400'..'\u04FF' })
        }

    @Test
    fun invoke_throwingExtractor_returnsLanguageNeutralResolutionError() =
        runTest {
            val throwingExtractor =
                object : StreamExtractor {
                    override val name = "BrokenExtractor"

                    override suspend fun canExtract(url: String): ProviderResult<Boolean> = ProviderResult.Success(url.contains("broken.example"))

                    override suspend fun extract(
                        url: String,
                        referer: String?,
                        context: ProviderContext?,
                    ): ProviderResult<List<ProviderMediaStream>> = throw IllegalStateException("Upstream extractor failure")
                }

            val throwingUseCase =
                DefaultResolveEpisodeUrlUseCase(
                    repository = repository,
                    torrentEngine = torrentEngine,
                    appDispatchers = testAppDispatchers,
                    httpClient = HttpClient(),
                    providerRegistry = providerRegistry,
                    streamExtractorRegistry = DefaultStreamExtractorRegistry(listOf(throwingExtractor)),
                )

            val result =
                throwingUseCase(
                    mediaId = MediaId("54856"),
                    url = "https://broken.example/embed/1",
                    episodeNumber = 1,
                    providerId = ProviderId("broken"),
                )

            assertTrue(result is ResolutionResult.Error)
            val error = result as ResolutionResult.Error
            assertEquals(
                "Failed to resolve video stream (broken): Upstream extractor failure",
                error.message,
            )
            assertTrue(error.message.none { it in '\u0400'..'\u04FF' })
        }

    @Test
    fun invoke_providerReturnsNonDirectEmbed_delegatesToStreamExtractorSequentially() =
        runTest {
            var extractedUrl: String? = null
            var extractedReferer: String? = null
            val embedExtractor = object : StreamExtractor {
                override val name = "kodik"

                override suspend fun canExtract(url: String) = ProviderResult.Success(url.contains("kodikplayer.com"))

                override suspend fun extract(
                    url: String,
                    referer: String?,
                    context: ProviderContext?
                ): ProviderResult<List<ProviderMediaStream>> {
                    extractedUrl = url
                    extractedReferer = referer
                    return ProviderResult.Success(
                        listOf(
                            ProviderMediaStream(
                                url = "https://cdn.example.com/720.m3u8",
                                quality = "720p",
                                isHls = true,
                            ),
                        ),
                    )
                }
            }
            val embedProvider = object : com.pilldev.zenith.provider.MediaSourceProvider {
                override val manifest = com.pilldev.zenith.provider.model.PluginManifest(
                    id = ProviderId("yummyanime"),
                    name = "YummyAnime",
                    version = "1.0.0",
                    capabilities = setOf(com.pilldev.zenith.provider.model.ProviderCapability.MEDIA_SOURCE),
                )

                override suspend fun dispose() = Unit

                override suspend fun getSources(mediaRef: com.pilldev.zenith.provider.model.MediaRef) = ProviderResult.Success(emptyList<com.pilldev.zenith.provider.model.ProviderVideoSource>())

                override suspend fun resolveStream(episode: com.pilldev.zenith.provider.model.ProviderEpisode) =
                    ProviderResult.Success(
                        listOf(
                            ProviderMediaStream(
                                url = "https://kodikplayer.com/season/94795/hash/720p?episode=1",
                                quality = "Auto",
                                isHls = false,
                                headers = mapOf("Referer" to "https://yani.tv/"),
                            ),
                        ),
                    )
            }
            providerRegistry.register(embedProvider)
            val twoStageUseCase = DefaultResolveEpisodeUrlUseCase(
                repository = repository,
                torrentEngine = torrentEngine,
                appDispatchers = testAppDispatchers,
                httpClient = HttpClient(),
                providerRegistry = providerRegistry,
                streamExtractorRegistry = DefaultStreamExtractorRegistry(listOf(embedExtractor)),
            )

            val result = twoStageUseCase(
                mediaId = MediaId("52991"),
                url = "//kodikplayer.com/season/94795/hash/720p?episode=1",
                episodeNumber = 1,
                providerId = ProviderId("yummyanime"),
            )

            assertTrue(result is ResolutionResult.Success)
            val success = result as ResolutionResult.Success
            assertEquals("https://cdn.example.com/720.m3u8", success.url)
            assertEquals("https://kodikplayer.com/season/94795/hash/720p?episode=1", extractedUrl)
            assertEquals("https://yani.tv/", extractedReferer)
        }

    @Test
    fun invoke_dashMpdStream_isRecognizedAsDirectStream() =
        runTest {
            val result = useCase(
                mediaId = MediaId("52991"),
                url = "https://old.tut-video.net/static13/video/a10661/AniLibria/01/1080.mpd",
                episodeNumber = 1,
                providerId = ProviderId("yummyanime"),
            )

            assertTrue(result is ResolutionResult.Success)
            val success = result as ResolutionResult.Success
            assertEquals("https://old.tut-video.net/static13/video/a10661/AniLibria/01/1080.mpd", success.url)
        }
}
