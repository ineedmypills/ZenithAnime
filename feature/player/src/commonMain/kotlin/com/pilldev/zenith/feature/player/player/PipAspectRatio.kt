package com.pilldev.zenith.feature.player.player

import kotlin.math.roundToInt

/**
 * Computes a PiP aspect ratio pair `(numerator, denominator)` clamped to Android's supported
 * `[100/239 .. 239/100]` bounds, falling back to `16:9` when dimensions are unavailable.
 */
public fun computeClampedPipAspect(
    width: Int,
    height: Int,
): Pair<Int, Int> {
    if (width <= 0 || height <= 0) return 16 to 9
    val ratio = width.toDouble() / height.toDouble()
    val minRatio = 100.0 / 239.0
    val maxRatio = 239.0 / 100.0
    return when {
        ratio < minRatio -> 100 to 239
        ratio > maxRatio -> 239 to 100
        else -> {
            val scaledWidth = (ratio * 1000.0).roundToInt().coerceAtLeast(1)
            scaledWidth to 1000
        }
    }
}
