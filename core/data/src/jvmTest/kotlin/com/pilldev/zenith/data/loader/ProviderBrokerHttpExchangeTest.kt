package com.pilldev.zenith.data.loader

import com.pilldev.zenith.provider.ipc.PROVIDER_WORKER_MAX_HTTP_BODY_BYTES
import com.pilldev.zenith.provider.ipc.ProviderBrokerOperation
import com.pilldev.zenith.provider.ipc.ProviderBrokerResult
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderId
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderBrokerHttpExchangeTest {
    private val testManifest =
        PluginManifest(
            id = ProviderId("test.provider"),
            name = "Test Provider",
            version = "1.0.0",
            hosts = listOf("example.com", "api.example.com"),
        )

    @Test
    fun handle_validResponse_streamsBodyDirectly() =
        runTest {
            val expectedPayload = ByteArray(128 * 1024) { (it % 256).toByte() }
            val client =
                HttpClient(
                    MockEngine { request ->
                        assertEquals("https://example.com/stream", request.url.toString())
                        respond(
                            content = ByteReadChannel(expectedPayload),
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, "application/octet-stream"),
                        )
                    },
                )

            val exchange = ProviderBrokerHttpExchange(client, testManifest)
            val response =
                exchange.handle(
                    operation =
                        ProviderBrokerOperation.HttpRequest(
                            url = "https://example.com/stream",
                            method = "GET",
                            headers = emptyMap(),
                        ),
                    requestBody = null,
                )

            val httpResult = response.result as? ProviderBrokerResult.HttpResponse
            assertNotNull(httpResult)
            assertEquals(200, httpResult?.statusCode)
            assertNotNull(response.responseBody)
            assertArrayEquals(expectedPayload, response.responseBody)
        }

    @Test
    fun handle_emptyResponse_returnsEmptyBody() =
        runTest {
            val client =
                HttpClient(
                    MockEngine {
                        respond(
                            content = ByteReadChannel(ByteArray(0)),
                            status = HttpStatusCode.NoContent,
                        )
                    },
                )

            val exchange = ProviderBrokerHttpExchange(client, testManifest)
            val response =
                exchange.handle(
                    operation =
                        ProviderBrokerOperation.HttpRequest(
                            url = "https://example.com/empty",
                            method = "GET",
                            headers = emptyMap(),
                        ),
                    requestBody = null,
                )

            val httpResult = response.result as? ProviderBrokerResult.HttpResponse
            assertNotNull(httpResult)
            assertEquals(204, httpResult?.statusCode)
            assertNotNull(response.responseBody)
            assertEquals(0, response.responseBody?.size)
        }

    @Test
    fun handle_bodyExceedsMaxSize_throwsIllegalArgumentException() =
        runTest {
            val oversizedPayload = ByteArray(PROVIDER_WORKER_MAX_HTTP_BODY_BYTES + 32) { 1 }
            var channelRef: ByteReadChannel? = null
            val client =
                HttpClient(
                    MockEngine {
                        val ch = ByteReadChannel(oversizedPayload)
                        channelRef = ch
                        respond(
                            content = ch,
                            status = HttpStatusCode.OK,
                        )
                    },
                )

            val exchange = ProviderBrokerHttpExchange(client, testManifest)
            val exception =
                assertThrows(IllegalArgumentException::class.java) {
                    kotlinx.coroutines.runBlocking {
                        exchange.handle(
                            operation =
                                ProviderBrokerOperation.HttpRequest(
                                    url = "https://example.com/large",
                                    method = "GET",
                                    headers = emptyMap(),
                                ),
                            requestBody = null,
                        )
                    }
                }

            assertTrue(exception.message?.contains("exceeds the size limit") == true)
            assertTrue(channelRef?.isClosedForRead == true)
        }

    @Test
    fun handle_contentLengthExceedsMaxSize_failsFastBeforeStreaming() =
        runTest {
            val declaredSize = (PROVIDER_WORKER_MAX_HTTP_BODY_BYTES + 1024).toLong()
            var channelRef: ByteReadChannel? = null
            val client =
                HttpClient(
                    MockEngine {
                        val ch = ByteReadChannel(ByteArray(declaredSize.toInt()))
                        channelRef = ch
                        respond(
                            content = ch,
                            status = HttpStatusCode.OK,
                            headers =
                                headersOf(
                                    HttpHeaders.ContentLength,
                                    declaredSize.toString(),
                                ),
                        )
                    },
                )

            val exchange = ProviderBrokerHttpExchange(client, testManifest)
            val exception =
                assertThrows(IllegalArgumentException::class.java) {
                    kotlinx.coroutines.runBlocking {
                        exchange.handle(
                            operation =
                                ProviderBrokerOperation.HttpRequest(
                                    url = "https://example.com/declared-large",
                                    method = "GET",
                                    headers = emptyMap(),
                                ),
                            requestBody = null,
                        )
                    }
                }

            assertTrue(exception.message?.contains("exceeds the size limit") == true)
            assertTrue(channelRef?.isClosedForRead == true)
        }

    @Test
    fun handle_redirect_followsAndStreamsFinalBody() =
        runTest {
            val finalPayload = "Redirected Payload".encodeToByteArray()
            val client =
                HttpClient(
                    MockEngine { request ->
                        if (request.url.toString() == "https://example.com/start") {
                            respond(
                                content = ByteReadChannel(ByteArray(0)),
                                status = HttpStatusCode.Found,
                                headers = headersOf(HttpHeaders.Location, "/destination"),
                            )
                        } else {
                            assertEquals("https://example.com/destination", request.url.toString())
                            respond(
                                content = ByteReadChannel(finalPayload),
                                status = HttpStatusCode.OK,
                            )
                        }
                    },
                )

            val exchange = ProviderBrokerHttpExchange(client, testManifest)
            val response =
                exchange.handle(
                    operation =
                        ProviderBrokerOperation.HttpRequest(
                            url = "https://example.com/start",
                            method = "GET",
                            headers = emptyMap(),
                        ),
                    requestBody = null,
                )

            val httpResult = response.result as? ProviderBrokerResult.HttpResponse
            assertNotNull(httpResult)
            assertEquals(200, httpResult?.statusCode)
            assertArrayEquals(finalPayload, response.responseBody)
        }

    @Test
    fun handle_undeclaredHost_rejectsImmediately() =
        runTest {
            val client = HttpClient(MockEngine { respond("OK") })
            val exchange = ProviderBrokerHttpExchange(client, testManifest)

            assertThrows(IllegalArgumentException::class.java) {
                exchange.validateUrl("https://untrusted.com/api")
            }
        }
}
