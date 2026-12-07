package com.pilldev.zenith.data.usecase.player

import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.network.NetworkErrorExplainer
import com.pilldev.zenith.data.player.DynamicStreamProxy
import com.pilldev.zenith.domain.model.ResolutionResult
import com.pilldev.zenith.domain.model.parseQualityRank
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.domain.repository.TorrentClient
import com.pilldev.zenith.domain.usecase.player.ResolveEpisodeUrlUseCase
import com.pilldev.zenith.provider.StreamExtractorRegistry
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.ProviderEpisode
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderMediaStream
import com.pilldev.zenith.provider.model.ProviderResult
import io.ktor.client.HttpClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject
import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.time.Clock

private data class CachedResolution(
    val result: ResolutionResult.Success,
    val expiresAtMs: Long,
)

@Inject
public class DefaultResolveEpisodeUrlUseCase(
    private val repository: AnimeRepository,
    private val torrentEngine: TorrentClient,
    private val appDispatchers: AppDispatchers,
    private val httpClient: HttpClient,
    private val providerRegistry: ProviderRegistry? = null,
    private val streamExtractorRegistry: StreamExtractorRegistry? = null,
    private val dynamicStreamProxy: DynamicStreamProxy? = null,
) : ResolveEpisodeUrlUseCase {
    private val logger = Logger.withTag("ZenithResolver")
    private val cacheMutex = Mutex()
    private val cacheMap = mutableMapOf<String, CachedResolution>()

    override suspend operator fun invoke(
        mediaId: MediaId,
        url: String,
        episodeNumber: Int,
        providerId: ProviderId,
    ): ResolutionResult =
        withContext(appDispatchers.io) {
            val cacheKey = "${providerId.value}:$episodeNumber:$url"
            val now = Clock.System.now().toEpochMilliseconds()
            val cachedResult = cacheMutex.withLock {
                val entry = cacheMap[cacheKey]
                if (entry != null && now < entry.expiresAtMs) entry.result else null
            }
            if (cachedResult != null) {
                return@withContext cachedResult
            }

            suspend fun storeInCache(res: ResolutionResult.Success): ResolutionResult.Success {
                cacheMutex.withLock {
                    cacheMap[cacheKey] = CachedResolution(res, now + 1_200_000L)
                }
                return res
            }

            if (url.startsWith("file://")) {
                val cleanLocalPath = url.removePrefix("file://")
                val fileExists = runCatching { FileSystem.SYSTEM.exists(cleanLocalPath.toPath()) }.getOrDefault(false)
                if (fileExists) {
                    return@withContext ResolutionResult.Success(
                        url = url,
                        qualities = mapOf("Auto" to url),
                    )
                }
            }

            var extractCandidateUrl = url
            var extractReferer: String? = null

            if (providerId != ProviderId("torrent") && providerRegistry != null) {
                val mediaProvider = providerRegistry.getMediaProvider(providerId)
                if (mediaProvider != null) {
                    val streamRes =
                        try {
                            mediaProvider.resolveStream(
                                ProviderEpisode(
                                    number = episodeNumber,
                                    url = url,
                                    providerId = providerId,
                                ),
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Throwable) {
                            logger.w(e) { "Provider $providerId threw error during resolveStream for episode $episodeNumber" }
                            ProviderResult.Failure(e.message ?: "Failed to resolve stream")
                        }
                    if (streamRes is ProviderResult.Success && streamRes.data.isNotEmpty()) {
                        val sortedStreams = streamRes.data.sortedByDescending { s ->
                            parseQualityRank(s.quality)
                        }
                        val bestStream = sortedStreams.first()
                        val isDirect = bestStream.isHls ||
                            bestStream.format?.lowercase() in setOf("mp4", "hls", "dash", "webm", "mkv") ||
                            bestStream.session != null ||
                            bestStream.url.contains(".m3u8") ||
                            bestStream.url.contains(".mp4") ||
                            bestStream.url.contains(".mpd") ||
                            bestStream.url.startsWith("file://")
                        if (isDirect) {
                            val session = bestStream.session
                            val needsProxy = session != null && (session.useLocalProxy || !session.wsUrl.isNullOrBlank())
                            if (needsProxy && dynamicStreamProxy != null) {
                                val proxiedUrl = dynamicStreamProxy.start(bestStream.url, bestStream.headers, session)
                                return@withContext ResolutionResult.Success(
                                    url = proxiedUrl,
                                    qualities = mapOf((bestStream.quality ?: "Auto") to proxiedUrl),
                                    headers = emptyMap(),
                                    resolution = bestStream.quality,
                                )
                            }
                            dynamicStreamProxy?.stop()
                            val qualitiesMap =
                                sortedStreams
                                    .mapNotNull { s ->
                                        s.quality?.let { q -> q to s.url }
                                    }.toMap()
                                    .ifEmpty {
                                        mapOf((bestStream.quality ?: "Auto") to bestStream.url)
                                    }
                            return@withContext storeInCache(
                                ResolutionResult.Success(
                                    url = bestStream.url,
                                    qualities = qualitiesMap,
                                    headers = bestStream.headers,
                                    resolution = bestStream.quality,
                                ),
                            )
                        } else if (bestStream.url.isNotBlank()) {
                            extractCandidateUrl = bestStream.url
                            extractReferer = bestStream.headers["Referer"] ?: bestStream.headers["referer"]
                        }
                    }
                }
            }

            runCatching {
                if (extractCandidateUrl.startsWith("magnet:") || extractCandidateUrl.contains(".torrent")) {
                    torrentEngine.start(extractCandidateUrl, episodeNumber)
                    return@withContext ResolutionResult.TorrentStarted
                }

                if (streamExtractorRegistry != null) {
                    val extracted = streamExtractorRegistry.extract(extractCandidateUrl, referer = extractReferer)
                    if (extracted is ProviderResult.Success<List<ProviderMediaStream>> && extracted.data.isNotEmpty()) {
                        val firstStream = extracted.data.first()
                        if (firstStream.url.startsWith("magnet:")) {
                            torrentEngine.start(firstStream.url, episodeNumber)
                            return@withContext ResolutionResult.TorrentStarted
                        }

                        val sortedExtracted = extracted.data.sortedByDescending { s ->
                            parseQualityRank(s.quality)
                        }
                        val best = sortedExtracted.first()
                        val session = best.session
                        val needsProxy = session != null && (session.useLocalProxy || !session.wsUrl.isNullOrBlank())
                        if (needsProxy && dynamicStreamProxy != null) {
                            val proxiedUrl = dynamicStreamProxy.start(best.url, best.headers, session)
                            return@withContext ResolutionResult.Success(
                                url = proxiedUrl,
                                qualities = mapOf((best.quality ?: "Auto") to proxiedUrl),
                                headers = emptyMap(),
                                resolution = best.quality,
                            )
                        }
                        dynamicStreamProxy?.stop()
                        val qualities: Map<String, String> = sortedExtracted
                            .mapNotNull { stream -> stream.quality?.let { q -> q to stream.url } }
                            .toMap()
                            .ifEmpty { mapOf((best.quality ?: "Auto") to best.url) }
                        return@withContext storeInCache(
                            ResolutionResult.Success(
                                url = best.url,
                                qualities = qualities,
                                headers = best.headers,
                                resolution = best.quality,
                            ),
                        )
                    }
                }

                if (extractCandidateUrl.contains(".m3u8") || extractCandidateUrl.contains(".mp4") || extractCandidateUrl.contains(".mpd")) {
                    val defaultReferer =
                        runCatching {
                            val parsed = io.ktor.http.Url(extractCandidateUrl)
                            if (parsed.host.isNotBlank()) {
                                "${parsed.protocol.name}://${parsed.host}/"
                            } else {
                                null
                            }
                        }.getOrNull()
                    val headers =
                        buildMap {
                            if (defaultReferer != null) {
                                put("Referer", defaultReferer)
                            }
                            put(
                                "User-Agent",
                                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
                            )
                        }
                    return@withContext storeInCache(
                        ResolutionResult.Success(
                            url = extractCandidateUrl,
                            qualities = mapOf("auto" to extractCandidateUrl),
                            headers = headers,
                        ),
                    )
                }

                logger.w { "Failed resolving web media for $providerId at $url" }
                ResolutionResult.Error("Failed to extract video stream from $providerId ($url)")
            }.getOrElse { e ->
                val explanation = NetworkErrorExplainer.explain(e)
                logger.w(e) { "Failed resolving episode for $providerId ($url): $explanation" }
                ResolutionResult.Error("Failed to resolve video stream ($providerId): $explanation")
            }
        }
}
