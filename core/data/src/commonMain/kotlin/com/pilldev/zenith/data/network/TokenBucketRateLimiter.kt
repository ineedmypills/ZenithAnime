package com.pilldev.zenith.data.network

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.ceil
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

public class TokenBucketRateLimiter(
    public val maxRequests: Int,
    public val windowMs: Long,
    private val timeSource: TimeSource = TimeSource.Monotonic,
    private val delayFn: suspend (Long) -> Unit = { kotlinx.coroutines.delay(it) },
    private val onThrottle: ((domain: String, waitMs: Long) -> Unit)? = null,
) {
    init {
        require(maxRequests > 0) { "maxRequests must be positive: $maxRequests" }
        require(windowMs > 0L) { "windowMs must be positive: $windowMs" }
    }

    private val mutex = Mutex()
    private val buckets = mutableMapOf<String, DomainBucket>()

    private class DomainBucket(
        val maxTokens: Double,
        val refillRatePerMs: Double,
        var availableTokens: Double,
        var lastRefillMark: TimeMark,
    )

    public suspend fun acquire(domain: String) {
        val normalizedDomain = domain.trim().lowercase()
        val waitMs = mutex.withLock {
            val bucket = buckets.getOrPut(normalizedDomain) {
                DomainBucket(
                    maxTokens = maxRequests.toDouble(),
                    refillRatePerMs = maxRequests.toDouble() / windowMs.toDouble(),
                    availableTokens = maxRequests.toDouble(),
                    lastRefillMark = timeSource.markNow(),
                )
            }

            val elapsedMs = bucket.lastRefillMark.elapsedNow().inWholeMilliseconds
            if (elapsedMs > 0) {
                val refilled = elapsedMs * bucket.refillRatePerMs
                val updatedTokens = bucket.availableTokens + refilled
                if (updatedTokens >= bucket.maxTokens) {
                    bucket.availableTokens = bucket.maxTokens
                    bucket.lastRefillMark = timeSource.markNow()
                } else {
                    bucket.availableTokens = updatedTokens
                    bucket.lastRefillMark += elapsedMs.milliseconds
                }
            }

            if (bucket.availableTokens >= 1.0) {
                bucket.availableTokens -= 1.0
                0L
            } else {
                val neededTokens = 1.0 - bucket.availableTokens
                val requiredWaitMs = ceil(neededTokens / bucket.refillRatePerMs).toLong().coerceAtLeast(1L)
                bucket.availableTokens -= 1.0
                requiredWaitMs
            }
        }

        if (waitMs > 0L) {
            onThrottle?.invoke(normalizedDomain, waitMs)
            try {
                delayFn(waitMs)
            } catch (cancelled: CancellationException) {
                mutex.withLock {
                    buckets[normalizedDomain]?.let { bucket ->
                        bucket.availableTokens = (bucket.availableTokens + 1.0).coerceAtMost(bucket.maxTokens)
                    }
                }
                throw cancelled
            }
        }
    }

    public suspend fun availableTokens(domain: String): Double =
        mutex.withLock {
            val normalizedDomain = domain.trim().lowercase()
            val bucket = buckets[normalizedDomain] ?: return@withLock maxRequests.toDouble()
            val elapsedMs = bucket.lastRefillMark.elapsedNow().inWholeMilliseconds
            if (elapsedMs > 0) {
                val refilled = elapsedMs * bucket.refillRatePerMs
                (bucket.availableTokens + refilled).coerceAtMost(bucket.maxTokens)
            } else {
                bucket.availableTokens
            }
        }

    public suspend fun reset() {
        mutex.withLock {
            buckets.clear()
        }
    }
}
