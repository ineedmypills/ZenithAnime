package com.pilldev.zenith.data.diagnostics

import com.pilldev.zenith.data.network.NetworkErrorExplainer
import com.pilldev.zenith.domain.model.StreamProbeResult
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import me.tatarka.inject.annotations.Inject

@Inject
open class HeadlessMediaProbeEngine(
    private val httpClient: HttpClient,
) {
    suspend fun probeStream(
        url: String,
        headers: Map<String, String> = emptyMap(),
        expectedResolution: String = "auto",
    ): StreamProbeResult {
        val startTime = kotlin.time.Clock.System
            .now()
            .toEpochMilliseconds()
        val defaultUserAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

        return try {
            var targetUrl = url
            var response = httpClient.get(targetUrl) {
                timeout {
                    requestTimeoutMillis = 15000L
                    connectTimeoutMillis = 10000L
                    socketTimeoutMillis = 15000L
                }
                this.headers {
                    headers.forEach { (k, v) -> set(k, v) }
                    if (!headers.containsKey(HttpHeaders.UserAgent)) {
                        set(HttpHeaders.UserAgent, defaultUserAgent)
                    }
                    if (targetUrl.contains(".mp4") || targetUrl.contains(".mkv")) {
                        set(HttpHeaders.Range, "bytes=0-4096")
                    }
                }
            }

            if (response.status == HttpStatusCode.MovedPermanently ||
                response.status == HttpStatusCode.Found ||
                response.status == HttpStatusCode.SeeOther ||
                response.status == HttpStatusCode.TemporaryRedirect ||
                response.status == HttpStatusCode.PermanentRedirect
            ) {
                val location = response.headers[HttpHeaders.Location]
                if (!location.isNullOrBlank()) {
                    targetUrl = location
                    response = httpClient.get(targetUrl) {
                        timeout {
                            requestTimeoutMillis = 15000L
                            connectTimeoutMillis = 10000L
                            socketTimeoutMillis = 15000L
                        }
                        this.headers {
                            headers.forEach { (k, v) -> set(k, v) }
                            if (!headers.containsKey(HttpHeaders.UserAgent)) {
                                set(HttpHeaders.UserAgent, defaultUserAgent)
                            }
                            if (targetUrl.contains(".mp4") || targetUrl.contains(".mkv")) {
                                set(HttpHeaders.Range, "bytes=0-4096")
                            }
                        }
                    }
                }
            }

            val latency = kotlin.time.Clock.System
                .now()
                .toEpochMilliseconds() - startTime
            val statusCode = response.status.value
            val contentType = response.headers[HttpHeaders.ContentType].orEmpty()
            val responseHeaders = response.headers.entries().associate { it.key to it.value.joinToString(", ") }

            if (statusCode !in 200..299 && statusCode != 206) {
                val explanation = NetworkErrorExplainer.explainHttpStatus(statusCode)
                return StreamProbeResult(
                    url = url,
                    format = detectFormat(url, contentType),
                    resolution = expectedResolution,
                    latencyMs = latency,
                    isPlayable = false,
                    httpStatus = statusCode,
                    mimeType = contentType,
                    headers = responseHeaders,
                    errorExplanation = explanation,
                )
            }

            val bodySnippet = response.bodyAsText().take(2000)
            val isHls = url.contains(".m3u8") || contentType.contains("mpegurl", ignoreCase = true) || bodySnippet.contains("#EXTM3U")

            if (isHls && bodySnippet.contains("#EXTM3U")) {
                StreamProbeResult(
                    url = url,
                    format = "HLS (m3u8)",
                    resolution = expectedResolution,
                    latencyMs = latency,
                    isPlayable = true,
                    httpStatus = statusCode,
                    mimeType = contentType,
                    headers = responseHeaders,
                    errorExplanation = null,
                )
            } else if (isHls) {
                probeHlsSegments(url, bodySnippet, headers, defaultUserAgent, latency, statusCode, contentType, responseHeaders, expectedResolution)
            } else {
                StreamProbeResult(
                    url = url,
                    format = "MP4 Direct",
                    resolution = expectedResolution,
                    latencyMs = latency,
                    isPlayable = true,
                    httpStatus = statusCode,
                    mimeType = contentType,
                    headers = responseHeaders,
                    errorExplanation = null,
                )
            }
        } catch (e: Exception) {
            val latency = kotlin.time.Clock.System
                .now()
                .toEpochMilliseconds() - startTime
            val explanation = NetworkErrorExplainer.explain(e)
            StreamProbeResult(
                url = url,
                format = if (url.contains(".m3u8")) "HLS (m3u8)" else "Direct Video",
                resolution = expectedResolution,
                latencyMs = latency,
                isPlayable = false,
                httpStatus = null,
                mimeType = null,
                headers = headers,
                errorExplanation = explanation,
            )
        }
    }

    private suspend fun probeHlsSegments(
        baseUrl: String,
        manifest: String,
        headers: Map<String, String>,
        userAgent: String,
        initialLatency: Long,
        statusCode: Int,
        contentType: String,
        responseHeaders: Map<String, String>,
        expectedResolution: String,
    ): StreamProbeResult {
        val lines = manifest.lines().map { it.trim() }.filter { it.isNotBlank() }
        val segmentOrPlaylistUri = lines.firstOrNull { !it.startsWith("#") }

        if (segmentOrPlaylistUri == null) {
            return StreamProbeResult(
                url = baseUrl,
                format = "HLS (m3u8)",
                resolution = expectedResolution,
                latencyMs = initialLatency,
                isPlayable = true,
                httpStatus = statusCode,
                mimeType = contentType,
                headers = responseHeaders,
                errorExplanation = null,
            )
        }

        val resolvedUri = resolveRelativeUrl(baseUrl, segmentOrPlaylistUri)
        val segmentStartTime = kotlin.time.Clock.System
            .now()
            .toEpochMilliseconds()

        return try {
            val chunkResponse = httpClient.get(resolvedUri) {
                this.headers {
                    headers.forEach { (k, v) -> set(k, v) }
                    if (!headers.containsKey(HttpHeaders.UserAgent)) {
                        set(HttpHeaders.UserAgent, userAgent)
                    }
                    set(HttpHeaders.Range, "bytes=0-2048")
                }
            }
            val totalLatency = initialLatency + (
                kotlin.time.Clock.System
                    .now()
                    .toEpochMilliseconds() - segmentStartTime
            )
            val chunkStatus = chunkResponse.status.value

            if (chunkStatus in 200..299 || chunkStatus == 206) {
                StreamProbeResult(
                    url = baseUrl,
                    format = "HLS (m3u8)",
                    resolution = expectedResolution,
                    latencyMs = totalLatency,
                    isPlayable = true,
                    httpStatus = chunkStatus,
                    mimeType = contentType,
                    headers = responseHeaders,
                    errorExplanation = null,
                )
            } else {
                StreamProbeResult(
                    url = baseUrl,
                    format = "HLS (m3u8)",
                    resolution = expectedResolution,
                    latencyMs = totalLatency,
                    isPlayable = false,
                    httpStatus = chunkStatus,
                    mimeType = contentType,
                    headers = responseHeaders,
                    errorExplanation = "Сегмент плейлиста недоступен (${NetworkErrorExplainer.explainHttpStatus(chunkStatus)})",
                )
            }
        } catch (e: Exception) {
            StreamProbeResult(
                url = baseUrl,
                format = "HLS (m3u8)",
                resolution = expectedResolution,
                latencyMs = initialLatency,
                isPlayable = false,
                httpStatus = statusCode,
                mimeType = contentType,
                headers = responseHeaders,
                errorExplanation = "Ошибка загрузки сегментов: ${NetworkErrorExplainer.explain(e)}",
            )
        }
    }

    private fun detectFormat(
        url: String,
        contentType: String
    ): String =
        when {
            url.contains(".m3u8") || contentType.contains("mpegurl", ignoreCase = true) -> "HLS (m3u8)"
            url.contains(".mp4") || contentType.contains("mp4", ignoreCase = true) -> "MP4 Direct"
            url.contains(".mkv") || contentType.contains("matroska", ignoreCase = true) -> "MKV Direct"
            else -> "Media Stream"
        }

    private fun resolveRelativeUrl(
        baseUrl: String,
        relative: String
    ): String =
        when {
            relative.startsWith("http://") || relative.startsWith("https://") -> relative
            relative.startsWith("//") -> "https:$relative"
            relative.startsWith("/") -> {
                val root = baseUrl.substringBefore("/", "").ifEmpty { baseUrl }
                val protocol = baseUrl.substringBefore("://", "https")
                val host = baseUrl.substringAfter("://").substringBefore("/")
                "$protocol://$host$relative"
            }
            else -> {
                val baseWithoutFile = baseUrl.substringBeforeLast("/")
                "$baseWithoutFile/$relative"
            }
        }
}
