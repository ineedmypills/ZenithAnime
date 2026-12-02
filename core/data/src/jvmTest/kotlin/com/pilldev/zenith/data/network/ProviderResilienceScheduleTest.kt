package com.pilldev.zenith.data.network

import arrow.resilience.retry
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class ProviderResilienceScheduleTest {
    @Test
    fun testScheduleRetriesUpToMaxAttempts() =
        runBlocking {
            val schedule = ProviderResilienceSchedule.create(
                maxRetries = 3,
                baseDelay = 10.milliseconds,
                maxDelay = 100.milliseconds,
            )

            var attempts = 0
            val exception = assertFailsWith<IllegalStateException> {
                schedule.retry {
                    attempts++
                    throw IllegalStateException("Persistent failure")
                }
            }

            assertEquals("Persistent failure", exception.message)
            assertEquals(4, attempts) // 1 initial + 3 retries = 4
        }

    @Test
    fun testScheduleHonorsRetryAfterHeader() =
        runBlocking {
            val schedule = ProviderResilienceSchedule.create(
                maxRetries = 2,
                baseDelay = 5.milliseconds,
                maxDelay = 1.seconds,
            )

            var attempts = 0
            val result = schedule.retry {
                attempts++
                if (attempts == 1) {
                    throw RateLimitExceededException(
                        providerId = ProviderId("test"),
                        host = "api.test",
                        retryAfterMs = 20L,
                    )
                }
                "recovered"
            }

            assertEquals("recovered", result)
            assertEquals(2, attempts)
        }

    @Test
    fun testScheduleStepDelays() =
        runBlocking {
            val schedule = ProviderResilienceSchedule.create(
                maxRetries = 2,
                baseDelay = 1000.milliseconds,
                maxDelay = 10000.milliseconds,
                jitter = false,
            )
            val ex1 = RateLimitExceededException(ProviderId("test"), "host", 5000L)
            val dec1 = schedule.step(ex1)
            assertEquals(5000L, (dec1 as arrow.resilience.Schedule.Decision.Continue).delay.inWholeMilliseconds)
            val dec2 = dec1.step(ex1)
            assertEquals(5000L, (dec2 as arrow.resilience.Schedule.Decision.Continue).delay.inWholeMilliseconds)
        }

    @Test
    fun testScheduleSucceedsWithoutRetryOnNormalExecution() =
        runBlocking {
            val schedule = ProviderResilienceSchedule.create(
                maxRetries = 3,
                baseDelay = 10.milliseconds,
                maxDelay = 100.milliseconds,
            )

            var attempts = 0
            val result = schedule.retry {
                attempts++
                "immediate"
            }

            assertEquals("immediate", result)
            assertEquals(1, attempts)
        }
}
