package com.pilldev.zenith.data.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DnsOverHttpsResolverTest {
    @Test
    fun resolveIpsParsesARecordsSuccessfully() =
        runTest {
            val mockEngine = MockEngine { request ->
                assertEquals("cloudflare-dns.com", request.url.host)
                assertEquals("/dns-query", request.url.encodedPath)
                assertEquals("example.com", request.url.parameters["name"])
                assertEquals("A", request.url.parameters["type"])
                assertEquals("application/dns-json", request.headers["Accept"])

                respond(
                    content =
                        """
                        {
                          "Status": 0,
                          "TC": false,
                          "RD": true,
                          "RA": true,
                          "AD": false,
                          "CD": false,
                          "Question": [
                            { "name": "example.com.", "type": 1 }
                          ],
                          "Answer": [
                            { "name": "example.com.", "type": 1, "TTL": 300, "data": "104.21.32.1" },
                            { "name": "example.com.", "type": 1, "TTL": 300, "data": "172.67.182.2" },
                            { "name": "example.com.", "type": 28, "TTL": 300, "data": "2606:4700:3033::6815:2001" }
                          ]
                        }
                        """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }

            val client = HttpClient(mockEngine)
            val resolver = DnsOverHttpsResolver(httpClient = client)

            val ips = resolver.resolveIps("https://example.com/animes")
            assertEquals(2, ips.size)
            assertEquals(listOf("104.21.32.1", "172.67.182.2"), ips)
        }

    @Test
    fun resolveIpsCleansHostWithPortAndScheme() =
        runTest {
            var requestedHost: String? = null
            val mockEngine = MockEngine { request ->
                requestedHost = request.url.parameters["name"]
                respond(
                    content = """{"Status": 0, "Answer": [{"name": "example.com.", "type": 1, "TTL": 60, "data": "1.2.3.4"}]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }

            val client = HttpClient(mockEngine)
            val resolver = DnsOverHttpsResolver(httpClient = client)

            val ips = resolver.resolveIps("https://example.com:8080/video/123")
            assertEquals("example.com", requestedHost)
            assertEquals(listOf("1.2.3.4"), ips)
        }

    @Test
    fun resolveIpsReturnsEmptyListWhenNoAnswersOrNonZeroStatus() =
        runTest {
            val mockEngine = MockEngine {
                respond(
                    content = """{"Status": 3, "Answer": null}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }

            val client = HttpClient(mockEngine)
            val resolver = DnsOverHttpsResolver(httpClient = client)

            val ips = resolver.resolveIps("nonexistent.invalid")
            assertTrue(ips.isEmpty())
        }

    @Test
    fun resolveIpsReturnsEmptyListOnHttpError() =
        runTest {
            val mockEngine = MockEngine {
                respond(
                    content = "Internal Server Error",
                    status = HttpStatusCode.InternalServerError,
                )
            }

            val client = HttpClient(mockEngine)
            val resolver = DnsOverHttpsResolver(httpClient = client)

            val ips = resolver.resolveIps("example.com")
            assertTrue(ips.isEmpty())
        }

    @Test
    fun resolveIpsReturnsEmptyListOnMalformedJsonOrNetworkException() =
        runTest {
            val mockEngine = MockEngine {
                respond(
                    content = "{ invalid json content",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }

            val client = HttpClient(mockEngine)
            val resolver = DnsOverHttpsResolver(httpClient = client)

            val ips = resolver.resolveIps("example.com")
            assertTrue(ips.isEmpty())
        }
}
