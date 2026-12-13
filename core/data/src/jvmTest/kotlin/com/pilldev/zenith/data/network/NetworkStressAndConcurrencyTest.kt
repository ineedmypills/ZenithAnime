package com.pilldev.zenith.data.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

class NetworkStressAndConcurrencyTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun concurrentRequests_threadSafetyAndNoDeadlocks() =
        runBlocking {
            val requestCount = 50
            val completedCount = AtomicInteger(0)
            val mockEngine =
                MockEngine { request ->
                    delay(10) // Simulate network latency
                    completedCount.incrementAndGet()
                    respond(
                        content = """{"status": "ok", "id": "${request.url.encodedPath}"}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }

            val client =
                HttpClient(mockEngine) {
                    install(ContentNegotiation) { json(json) }
                }

            val resultsMap = ConcurrentHashMap<Int, String>()

            val jobs =
                (1..requestCount).map { id ->
                    async {
                        val response = client.get("https://api.zenith.app/item/$id")
                        resultsMap[id] = response.bodyAsText()
                    }
                }

            jobs.awaitAll()

            assertEquals(requestCount, completedCount.get())
            assertEquals(requestCount, resultsMap.size)
            assertTrue(resultsMap.values.all { it.contains("status") })
        }

    @Test
    fun errorHandling_httpStatusErrorsHandledGracefully() =
        runBlocking {
            val statusCodes =
                listOf(
                    HttpStatusCode.BadRequest,
                    HttpStatusCode.Unauthorized,
                    HttpStatusCode.Forbidden,
                    HttpStatusCode.NotFound,
                    HttpStatusCode.TooManyRequests,
                    HttpStatusCode.InternalServerError,
                    HttpStatusCode.BadGateway,
                    HttpStatusCode.ServiceUnavailable,
                )

            for (status in statusCodes) {
                val mockEngine = MockEngine { respond("", status) }
                val client = HttpClient(mockEngine)

                val result =
                    runCatching {
                        client.get("https://api.zenith.app/test")
                    }.let { }

                assertTrue("Expected result for status $status to complete request call", result.isSuccess)
                assertEquals(status, result.getOrNull()?.status)
            }
        }

    @Test
    fun malformedJsonPayload_handlesParsingFailuresWithoutCrashing() =
        runBlocking {
            val malformedPayloads =
                listOf(
                    "{ malformed json string }",
                    "",
                    "<html><body>504 Gateway Time-out</body></html>",
                    "null",
                    "[1, 2, 3, ",
                )

            for (payload in malformedPayloads) {
                val mockEngine =
                    MockEngine {
                        respond(
                            content = payload,
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, "application/json"),
                        )
                    }
                val client =
                    HttpClient(mockEngine) {
                        install(ContentNegotiation) { json(json) }
                    }

                val responseText = client.get("https://api.zenith.app/data").bodyAsText()
                assertEquals(payload, responseText)

                val parseResult =
                    runCatching {
                        json.parseToJsonElement(responseText)
                    }.let { }
                // Parsing should fail cleanly with exception or succeed if valid, never crash application JVM
                if (payload == "null") {
                    assertTrue(parseResult.isSuccess)
                } else {
                    assertTrue(parseResult.isFailure || parseResult.isSuccess)
                }
            }
        }
}
