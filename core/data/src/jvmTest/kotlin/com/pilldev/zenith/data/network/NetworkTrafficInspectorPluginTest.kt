package com.pilldev.zenith.data.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NetworkTrafficInspectorPluginTest {
    @Test
    fun buildCurlSnippet_generatesCorrectCurlCommand() {
        val headers = headersOf(
            "User-Agent" to listOf("Zenith/1.0"),
            "Accept" to listOf("application/json"),
        )
        val curl = buildCurlSnippet(
            method = "GET",
            url = "https://api.example.com/anime/1",
            headers = headers,
            body = null,
        )

        assertTrue(curl.startsWith("curl -X GET \"https://api.example.com/anime/1\""))
        assertTrue(curl.contains("-H \"User-Agent: Zenith/1.0\""))
        assertTrue(curl.contains("-H \"Accept: application/json\""))
    }

    @Test
    fun buildCurlSnippet_includesPayloadForPost() {
        val headers = headersOf(
            HttpHeaders.ContentType to listOf("application/json"),
        )
        val payload = """{"query":"naruto"}"""
        val curl = buildCurlSnippet(
            method = "POST",
            url = "https://api.example.com/search",
            headers = headers,
            body = payload,
        )

        assertTrue(curl.contains("curl -X POST"))
        assertTrue(curl.contains("""--data "{\"query\":\"naruto\"}""""))
    }

    @Test
    fun inspectorPlugin_capturesSuccessfulTrafficAndLatency() =
        runTest {
            val capturedEntries = mutableListOf<NetworkTrafficEntry>()
            val mockEngine = MockEngine { _ ->
                respond(
                    content = """{"status":"ok"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }

            val client = HttpClient(mockEngine) {
                install(NetworkTrafficInspectorPlugin) {
                    onTrafficLogged = { capturedEntries.add(it) }
                }
            }

            val response = client.get("https://example.com/test") {
                header("X-Custom", "Value123")
            }

            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals(1, capturedEntries.size)
            val entry = capturedEntries.first()
            assertEquals("GET", entry.method)
            assertEquals("https://example.com/test", entry.url)
            assertEquals(200, entry.statusCode)
            assertTrue(entry.durationMs >= 0)
            assertTrue(entry.curlSnippet.contains("-H \"X-Custom: Value123\""))
        }

    @Test
    fun inspectorPlugin_capturesFailedRequests() =
        runTest {
            val capturedEntries = mutableListOf<NetworkTrafficEntry>()
            val mockEngine = MockEngine { _ ->
                respondError(HttpStatusCode.InternalServerError, "Server Error")
            }

            val client = HttpClient(mockEngine) {
                install(NetworkTrafficInspectorPlugin) {
                    onTrafficLogged = { capturedEntries.add(it) }
                }
            }

            val response = client.get("https://example.com/error")
            assertEquals(HttpStatusCode.InternalServerError, response.status)
            assertEquals(1, capturedEntries.size)
            val entry = capturedEntries.first()
            assertEquals(500, entry.statusCode)
        }

    @Test
    fun buildCurlSnippet_redactsSensitiveAuthorizationAndCookieHeaders() {
        val headers = headersOf(
            HttpHeaders.Authorization to listOf("Bearer my_super_secret_token_12345"),
            "Cookie" to listOf("session_id=abcdef123456"),
            "Proxy-Authorization" to listOf("Basic dXNlcjpwYXNz"),
        )
        val curl = buildCurlSnippet(
            method = "GET",
            url = "https://api.example.com/user",
            headers = headers,
            body = null,
        )

        assertTrue(curl.contains("-H \"Authorization: Bearer [REDACTED]\""))
        assertTrue(curl.contains("-H \"Cookie: [REDACTED]\""))
        assertTrue(curl.contains("-H \"Proxy-Authorization: [REDACTED]\""))
        assertTrue(!curl.contains("my_super_secret_token_12345"))
        assertTrue(!curl.contains("session_id=abcdef123456"))
    }
}
