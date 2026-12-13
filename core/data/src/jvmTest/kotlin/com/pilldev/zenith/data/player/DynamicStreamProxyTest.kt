package com.pilldev.zenith.data.player

import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.provider.model.StreamHeaderUpdateRule
import com.pilldev.zenith.provider.model.StreamSessionConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

class DynamicStreamProxyTest {
    private val testDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = Dispatchers.Unconfined
            override val io: CoroutineDispatcher = Dispatchers.IO
            override val default: CoroutineDispatcher = Dispatchers.Default
            override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
        }

    @Test
    fun rewriteHlsManifest_rewritesRelativeRootAbsoluteAndUriAttributes() {
        val manifest =
            """
            #EXTM3U
            #EXT-X-VERSION:6
            #EXT-X-MAP:URI="init.mp4"
            #EXT-X-KEY:METHOD=AES-128,URI="/keys/1.key"
            #EXTINF:4.0,
            seg_001.m4s
            #EXTINF:4.0,
            https://cdn.example.com/abs/seg_002.m4s?sig=1
            """.trimIndent()

        val proxyPrefix = "http://127.0.0.1:9999/s/abc/p?u="
        val rewritten =
            DynamicStreamProxy.rewriteHlsManifest(
                manifest = manifest,
                baseUrl = "https://cdn.example.com/hls/720p/index.m3u8?token=x",
                proxyPrefix = proxyPrefix,
            )

        val expectedInit = proxyPrefix + DynamicStreamProxy.encodeBase64Url("https://cdn.example.com/hls/720p/init.mp4")
        val expectedKey = proxyPrefix + DynamicStreamProxy.encodeBase64Url("https://cdn.example.com/keys/1.key")
        val expectedSeg1 = proxyPrefix + DynamicStreamProxy.encodeBase64Url("https://cdn.example.com/hls/720p/seg_001.m4s")
        val expectedSeg2 = proxyPrefix + DynamicStreamProxy.encodeBase64Url("https://cdn.example.com/abs/seg_002.m4s?sig=1")

        assertTrue(rewritten.contains("""URI="$expectedInit""""))
        assertTrue(rewritten.contains("""URI="$expectedKey""""))
        assertTrue(rewritten.contains("\n$expectedSeg1\n"))
        assertTrue(rewritten.endsWith(expectedSeg2))
    }

    @Test
    fun extractJsonPath_readsTopLevelAndNestedStringFields() {
        val payload = """{"edge_hash":"abc123","data":{"token":"xyz789"}}"""
        assertEquals("abc123", DynamicStreamProxy.extractJsonPath(payload, "edge_hash"))
        assertEquals("xyz789", DynamicStreamProxy.extractJsonPath(payload, "data.token"))
        assertEquals(null, DynamicStreamProxy.extractJsonPath(payload, "data.missing"))
    }

    @Test
    fun proxy_rotatesHeadersFromWebSocket_rewritesHls_andReportsBytesLoaded() =
        runBlocking {
            val receivedWsMessages = CopyOnWriteArrayList<String>()
            val segmentBytes = ByteArray(1024) { (it % 251).toByte() }

            val upstreamServer =
                embeddedServer(CIO, port = 0, host = "127.0.0.1") {
                    install(WebSockets)
                    routing {
                        webSocket("/ws") {
                            send(Frame.Text("""{"data":{"sessionToken":"rotated_tok_42"}}"""))
                            for (frame in incoming) {
                                if (frame is Frame.Text) {
                                    receivedWsMessages.add(frame.readText())
                                }
                            }
                        }
                        get("/hls/master.m3u8") {
                            if (call.request.headers["X-Dynamic-Auth"] != "Bearer rotated_tok_42") {
                                call.respond(HttpStatusCode.Forbidden, "Missing rotated header")
                                return@get
                            }
                            call.respondText(
                                text = "#EXTM3U\n#EXTINF:4.0,\nseg1.ts\n",
                                contentType = ContentType.parse("application/vnd.apple.mpegurl"),
                            )
                        }
                        get("/hls/seg1.ts") {
                            if (call.request.headers["X-Dynamic-Auth"] != "Bearer rotated_tok_42") {
                                call.respond(HttpStatusCode.Forbidden, "Missing rotated header")
                                return@get
                            }
                            call.respondBytes(segmentBytes, ContentType.Application.OctetStream)
                        }
                    }
                }.start(wait = false)

            val httpClient = HttpClient(OkHttp)
            val proxy = DynamicStreamProxy(httpClient, testDispatchers)

            try {
                val upstreamPort = upstreamServer.engine
                    .resolvedConnectors()
                    .first()
                    .port
                val proxiedEntryUrl =
                    proxy.start(
                        streamUrl = "http://127.0.0.1:$upstreamPort/hls/master.m3u8",
                        staticHeaders = mapOf("Referer" to "https://example.com/"),
                        session =
                            StreamSessionConfig(
                                wsUrl = "ws://127.0.0.1:$upstreamPort/ws",
                                wsInitMessages = listOf("""{"op":"hello"}"""),
                                wsHeartbeatMs = 1_000L,
                                wsHeartbeatTemplate = """{"op":"hb","bytes":{{bytesLoaded}}}""",
                                wsHeaderUpdates =
                                    listOf(
                                        StreamHeaderUpdateRule(
                                            jsonPath = "data.sessionToken",
                                            headerName = "X-Dynamic-Auth",
                                            headerPrefix = "Bearer ",
                                        ),
                                    ),
                                useLocalProxy = true,
                            ),
                    )

                // Wait briefly for WebSocket handshake + initial token push
                delay(350)

                val manifestResp = httpClient.get(proxiedEntryUrl)
                assertEquals(HttpStatusCode.OK, manifestResp.status)
                val rewrittenManifest = manifestResp.bodyAsText()
                val proxiedSegUrl = rewrittenManifest.lineSequence().first { it.startsWith("http://127.0.0.1:") }

                val segResp = httpClient.get(proxiedSegUrl)
                assertEquals(HttpStatusCode.OK, segResp.status)
                assertEquals(1024, segResp.readRawBytes().size)

                // Wait for one heartbeat cycle and verify hello + bytesLoaded > 0
                delay(1_150)
                assertTrue(receivedWsMessages.any { it.contains("hello") })
                assertTrue(
                    "Expected heartbeat with bytesLoaded > 0, got: $receivedWsMessages",
                    receivedWsMessages.any { it.contains("\"op\":\"hb\"") && !it.contains("\"bytes\":0") },
                )
            } finally {
                proxy.stop()
                httpClient.close()
                upstreamServer.stop(gracePeriodMillis = 50, timeoutMillis = 200)
            }
        }
}
