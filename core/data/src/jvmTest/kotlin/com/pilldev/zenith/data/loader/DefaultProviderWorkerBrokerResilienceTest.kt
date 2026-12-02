package com.pilldev.zenith.data.loader

import arrow.core.Either
import arrow.resilience.CircuitBreaker
import com.pilldev.zenith.data.network.TokenBucketRateLimiter
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.repository.ProviderSettingsRepository
import com.pilldev.zenith.provider.ipc.ProviderBrokerOperation
import com.pilldev.zenith.provider.ipc.ProviderBrokerResult
import com.pilldev.zenith.provider.ipc.ProviderWorkerFailureCode
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderRateLimitSpec
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class DefaultProviderWorkerBrokerResilienceTest {
    private val testProviderId = ProviderId("resilient-provider")

    private class ManualTimeSource : TimeSource {
        var currentTimeMs = 0L

        override fun markNow(): TimeMark = ManualTimeMark(currentTimeMs)

        private inner class ManualTimeMark(
            private val markMs: Long
        ) : TimeMark {
            override fun elapsedNow(): Duration = (currentTimeMs - markMs).milliseconds
        }
    }

    @Test
    fun testRateLimitExceededReturnsStructuredTypedError() =
        runBlocking {
            val engine = MockEngine {
                respond(
                    content = "Rate limited",
                    status = HttpStatusCode.TooManyRequests,
                    headers = headersOf(HttpHeaders.RetryAfter, "5"),
                )
            }
            val broker = createBroker(engine = engine)

            try {
                val responseEither = broker.execute(
                    ProviderBrokerOperation.HttpRequest(
                        url = "https://allowed.example/api",
                        method = "GET",
                    ),
                )

                assertIs<Either.Left<DomainError>>(responseEither)
                val error = responseEither.value
                assertIs<DomainError.ProviderRateLimited>(error)
                assertEquals("resilient-provider", error.providerId)
                assertEquals("allowed.example", error.host)
                assertEquals(5000L, error.retryAfterMs)
                assertTrue(error.message.contains("5000ms"))

                assertEquals(error, broker.lastDomainError.value)
                assertEquals(5000L, broker.rateLimitCountdownMs.value)

                // handle() converts to Failure with RESOURCE_LIMIT
                val handleResponse = broker.handle(
                    ProviderBrokerOperation.HttpRequest(
                        url = "https://allowed.example/api",
                        method = "GET",
                    ),
                    null,
                )
                assertIs<ProviderBrokerResult.Failed>(handleResponse.result)
                assertEquals(ProviderWorkerFailureCode.RESOURCE_LIMIT, (handleResponse.result as ProviderBrokerResult.Failed).code)
            } finally {
                broker.close()
            }
        }

    @Test
    fun testAntiBotChallengeReturnsStructuredTypedError() =
        runBlocking {
            val engine = MockEngine {
                respond(
                    content = "Challenge",
                    status = HttpStatusCode.Forbidden,
                    headers = headersOf("cf-mitigated", "challenge"),
                )
            }
            val broker = createBroker(engine = engine)

            try {
                val responseEither = broker.execute(
                    ProviderBrokerOperation.HttpRequest(
                        url = "https://allowed.example/api",
                        method = "GET",
                    ),
                )

                assertIs<Either.Left<DomainError>>(responseEither)
                val error = responseEither.value
                assertIs<DomainError.ProviderAntiBotChallenge>(error)
                assertEquals("resilient-provider", error.providerId)
                assertEquals("allowed.example", error.host)
                assertTrue(error.details.contains("Anti-bot challenge"))
                assertEquals(error, broker.lastDomainError.value)
            } finally {
                broker.close()
            }
        }

    @Test
    fun testCircuitBreakerTripsAndFailsFast() =
        runBlocking {
            var callCount = 0
            val engine = MockEngine {
                callCount++
                throw okio.IOException("Connection refused to remote server")
            }
            val customCircuitBreaker = CircuitBreaker(
                openingStrategy = CircuitBreaker.OpeningStrategy.Count(maxFailures = 1),
                resetTimeout = 60.seconds,
                exponentialBackoffFactor = 1.0,
                maxResetTimeout = 60.seconds,
            )
            val broker = createBroker(
                engine = engine,
                circuitBreaker = customCircuitBreaker,
            )

            try {
                // First failure
                broker.execute(ProviderBrokerOperation.HttpRequest(url = "https://allowed.example/error", method = "GET"))
                // Second failure trips circuit breaker
                broker.execute(ProviderBrokerOperation.HttpRequest(url = "https://allowed.example/error", method = "GET"))

                // Each failure performs 1 initial attempt + 3 resilience retries = 4 calls.
                // 2 failures = 8 total calls before circuit trips.
                assertEquals(8, callCount)

                // Third call fails fast without hitting engine!
                val fastFailEither = broker.execute(
                    ProviderBrokerOperation.HttpRequest(url = "https://allowed.example/error", method = "GET"),
                )
                assertIs<Either.Left<DomainError>>(fastFailEither)
                val error = fastFailEither.value
                assertIs<DomainError.CircuitOpen>(error)
                assertEquals("resilient-provider", error.provider)
                assertEquals(60_000L, error.resetTimeoutMs)
                assertEquals(60_000L, broker.rateLimitCountdownMs.value)
                assertEquals(8, callCount) // Call count remains 8 because request was short-circuited!
            } finally {
                broker.close()
            }
        }

    @Test
    fun testManifestRateLimitEnforcedViaTokenBucket() =
        runBlocking {
            var callCount = 0
            val engine = MockEngine {
                callCount++
                respond(content = "OK", status = HttpStatusCode.OK)
            }
            val timeSource = ManualTimeSource()
            val delays = mutableListOf<Long>()
            val rateLimiter = TokenBucketRateLimiter(
                maxRequests = 2,
                windowMs = 1000L,
                timeSource = timeSource,
                delayFn = {
                    delays.add(it)
                    timeSource.currentTimeMs += it
                },
            )
            val broker = createBroker(
                engine = engine,
                rateLimitSpec = ProviderRateLimitSpec(maxRequests = 2, windowMs = 1000L),
                rateLimiter = rateLimiter,
            )

            try {
                // Request 1 and 2 proceed immediately
                broker.execute(ProviderBrokerOperation.HttpRequest(url = "https://allowed.example/1", method = "GET"))
                broker.execute(ProviderBrokerOperation.HttpRequest(url = "https://allowed.example/2", method = "GET"))
                assertEquals(2, callCount)
                assertEquals(0, delays.size)

                // Request 3 is throttled transparently
                broker.execute(ProviderBrokerOperation.HttpRequest(url = "https://allowed.example/3", method = "GET"))
                assertEquals(3, callCount)
                assertEquals(listOf(500L), delays)
                assertNull(broker.lastDomainError.value)
            } finally {
                broker.close()
            }
        }

    private fun createBroker(
        engine: MockEngine,
        hosts: List<String> = listOf("allowed.example"),
        rateLimitSpec: ProviderRateLimitSpec? = null,
        circuitBreaker: CircuitBreaker = CircuitBreaker(
            openingStrategy = CircuitBreaker.OpeningStrategy.Count(maxFailures = 5),
            resetTimeout = 10.seconds,
            exponentialBackoffFactor = 2.0,
            maxResetTimeout = 60.seconds,
        ),
        rateLimiter: TokenBucketRateLimiter? = rateLimitSpec?.let {
            TokenBucketRateLimiter(maxRequests = it.maxRequests, windowMs = it.windowMs)
        },
    ): DefaultProviderWorkerBroker =
        DefaultProviderWorkerBroker(
            manifest = PluginManifest(
                id = testProviderId,
                name = "Resilient Test Provider",
                version = "1.0",
                hosts = hosts,
                rateLimit = rateLimitSpec,
            ),
            engine = engine,
            settingsRepository = object : ProviderSettingsRepository {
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
            },
            circuitBreaker = circuitBreaker,
            rateLimiter = rateLimiter,
        )
}
