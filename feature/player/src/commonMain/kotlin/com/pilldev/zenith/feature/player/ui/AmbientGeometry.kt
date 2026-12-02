package com.pilldev.zenith.feature.player.ui

import com.pilldev.zenith.feature.player.model.AspectRatioMode
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

internal sealed interface AmbientBarLayout {
    data object None : AmbientBarLayout

    data class Pillarbox(
        val barWidth: Float,
        val videoWidth: Float,
        val rightBarX: Float,
    ) : AmbientBarLayout

    data class Letterbox(
        val barHeight: Float,
        val videoHeight: Float,
        val bottomBarY: Float,
    ) : AmbientBarLayout
}

internal data class AnamorphicStrip(
    val srcStart: Int,
    val srcSize: Int,
    val dstStart: Int,
    val dstSize: Int,
)

private const val DEFAULT_VIDEO_ASPECT: Float = 16f / 9f
private const val ASPECT_EPSILON: Float = 0.005f
internal const val DEFAULT_ANAMORPHIC_STRIPS: Int = 16

internal fun resolveVideoAspect(videoSize: Pair<Int, Int>): Float {
    val (w, h) = videoSize
    return if (w > 0 && h > 0) {
        (w.toFloat() / h.toFloat()).coerceIn(0.25f, 4.0f)
    } else {
        DEFAULT_VIDEO_ASPECT
    }
}

internal fun computeAmbientBarLayout(
    containerWidth: Float,
    containerHeight: Float,
    videoSize: Pair<Int, Int>,
    aspectRatioMode: AspectRatioMode,
): AmbientBarLayout {
    if (aspectRatioMode != AspectRatioMode.FIT || containerWidth <= 1f || containerHeight <= 1f) {
        return AmbientBarLayout.None
    }
    val videoAspect = resolveVideoAspect(videoSize)
    val containerAspect = containerWidth / containerHeight
    if (abs(containerAspect - videoAspect) < ASPECT_EPSILON) {
        return AmbientBarLayout.None
    }
    return if (containerAspect > videoAspect) {
        val videoW = containerHeight * videoAspect
        val barW = (containerWidth - videoW) / 2f
        if (barW < 1f) {
            AmbientBarLayout.None
        } else {
            AmbientBarLayout.Pillarbox(
                barWidth = barW,
                videoWidth = videoW,
                rightBarX = containerWidth - barW,
            )
        }
    } else {
        val videoH = containerWidth / videoAspect
        val barH = (containerHeight - videoH) / 2f
        if (barH < 1f) {
            AmbientBarLayout.None
        } else {
            AmbientBarLayout.Letterbox(
                barHeight = barH,
                videoHeight = videoH,
                bottomBarY = containerHeight - barH,
            )
        }
    }
}

/**
 * Computes progressive non-linear panoramic stretch strips controlled by [exponent].
 *
 * When [outerToInner] is `true` (left/top wing, `t = 0` at outer bezel -> `t = 1` at inner seam),
 * source coordinate progresses as `t^exp` so outer bezel pixels stretch wider as [exponent] increases.
 * When [outerToInner] is `false` (right/bottom wing, `t = 0` at inner seam -> `t = 1` at outer bezel),
 * source coordinate progresses symmetrically as `1 - (1 - t)^exp`.
 */
internal fun computeAnamorphicStrips(
    srcOrigin: Int,
    srcSpan: Int,
    srcBound: Int,
    dstOrigin: Int,
    dstSpan: Int,
    exponent: Float,
    outerToInner: Boolean,
    stripCount: Int = DEFAULT_ANAMORPHIC_STRIPS,
): List<AnamorphicStrip> {
    if (srcSpan <= 0 || srcBound <= 0 || dstSpan <= 0 || stripCount <= 0) return emptyList()
    val exp = exponent.coerceIn(1.0f, 4.0f)
    val safeCount = stripCount.coerceIn(1, dstSpan)
    val maxSrcStart = (srcBound - 1).coerceAtLeast(0)

    return buildList(safeCount) {
        for (i in 0 until safeCount) {
            val t0 = i.toFloat() / safeCount
            val t1 = (i + 1).toFloat() / safeCount
            val d0 = dstOrigin + (dstSpan * t0).roundToInt()
            val d1 = dstOrigin + (dstSpan * t1).roundToInt()
            val stripDstSize = d1 - d0
            if (stripDstSize <= 0) continue

            val f0 = if (outerToInner) t0.pow(exp) else 1f - (1f - t0).pow(exp)
            val f1 = if (outerToInner) t1.pow(exp) else 1f - (1f - t1).pow(exp)
            val rawS0 = (srcOrigin + srcSpan * f0).roundToInt().coerceIn(0, maxSrcStart)
            val rawS1 = (srcOrigin + srcSpan * f1).roundToInt().coerceIn(rawS0 + 1, srcBound)
            val stripSrcSize = (rawS1 - rawS0).coerceAtLeast(1).coerceAtMost(srcBound - rawS0)
            add(
                AnamorphicStrip(
                    srcStart = rawS0,
                    srcSize = stripSrcSize,
                    dstStart = d0,
                    dstSize = stripDstSize,
                ),
            )
        }
    }
}
