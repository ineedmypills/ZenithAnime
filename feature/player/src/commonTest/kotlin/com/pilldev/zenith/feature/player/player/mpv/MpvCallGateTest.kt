package com.pilldev.zenith.feature.player.player.mpv

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MpvCallGateTest {
    @Test
    fun withCall_executesBlockWhenOpen_andRejectsAfterBeginClosing() {
        val gate = MpvCallGate()

        val first = gate.withCall(onClosed = { "closed" }) { "ok" }
        assertEquals("ok", first)
        assertFalse(gate.isClosing)
        assertEquals(0, gate.activeCallCount)

        assertTrue(gate.beginClosing())
        assertFalse(gate.beginClosing())
        assertTrue(gate.isClosing)

        val second = gate.withCall(onClosed = { "closed" }) { "should-not-run" }
        assertEquals("closed", second)

        gate.reopen()
        assertFalse(gate.isClosing)
        val third = gate.withCall(onClosed = { "closed" }) { "reopened" }
        assertEquals("reopened", third)
    }

    @Test
    fun closeWhenIdle_waitsForInFlightCallToExitBeforeDestroy() {
        val gate = MpvCallGate()
        assertTrue(gate.tryEnter())
        assertEquals(1, gate.activeCallCount)

        var steps = 0
        var destroyed = false
        gate.closeWhenIdle(
            onWaitStep = {
                steps++
                if (steps == 2) {
                    gate.exit()
                }
            },
            destroy = { destroyed = true },
        )

        assertEquals(2, steps)
        assertTrue(destroyed)
        assertEquals(0, gate.activeCallCount)
        assertTrue(gate.isClosing)
    }
}
