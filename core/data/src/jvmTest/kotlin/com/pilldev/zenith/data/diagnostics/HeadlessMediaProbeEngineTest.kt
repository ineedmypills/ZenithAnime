package com.pilldev.zenith.data.diagnostics

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HeadlessMediaProbeEngineTest {
    @Test
    fun probeStream_validHlsManifestAndSegment_returnsPlayable() =
        runBlocking {
            val masterPlaylist =
                """
                #EXTM3U
                #EXT-X-VERSION:3
                #EXT-X-STREAM-INF:BANDWIDTH=4500000,RESOLUTION=1920x1080
                segment_1080p.m3u8
                """.trimIndent()

            val segmentM3u8 =
                """
                #EXTM3U
                #EXT-X-TARGETDURATION:10
                #EXTINF:10.0,
                https://stream.host/chunk_001.ts
                #EXT-X-ENDLIST
                """.trimIndent()

            val mockEngine = MockEngine { request ->
                when {
                    request.url.encodedPath.endsWith("master.m3u8") -> respond(
                        content = masterPlaylist,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/vnd.apple.mpegurl"),
                    )
                    request.url.encodedPath.endsWith("segment_1080p.m3u8") -> respond(
                        content = segmentM3u8,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/vnd.apple.mpegurl"),
                    )
                    request.url.encodedPath.endsWith("chunk_001.ts") -> respond(
                        content = ByteArray(1024) { 0x47.toByte() }, // MPEG-TS sync byte
                        status = HttpStatusCode.PartialContent,
                        headers = headersOf(HttpHeaders.ContentType, "video/mp2t"),
                    )
                    else -> respondError(HttpStatusCode.NotFound)
                }
            }

            val client = HttpClient(mockEngine)
            val prober = HeadlessMediaProbeEngine(client)

            val result = prober.probeStream(
                url = "https://stream.host/master.m3u8",
                expectedResolution = "1080p",
            )

            assertTrue(result.isPlayable)
            assertEquals("HLS (m3u8)", result.format)
            assertEquals("1080p", result.resolution)
            assertTrue(result.latencyMs >= 0)
        }

    @Test
    fun probeStream_http403Forbidden_returnsNotPlayableWithExplanation() =
        runBlocking {
            val mockEngine = MockEngine {
                respond(
                    content = "Access Denied: Hotlinking forbidden",
                    status = HttpStatusCode.Forbidden,
                    headers = headersOf(HttpHeaders.ContentType, "text/plain"),
                )
            }

            val client = HttpClient(mockEngine)
            val prober = HeadlessMediaProbeEngine(client)

            val result = prober.probeStream(
                url = "https://stream.host/protected/video.mp4",
            )

            assertFalse(result.isPlayable)
            assertEquals(403, result.httpStatus)
            assertNotNull(result.errorExplanation)
            assertTrue(result.errorExplanation?.contains("403") == true)
        }

    @Test
    fun probeStream_validMp4_returnsPlayable() =
        runBlocking {
            val mockEngine = MockEngine {
                respond(
                    content = ByteArray(2048) { 0x00 },
                    status = HttpStatusCode.PartialContent,
                    headers = headersOf(HttpHeaders.ContentType, "video/mp4"),
                )
            }

            val client = HttpClient(mockEngine)
            val prober = HeadlessMediaProbeEngine(client)

            val result = prober.probeStream(
                url = "https://cdn.host/videos/sample.mp4",
                expectedResolution = "720p",
            )

            assertTrue(result.isPlayable)
            assertEquals("MP4 Direct", result.format)
            assertEquals(206, result.httpStatus)
        }
}
