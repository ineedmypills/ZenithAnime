package com.pilldev.zenith.feature.player.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PipAspectRatioTest {
    @Test
    fun computeClampedPipAspect_handlesNormalAndEdgeRatios() {
        assertEquals(16 to 9, computeClampedPipAspect(0, 0))
        assertEquals(16 to 9, computeClampedPipAspect(-100, 1080))

        val (w169, h169) = computeClampedPipAspect(1920, 1080)
        assertTrue(w169.toDouble() / h169.toDouble() in 1.77..1.78)

        val (w43, h43) = computeClampedPipAspect(1440, 1080)
        assertTrue(w43.toDouble() / h43.toDouble() in 1.33..1.34)

        assertEquals(239 to 100, computeClampedPipAspect(3840, 800))
        assertEquals(100 to 239, computeClampedPipAspect(500, 1920))
    }
}
