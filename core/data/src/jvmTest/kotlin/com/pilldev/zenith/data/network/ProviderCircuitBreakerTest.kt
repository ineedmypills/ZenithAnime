package com.pilldev.zenith.data.network

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class ProviderCircuitBreakerTest {
    private var currentTimeMs = 1_000_000L

    private val circuitBreaker = ProviderCircuitBreaker(
        failureThreshold = 3,
        baseCooldown = 30.seconds,
        maxCooldown = 300.seconds,
        timeProvider = { currentTimeMs },
    )

    @Test
    fun initialStateIsClosedAndCanExecute() {
        val state = circuitBreaker.getState("provider_a")
        assertEquals(CircuitBreakerState.CLOSED, state)
        assertTrue(circuitBreaker.canExecute("provider_a"))
    }

    @Test
    fun failuresBelowThresholdKeepCircuitClosed() {
        circuitBreaker.recordFailure("provider_a")
        circuitBreaker.recordFailure("provider_a")

        assertEquals(CircuitBreakerState.CLOSED, circuitBreaker.getState("provider_a"))
        assertTrue(circuitBreaker.canExecute("provider_a"))
    }

    @Test
    fun reachingFailureThresholdTripsCircuitToOpen() {
        circuitBreaker.recordFailure("provider_a")
        circuitBreaker.recordFailure("provider_a")
        circuitBreaker.recordFailure("provider_a")

        assertEquals(CircuitBreakerState.OPEN, circuitBreaker.getState("provider_a"))
        assertFalse(circuitBreaker.canExecute("provider_a"))
    }

    @Test
    fun openCircuitThrowsCircuitBreakerOpenExceptionOnExecute() =
        runTest {
            repeat(3) { circuitBreaker.recordFailure("provider_a") }
            currentTimeMs += 5_000L

            val ex = assertFailsWith<CircuitBreakerOpenException> {
                circuitBreaker.execute("provider_a") {
                    "result"
                }
            }

            assertEquals("provider_a", ex.providerKey)
            assertEquals(25_000L, ex.remainingCooldownMs)
        }

    @Test
    fun circuitTransitionsToHalfOpenAfterCooldownExpires() {
        repeat(3) { circuitBreaker.recordFailure("provider_a") }
        assertEquals(CircuitBreakerState.OPEN, circuitBreaker.getState("provider_a"))

        // Advance time by 30 seconds (baseCooldown)
        currentTimeMs += 30_000L

        assertEquals(CircuitBreakerState.HALF_OPEN, circuitBreaker.getState("provider_a"))
        assertTrue(circuitBreaker.canExecute("provider_a"))
    }

    @Test
    fun successfulExecutionRecoversCircuitToClosed() =
        runTest {
            repeat(3) { circuitBreaker.recordFailure("provider_a") }
            currentTimeMs += 30_000L

            val result = circuitBreaker.execute("provider_a") {
                "recovered-data"
            }

            assertEquals("recovered-data", result)
            assertEquals(CircuitBreakerState.CLOSED, circuitBreaker.getState("provider_a"))
            assertTrue(circuitBreaker.canExecute("provider_a"))
        }

    @Test
    fun executePropagatesExceptionsAndRecordsFailure() =
        runTest {
            assertFailsWith<IllegalStateException> {
                circuitBreaker.execute("provider_a") {
                    throw IllegalStateException("Connection timeout")
                }
            }

            // 1 failure recorded, still closed
            assertEquals(CircuitBreakerState.CLOSED, circuitBreaker.getState("provider_a"))

            // 2 more failures via execute
            repeat(2) {
                assertFailsWith<IllegalStateException> {
                    circuitBreaker.execute("provider_a") {
                        throw IllegalStateException("Connection timeout")
                    }
                }
            }

            // Now tripped
            assertEquals(CircuitBreakerState.OPEN, circuitBreaker.getState("provider_a"))
        }

    @Test
    fun exponentialCooldownIncreasesOnSubsequentTripsUpToMaxCooldown() {
        // First trip at 3 failures: multiplier = 1 (30s)
        repeat(3) { circuitBreaker.recordFailure("provider_b") }
        currentTimeMs += 100L

        // 4th failure: multiplier = 2 (60s)
        circuitBreaker.recordFailure("provider_b")
        // Remaining cooldown should be around 60_000 ms
        currentTimeMs += 35_000L
        assertEquals(CircuitBreakerState.OPEN, circuitBreaker.getState("provider_b"))

        currentTimeMs += 30_000L // total +65s from 4th failure
        assertEquals(CircuitBreakerState.HALF_OPEN, circuitBreaker.getState("provider_b"))
    }

    @Test
    fun resetClearsStateForSpecificKey() {
        repeat(3) { circuitBreaker.recordFailure("provider_a") }
        repeat(3) { circuitBreaker.recordFailure("provider_c") }

        circuitBreaker.reset("provider_a")

        assertEquals(CircuitBreakerState.CLOSED, circuitBreaker.getState("provider_a"))
        assertEquals(CircuitBreakerState.OPEN, circuitBreaker.getState("provider_c"))
    }

    @Test
    fun resetAllClearsAllStats() {
        repeat(3) { circuitBreaker.recordFailure("provider_a") }
        repeat(3) { circuitBreaker.recordFailure("provider_c") }

        circuitBreaker.resetAll()

        assertEquals(CircuitBreakerState.CLOSED, circuitBreaker.getState("provider_a"))
        assertEquals(CircuitBreakerState.CLOSED, circuitBreaker.getState("provider_c"))
    }
}
