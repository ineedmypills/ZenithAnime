package com.pilldev.zenith.data.network

import com.pilldev.zenith.data.context.DefaultProviderContext
import com.pilldev.zenith.domain.repository.ProviderSettingsRepository
import com.pilldev.zenith.provider.model.ProviderId
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ProviderResiliencePluginTest {
    private val testProviderId = ProviderId("test-provider")

    @Test
    fun testNormalResponsePassesWithoutRetry() =
        runTest {
            var callCount = 0
            val mockEngine = MockEngine {
                callCount++
                respond("OK", HttpStatusCode.OK)
            }
            val recordedDelays = mutableListOf<Long>()

            val client = HttpClient(mockEngine) {
                install(ProviderResiliencePlugin) {
                    providerId = testProviderId
                    delay = { recordedDelays.add(it) }
                }
            }

            val response = client.get("https://example.com/api")
            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals("OK", response.bodyAsText())
            assertEquals(1, callCount)
            assertTrue(recordedDelays.isEmpty())
        }

    @Test
    fun testRateLimitRetriesWithRetryAfterHeader() =
        runTest {
            var callCount = 0
            val mockEngine = MockEngine {
                callCount++
                if (callCount == 1) {
                    respond(
                        content = "Rate limited",
                        status = HttpStatusCode.TooManyRequests,
                        headers = headersOf(HttpHeaders.RetryAfter, "3"),
                    )
                } else {
                    respond("Success after rate limit", HttpStatusCode.OK)
                }
            }
            val recordedDelays = mutableListOf<Long>()

            val client = HttpClient(mockEngine) {
                install(ProviderResiliencePlugin) {
                    providerId = testProviderId
                    delay = { recordedDelays.add(it) }
                }
            }

            val response = client.get("https://example.com/api")
            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals("Success after rate limit", response.bodyAsText())
            assertEquals(2, callCount)
            assertEquals(listOf(3000L), recordedDelays)
        }

    @Test
    fun testRateLimitExhaustedThrowsTypedException() =
        runTest {
            var callCount = 0
            val mockEngine = MockEngine {
                callCount++
                respond(
                    content = "Still rate limited",
                    status = HttpStatusCode.TooManyRequests,
                    headers = headersOf(HttpHeaders.RetryAfter, "5"),
                )
            }
            val recordedDelays = mutableListOf<Long>()

            val client = HttpClient(mockEngine) {
                install(ProviderResiliencePlugin) {
                    providerId = testProviderId
                    maxRetries = 2
                    delay = { recordedDelays.add(it) }
                }
            }

            val exception = assertFailsWith<RateLimitExceededException> {
                client.get("https://example.com/api")
            }
            assertEquals(testProviderId, exception.providerId)
            assertEquals("example.com", exception.host)
            assertEquals(5000L, exception.retryAfterMs)
            assertEquals(3, callCount) // initial attempt + 2 retries
            assertEquals(listOf(5000L, 5000L), recordedDelays)
        }

    @Test
    fun testServiceUnavailableExponentialBackoff() =
        runTest {
            var callCount = 0
            val mockEngine = MockEngine {
                callCount++
                if (callCount < 3) {
                    respond("Service Unavailable", HttpStatusCode.ServiceUnavailable)
                } else {
                    respond("Recovered", HttpStatusCode.OK)
                }
            }
            val recordedDelays = mutableListOf<Long>()

            val client = HttpClient(mockEngine) {
                install(ProviderResiliencePlugin) {
                    providerId = testProviderId
                    baseDelayMs = 1000L
                    maxRetries = 3
                    jitter = false
                    delay = { recordedDelays.add(it) }
                }
            }

            val response = client.get("https://example.com/api")
            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals("Recovered", response.bodyAsText())
            assertEquals(3, callCount)
            assertEquals(listOf(1000L, 2000L), recordedDelays)
        }

    @Test
    fun testServiceUnavailableExponentialBackoffWithFullJitter() =
        runTest {
            var callCount = 0
            val mockEngine = MockEngine {
                callCount++
                if (callCount < 3) {
                    respond("Service Unavailable", HttpStatusCode.ServiceUnavailable)
                } else {
                    respond("Recovered", HttpStatusCode.OK)
                }
            }
            val recordedDelays = mutableListOf<Long>()

            val client = HttpClient(mockEngine) {
                install(ProviderResiliencePlugin) {
                    providerId = testProviderId
                    baseDelayMs = 1000L
                    maxRetries = 3
                    jitter = true
                    delay = { recordedDelays.add(it) }
                }
            }

            val response = client.get("https://example.com/api")
            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals(3, callCount)
            assertEquals(2, recordedDelays.size)
            assertTrue(recordedDelays[0] in 0L..1000L)
            assertTrue(recordedDelays[1] in 0L..2000L)
        }

    @Test
    fun testAntiBotChallengeFailsImmediatelyWithoutRetries() =
        runTest {
            var callCount = 0
            val mockEngine = MockEngine {
                callCount++
                respond(
                    content = "Challenge",
                    status = HttpStatusCode.Forbidden,
                    headers = headersOf("cf-mitigated", "challenge"),
                )
            }
            val recordedDelays = mutableListOf<Long>()

            val client = HttpClient(mockEngine) {
                install(ProviderResiliencePlugin) {
                    providerId = testProviderId
                    maxRetries = 3
                    delay = { recordedDelays.add(it) }
                }
            }

            val exception = assertFailsWith<AntiBotChallengeException> {
                client.get("https://example.com/api")
            }
            assertEquals(testProviderId, exception.providerId)
            assertEquals("example.com", exception.host)
            assertEquals(1, callCount) // Fast fails on attempt 1!
            assertTrue(recordedDelays.isEmpty())
        }

    @Test
    fun testDefaultProviderContextWithResilienceAndHostFilter() =
        runTest {
            var callCount = 0
            val mockEngine = MockEngine { request ->
                callCount++
                if (request.url.host == "allowed.org") {
                    if (callCount == 1) {
                        respond("Rate limited", HttpStatusCode.TooManyRequests, headersOf(HttpHeaders.RetryAfter, "2"))
                    } else {
                        respond("OK", HttpStatusCode.OK)
                    }
                } else {
                    respond("Forbidden", HttpStatusCode.Forbidden)
                }
            }
            val recordedDelays = mutableListOf<Long>()

            val dummySettings = object : ProviderSettingsRepository {
                override fun getSetting(
                    providerId: ProviderId,
                    key: String,
                    defaultValue: String?
                ): String? = defaultValue

                override fun setSetting(
                    providerId: ProviderId,
                    key: String,
                    value: String?
                ) {}

                override fun observeSetting(
                    providerId: ProviderId,
                    key: String,
                    defaultValue: String?
                ): Flow<String?> = flowOf(defaultValue)
            }

            val context = DefaultProviderContext(
                providerId = testProviderId,
                rawHttpClient = HttpClient(mockEngine),
                settingsRepository = dummySettings,
                allowedHosts = listOf("allowed.org"),
                resilienceConfig = {
                    delay = { recordedDelays.add(it) }
                },
            )

            val res = context.httpClient.get("https://allowed.org/data")
            assertEquals(HttpStatusCode.OK, res.status)
            assertEquals(2, callCount)
            assertEquals(listOf(2000L), recordedDelays)

            assertFailsWith<HostAccessDeniedException> {
                context.httpClient.get("https://forbidden.org/data")
            }
        }
}
