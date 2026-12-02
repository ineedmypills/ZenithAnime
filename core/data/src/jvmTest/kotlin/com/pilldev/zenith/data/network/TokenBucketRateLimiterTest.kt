package com.pilldev.zenith.data.network

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class TokenBucketRateLimiterTest {
    private class TestTimeSource : TimeSource {
        var currentTimeMs = 0L

        override fun markNow(): TimeMark = TestTimeMark(currentTimeMs)

        private inner class TestTimeMark(
            private val markMs: Long
        ) : TimeMark {
            override fun elapsedNow(): Duration = (currentTimeMs - markMs).milliseconds
        }
    }

    @Test
    fun testInstantBurstUpToCapacity() =
        runBlocking {
            val timeSource = TestTimeSource()
            val delays = mutableListOf<Long>()
            val limiter = TokenBucketRateLimiter(
                maxRequests = 3,
                windowMs = 1000L,
                timeSource = timeSource,
                delayFn = { delays.add(it) },
            )

            limiter.acquire("api.example.com")
            limiter.acquire("api.example.com")
            limiter.acquire("api.example.com")

            // 3 requests within burst capacity -> 0 delays
            assertTrue(delays.isEmpty())
            assertEquals(0.0, limiter.availableTokens("api.example.com"))
        }

    @Test
    fun testThrottleWhenCapacityExhausted() =
        runBlocking {
            val timeSource = TestTimeSource()
            val delays = mutableListOf<Long>()
            val limiter = TokenBucketRateLimiter(
                maxRequests = 2,
                windowMs = 1000L,
                timeSource = timeSource,
                delayFn = {
                    delays.add(it)
                    timeSource.currentTimeMs += it
                },
            )

            limiter.acquire("api.example.com")
            limiter.acquire("api.example.com")
            assertEquals(0, delays.size)

            // 3rd request must wait 500ms (1 token refill at 2 req/sec)
            limiter.acquire("api.example.com")
            assertEquals(listOf(500L), delays)
        }

    @Test
    fun testIndependentDomainBuckets() =
        runBlocking {
            val timeSource = TestTimeSource()
            val delays = mutableListOf<Long>()
            val limiter = TokenBucketRateLimiter(
                maxRequests = 1,
                windowMs = 1000L,
                timeSource = timeSource,
                delayFn = { delays.add(it) },
            )

            limiter.acquire("domain-a.com")
            // Domain A exhausted, but Domain B has its own bucket
            limiter.acquire("domain-b.com")

            assertTrue(delays.isEmpty())
            assertEquals(0.0, limiter.availableTokens("domain-a.com"))
            assertEquals(0.0, limiter.availableTokens("domain-b.com"))
        }

    @Test
    fun testDomainCaseInsensitiveBucket() =
        runBlocking {
            val timeSource = TestTimeSource()
            val delays = mutableListOf<Long>()
            val limiter = TokenBucketRateLimiter(
                maxRequests = 1,
                windowMs = 1000L,
                timeSource = timeSource,
                delayFn = { delays.add(it) },
            )

            limiter.acquire("api.example.com")
            assertEquals(0.0, limiter.availableTokens("API.EXAMPLE.COM"))

            limiter.acquire("API.EXAMPLE.COM")
            assertEquals(1, delays.size)
            assertEquals(1000L, delays[0])
        }

    @Test
    fun testCancellationRefundsToken() =
        runBlocking {
            val timeSource = TestTimeSource()
            val limiter = TokenBucketRateLimiter(
                maxRequests = 1,
                windowMs = 1000L,
                timeSource = timeSource,
                delayFn = { throw CancellationException("Simulated cancellation") },
            )

            limiter.acquire("api.example.com")
            assertEquals(0.0, limiter.availableTokens("api.example.com"))

            // Second call triggers throttle and delayFn throws CancellationException
            assertFailsWith<CancellationException> {
                limiter.acquire("api.example.com")
            }

            // Token refunded back to 0.0 rather than negative
            assertEquals(0.0, limiter.availableTokens("api.example.com"))
        }

    @Test
    fun testTokenRefillOverTime() =
        runBlocking {
            val timeSource = TestTimeSource()
            val delays = mutableListOf<Long>()
            val limiter = TokenBucketRateLimiter(
                maxRequests = 2,
                windowMs = 1000L,
                timeSource = timeSource,
                delayFn = { delays.add(it) },
            )

            limiter.acquire("api.example.com")
            limiter.acquire("api.example.com")
            assertEquals(0.0, limiter.availableTokens("api.example.com"))

            // Advance time by 1000ms -> full refill to 2 tokens
            timeSource.currentTimeMs += 1000L
            assertEquals(2.0, limiter.availableTokens("api.example.com"))

            limiter.acquire("api.example.com")
            limiter.acquire("api.example.com")
            assertTrue(delays.isEmpty())
        }
}
