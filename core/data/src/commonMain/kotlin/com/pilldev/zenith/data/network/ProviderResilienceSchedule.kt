package com.pilldev.zenith.data.network

import arrow.resilience.Schedule
import kotlin.math.pow
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

public object ProviderResilienceSchedule {
    /**
     * Creates an Arrow Resilience [Schedule] configured for exponential backoff with full jitter,
     * honoring [RateLimitExceededException.retryAfterMs] headers when present.
     */
    public fun create(
        maxRetries: Int = 3,
        baseDelay: Duration = 1000.milliseconds,
        maxDelay: Duration = 10000.milliseconds,
        multiplier: Double = 2.0,
        jitter: Boolean = true,
        random: Random = Random,
    ): Schedule<Throwable, Duration> =
        scheduleStep(
            attempt = 0,
            maxRetries = maxRetries,
            baseDelay = baseDelay,
            maxDelay = maxDelay,
            multiplier = multiplier,
            jitter = jitter,
            random = random,
        )

    private fun scheduleStep(
        attempt: Int,
        maxRetries: Int,
        baseDelay: Duration,
        maxDelay: Duration,
        multiplier: Double,
        jitter: Boolean,
        random: Random,
    ): Schedule<Throwable, Duration> =
        Schedule { error ->
            if (attempt >= maxRetries) {
                Schedule.Decision.Done(Duration.ZERO)
            } else {
                val delay = calculateDelay(
                    error = error,
                    attempt = attempt,
                    baseDelay = baseDelay,
                    maxDelay = maxDelay,
                    multiplier = multiplier,
                    jitter = jitter,
                    random = random,
                )
                Schedule.Decision.Continue(
                    output = delay,
                    delay = delay,
                    step = scheduleStep(
                        attempt = attempt + 1,
                        maxRetries = maxRetries,
                        baseDelay = baseDelay,
                        maxDelay = maxDelay,
                        multiplier = multiplier,
                        jitter = jitter,
                        random = random,
                    )::invoke,
                )
            }
        }

    internal fun calculateDelay(
        error: Throwable,
        attempt: Int,
        baseDelay: Duration,
        maxDelay: Duration,
        multiplier: Double,
        jitter: Boolean,
        random: Random,
    ): Duration {
        if (error is RateLimitExceededException && error.retryAfterMs != null && error.retryAfterMs > 0L) {
            return error.retryAfterMs.milliseconds.coerceIn(baseDelay, maxDelay)
        }
        val expFactor = multiplier.pow(attempt.toDouble())
        val expMs = (baseDelay.inWholeMilliseconds.toDouble() * expFactor).toLong()
        val boundedExp = expMs.milliseconds.coerceIn(baseDelay, maxDelay)
        return if (jitter) {
            val minDelay = 0L
            val maxDelayMs = boundedExp.inWholeMilliseconds
            val jitteredMs = if (maxDelayMs > minDelay) {
                random.nextLong(minDelay, maxDelayMs + 1)
            } else {
                maxDelayMs
            }
            jitteredMs.milliseconds.coerceIn(Duration.ZERO, maxDelay)
        } else {
            boundedExp
        }
    }
}
