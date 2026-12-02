package com.pilldev.zenith.data.network

import co.touchlab.kermit.Logger
import io.ktor.util.collections.ConcurrentMap
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

public enum class CircuitBreakerState {
    CLOSED,
    OPEN,
    HALF_OPEN,
}

public class CircuitBreakerOpenException(
    public val providerKey: String,
    public val remainingCooldownMs: Long,
) : Exception("Provider $providerKey circuit is OPEN for another ${remainingCooldownMs}ms")

public class ProviderCircuitBreaker(
    public val failureThreshold: Int = 3,
    public val baseCooldown: Duration = 30.seconds,
    public val maxCooldown: Duration = 300.seconds,
    private val timeProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    private val logger = Logger.withTag("ProviderCircuitBreaker")

    private data class ProviderStats(
        val consecutiveFailures: Int = 0,
        val state: CircuitBreakerState = CircuitBreakerState.CLOSED,
        val lastFailureTimestampMs: Long = 0L,
        val currentCooldownMs: Long = 0L,
    )

    private val stats = ConcurrentMap<String, ProviderStats>()

    public fun getState(key: String): CircuitBreakerState {
        val current = stats[key] ?: return CircuitBreakerState.CLOSED
        if (current.state != CircuitBreakerState.OPEN) return current.state

        val now = timeProvider()
        val elapsed = now - current.lastFailureTimestampMs
        return if (elapsed >= current.currentCooldownMs) {
            CircuitBreakerState.HALF_OPEN
        } else {
            CircuitBreakerState.OPEN
        }
    }

    public fun canExecute(key: String): Boolean = getState(key) != CircuitBreakerState.OPEN

    public suspend fun <T> execute(
        key: String,
        block: suspend () -> T
    ): T {
        val state = getState(key)
        if (state == CircuitBreakerState.OPEN) {
            val current = stats[key]
            val now = timeProvider()
            val remaining = ((current?.lastFailureTimestampMs ?: now) + (current?.currentCooldownMs ?: 0L)) - now
            logger.w { "Circuit breaker OPEN for $key: rejecting execution ($remaining ms remaining)" }
            throw CircuitBreakerOpenException(key, remaining.coerceAtLeast(0L))
        }

        return try {
            val result = block()
            recordSuccess(key)
            result
        } catch (e: Exception) {
            recordFailure(key)
            throw e
        }
    }

    public fun recordSuccess(key: String) {
        val prev = stats[key]
        if (prev != null) {
            logger.d { "Circuit breaker for $key recovered to CLOSED" }
            stats.remove(key)
        }
    }

    public fun recordFailure(key: String) {
        val current = stats[key] ?: ProviderStats()
        val failures = current.consecutiveFailures + 1
        val now = timeProvider()

        if (failures >= failureThreshold) {
            val multiplier = 1 shl ((failures - failureThreshold).coerceIn(0, 5))
            val cooldownMs = (baseCooldown.inWholeMilliseconds * multiplier).coerceAtMost(maxCooldown.inWholeMilliseconds)
            logger.w { "Circuit breaker tripped OPEN for $key: $failures failures, cooldown ${cooldownMs}ms" }
            stats[key] = ProviderStats(
                consecutiveFailures = failures,
                state = CircuitBreakerState.OPEN,
                lastFailureTimestampMs = now,
                currentCooldownMs = cooldownMs,
            )
        } else {
            stats[key] = current.copy(consecutiveFailures = failures)
        }
    }

    public fun reset(key: String) {
        stats.remove(key)
    }

    public fun resetAll() {
        stats.clear()
    }
}
