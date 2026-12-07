package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.feature.player.model.AspectRatioMode
import com.pilldev.zenith.feature.player.player.PlaybackState
import com.pilldev.zenith.ui.theme.ZenithPlayerTextPrimary
import com.pilldev.zenith.ui.theme.zenithMotion
import kotlin.math.roundToInt

@Composable
internal fun AmbientLightLayer(
    ambientColors: List<Color>,
    isEnabled: Boolean,
    intensity: Float,
    isPlaying: Boolean,
    playbackState: PlaybackState,
    videoSize: Pair<Int, Int> = 0 to 0,
    ambientImage: ImageBitmap? = null,
    ambientType: String = "BLOB",
    aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    anamorphicCrop: Float = 0.04f,
    anamorphicSafeZone: Float = 0.70f,
    anamorphicExponent: Float = 2.0f,
    modifier: Modifier = Modifier,
) {
    if (!isEnabled || intensity <= 0.01f || (ambientImage == null && ambientColors.isEmpty())) {
        return
    }

    val targetAlpha =
        if (isPlaying && playbackState == PlaybackState.READY) {
            intensity.coerceIn(0f, 1f)
        } else {
            0.60f * intensity.coerceIn(0f, 1f)
        }

    val motion = MaterialTheme.zenithMotion
    val reduceMotion = com.pilldev.zenith.ui.theme.LocalIsLowPerf.current || motion.isReducedMotion
    val alphaSpec = if (reduceMotion) {
        androidx.compose.animation.core
            .snap()
    } else {
        motion.slowEffects<Float>()
    }
    val currentAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = alphaSpec,
        label = "ambientAlpha",
    )

    if (currentAlpha <= 0.001f) return

    val fallbackColor = ambientColors.firstOrNull() ?: MaterialTheme.colorScheme.scrim
    val topColor = ambientColors.getOrNull(0) ?: fallbackColor
    val rightColor = ambientColors.getOrNull(1) ?: fallbackColor
    val bottomColor = ambientColors.getOrNull(2) ?: fallbackColor
    val leftColor = ambientColors.getOrNull(3) ?: fallbackColor

    val colorSpec = if (reduceMotion) {
        androidx.compose.animation.core
            .snap()
    } else {
        motion.slowEffects<Color>()
    }
    val animatedTop by animateColorAsState(targetValue = topColor, animationSpec = colorSpec, label = "ambientTop")
    val animatedRight by animateColorAsState(targetValue = rightColor, animationSpec = colorSpec, label = "ambientRight")
    val animatedBottom by animateColorAsState(targetValue = bottomColor, animationSpec = colorSpec, label = "ambientBottom")
    val animatedLeft by animateColorAsState(targetValue = leftColor, animationSpec = colorSpec, label = "ambientLeft")

    val vibrantSaturationFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.40f) })
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val barLayout = computeAmbientBarLayout(
            containerWidth = constraints.maxWidth.toFloat(),
            containerHeight = constraints.maxHeight.toFloat(),
            videoSize = videoSize,
            aspectRatioMode = aspectRatioMode,
        )
        if (barLayout is AmbientBarLayout.None) return@BoxWithConstraints

        val supportsImageMode = ambientType == "ANAMORPHIC" || ambientType == "BLOB" || ambientType == "BLUR"

        if (ambientImage != null && supportsImageMode) {
            val isBlob = ambientType == "BLOB"
            val seamGlowMaxPx = if (ambientType == "ANAMORPHIC") 96f else 80f
            val seamAlpha = currentAlpha * (if (isBlob) 0.90f else 0.95f)

            // Outer offscreen layer performs radial falloff, additive seam glow, and exact BlendMode.Clear
            // cutout AFTER the inner node's .blur(...) completes, preventing any blur bleed onto the video.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = currentAlpha
                        compositingStrategy = CompositingStrategy.Offscreen
                    }.drawWithContent {
                        drawContent()
                        drawAmbientMaskAndCutout(
                            barLayout = barLayout,
                            radialFalloff = isBlob,
                            seamGlowMaxPx = seamGlowMaxPx,
                            seamAlpha = seamAlpha,
                            animatedTop = animatedTop,
                            animatedRight = animatedRight,
                            animatedBottom = animatedBottom,
                            animatedLeft = animatedLeft,
                        )
                    },
            ) {
                when (ambientType) {
                    "ANAMORPHIC" -> {
                        AnamorphicWingsCanvas(
                            ambientImage = ambientImage,
                            barLayout = barLayout,
                            anamorphicCrop = anamorphicCrop,
                            anamorphicSafeZone = anamorphicSafeZone,
                            anamorphicExponent = anamorphicExponent,
                            colorFilter = vibrantSaturationFilter,
                            modifier = Modifier.fillMaxSize().blur(radiusX = 36.dp, radiusY = 10.dp),
                        )
                    }
                    "BLOB" -> {
                        Image(
                            bitmap = ambientImage,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = vibrantSaturationFilter,
                            modifier = Modifier.fillMaxSize().blur(radius = 56.dp),
                        )
                    }
                    else -> {
                        Image(
                            bitmap = ambientImage,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = vibrantSaturationFilter,
                            modifier = Modifier.fillMaxSize().blur(radius = 48.dp),
                        )
                    }
                }
            }
        } else {
            AmbientFallbackGradientCanvas(
                barLayout = barLayout,
                currentAlpha = currentAlpha,
                animatedTop = animatedTop,
                animatedRight = animatedRight,
                animatedBottom = animatedBottom,
                animatedLeft = animatedLeft,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun AnamorphicWingsCanvas(
    ambientImage: ImageBitmap,
    barLayout: AmbientBarLayout,
    anamorphicCrop: Float,
    anamorphicSafeZone: Float,
    anamorphicExponent: Float,
    colorFilter: ColorFilter,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val imgW = ambientImage.width
        val imgH = ambientImage.height
        if (w <= 0f || h <= 0f || imgW <= 1 || imgH <= 1) return@Canvas

        val edgeFrac = (1f - anamorphicSafeZone).coerceIn(0.15f, 0.40f)
        val overlapPx = 80f

        when (barLayout) {
            is AmbientBarLayout.Pillarbox -> {
                val cropY = (imgH * anamorphicCrop).toInt().coerceIn(0, imgH / 4)
                val sliceH = (imgH - cropY * 2).coerceAtLeast(1)
                val dstH = h.roundToInt().coerceAtLeast(1)

                val leftSliceW = (imgW * edgeFrac).toInt().coerceIn(1, imgW)
                val leftStrips = computeAnamorphicStrips(
                    srcOrigin = 0,
                    srcSpan = leftSliceW,
                    srcBound = imgW,
                    dstOrigin = 0,
                    dstSpan = (barLayout.barWidth + overlapPx).roundToInt(),
                    exponent = anamorphicExponent,
                    outerToInner = true,
                )
                for (strip in leftStrips) {
                    drawImage(
                        image = ambientImage,
                        srcOffset = IntOffset(strip.srcStart, cropY),
                        srcSize = IntSize(strip.srcSize, sliceH),
                        dstOffset = IntOffset(strip.dstStart, 0),
                        dstSize = IntSize(strip.dstSize, dstH),
                        colorFilter = colorFilter,
                    )
                }

                val rightSliceX = (imgW * (1f - edgeFrac)).toInt().coerceIn(0, imgW - 1)
                val rightSliceW = (imgW - rightSliceX).coerceAtLeast(1)
                val rightStart = (barLayout.rightBarX - overlapPx).roundToInt()
                val rightStrips = computeAnamorphicStrips(
                    srcOrigin = rightSliceX,
                    srcSpan = rightSliceW,
                    srcBound = imgW,
                    dstOrigin = rightStart,
                    dstSpan = (w.roundToInt() - rightStart).coerceAtLeast(1),
                    exponent = anamorphicExponent,
                    outerToInner = false,
                )
                for (strip in rightStrips) {
                    drawImage(
                        image = ambientImage,
                        srcOffset = IntOffset(strip.srcStart, cropY),
                        srcSize = IntSize(strip.srcSize, sliceH),
                        dstOffset = IntOffset(strip.dstStart, 0),
                        dstSize = IntSize(strip.dstSize, dstH),
                        colorFilter = colorFilter,
                    )
                }
            }

            is AmbientBarLayout.Letterbox -> {
                val cropX = (imgW * anamorphicCrop).toInt().coerceIn(0, imgW / 4)
                val sliceW = (imgW - cropX * 2).coerceAtLeast(1)
                val dstW = w.roundToInt().coerceAtLeast(1)

                val topSliceH = (imgH * edgeFrac).toInt().coerceIn(1, imgH)
                val topStrips = computeAnamorphicStrips(
                    srcOrigin = 0,
                    srcSpan = topSliceH,
                    srcBound = imgH,
                    dstOrigin = 0,
                    dstSpan = (barLayout.barHeight + overlapPx).roundToInt(),
                    exponent = anamorphicExponent,
                    outerToInner = true,
                )
                for (strip in topStrips) {
                    drawImage(
                        image = ambientImage,
                        srcOffset = IntOffset(cropX, strip.srcStart),
                        srcSize = IntSize(sliceW, strip.srcSize),
                        dstOffset = IntOffset(0, strip.dstStart),
                        dstSize = IntSize(dstW, strip.dstSize),
                        colorFilter = colorFilter,
                    )
                }

                val botSliceY = (imgH * (1f - edgeFrac)).toInt().coerceIn(0, imgH - 1)
                val botSliceH = (imgH - botSliceY).coerceAtLeast(1)
                val botStart = (barLayout.bottomBarY - overlapPx).roundToInt()
                val botStrips = computeAnamorphicStrips(
                    srcOrigin = botSliceY,
                    srcSpan = botSliceH,
                    srcBound = imgH,
                    dstOrigin = botStart,
                    dstSpan = (h.roundToInt() - botStart).coerceAtLeast(1),
                    exponent = anamorphicExponent,
                    outerToInner = false,
                )
                for (strip in botStrips) {
                    drawImage(
                        image = ambientImage,
                        srcOffset = IntOffset(cropX, strip.srcStart),
                        srcSize = IntSize(sliceW, strip.srcSize),
                        dstOffset = IntOffset(0, strip.dstStart),
                        dstSize = IntSize(dstW, strip.dstSize),
                        colorFilter = colorFilter,
                    )
                }
            }

            AmbientBarLayout.None -> Unit
        }
    }
}

private fun DrawScope.drawAmbientMaskAndCutout(
    barLayout: AmbientBarLayout,
    radialFalloff: Boolean,
    seamGlowMaxPx: Float,
    seamAlpha: Float,
    animatedTop: Color,
    animatedRight: Color,
    animatedBottom: Color,
    animatedLeft: Color,
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    if (radialFalloff) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    ZenithPlayerTextPrimary,
                    ZenithPlayerTextPrimary.copy(alpha = 0.95f),
                    ZenithPlayerTextPrimary.copy(alpha = 0.65f),
                    ZenithPlayerTextPrimary.copy(alpha = 0.20f),
                ),
                center = Offset(w / 2f, h / 2f),
                radius = maxOf(w, h) * 0.85f,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

    when (barLayout) {
        is AmbientBarLayout.Pillarbox -> {
            val barW = barLayout.barWidth
            val rightEdge = barLayout.rightBarX
            val glowW = minOf(barW, seamGlowMaxPx)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, animatedLeft.copy(alpha = seamAlpha)),
                    startX = barW - glowW,
                    endX = barW,
                ),
                topLeft = Offset(barW - glowW, 0f),
                size = Size(glowW, h),
                blendMode = BlendMode.Plus,
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(animatedRight.copy(alpha = seamAlpha), Color.Transparent),
                    startX = rightEdge,
                    endX = rightEdge + glowW,
                ),
                topLeft = Offset(rightEdge, 0f),
                size = Size(glowW, h),
                blendMode = BlendMode.Plus,
            )
            drawRect(
                color = Color.Transparent,
                topLeft = Offset(barW, 0f),
                size = Size(barLayout.videoWidth, h),
                blendMode = BlendMode.Clear,
            )
        }

        is AmbientBarLayout.Letterbox -> {
            val barH = barLayout.barHeight
            val bottomEdge = barLayout.bottomBarY
            val glowH = minOf(barH, seamGlowMaxPx)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, animatedTop.copy(alpha = seamAlpha)),
                    startY = barH - glowH,
                    endY = barH,
                ),
                topLeft = Offset(0f, barH - glowH),
                size = Size(w, glowH),
                blendMode = BlendMode.Plus,
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(animatedBottom.copy(alpha = seamAlpha), Color.Transparent),
                    startY = bottomEdge,
                    endY = bottomEdge + glowH,
                ),
                topLeft = Offset(0f, bottomEdge),
                size = Size(w, glowH),
                blendMode = BlendMode.Plus,
            )
            drawRect(
                color = Color.Transparent,
                topLeft = Offset(0f, barH),
                size = Size(w, barLayout.videoHeight),
                blendMode = BlendMode.Clear,
            )
        }

        AmbientBarLayout.None -> Unit
    }
}

@Composable
private fun AmbientFallbackGradientCanvas(
    barLayout: AmbientBarLayout,
    currentAlpha: Float,
    animatedTop: Color,
    animatedRight: Color,
    animatedBottom: Color,
    animatedLeft: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (currentAlpha <= 0.001f || w <= 0f || h <= 0f) return@Canvas

        when (barLayout) {
            is AmbientBarLayout.Pillarbox -> {
                val barW = barLayout.barWidth
                val rightEdge = barLayout.rightBarX
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            animatedLeft.copy(alpha = currentAlpha * 0.70f),
                            animatedLeft.copy(alpha = currentAlpha),
                            Color.Transparent,
                        ),
                        startX = 0f,
                        endX = barW,
                    ),
                    topLeft = Offset(0f, 0f),
                    size = Size(barW, h),
                )
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            animatedRight.copy(alpha = currentAlpha),
                            animatedRight.copy(alpha = currentAlpha * 0.70f),
                        ),
                        startX = rightEdge,
                        endX = w,
                    ),
                    topLeft = Offset(rightEdge, 0f),
                    size = Size(w - rightEdge, h),
                )
            }

            is AmbientBarLayout.Letterbox -> {
                val barH = barLayout.barHeight
                val bottomEdge = barLayout.bottomBarY
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            animatedTop.copy(alpha = currentAlpha * 0.70f),
                            animatedTop.copy(alpha = currentAlpha),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = barH,
                    ),
                    topLeft = Offset(0f, 0f),
                    size = Size(w, barH),
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            animatedBottom.copy(alpha = currentAlpha),
                            animatedBottom.copy(alpha = currentAlpha * 0.70f),
                        ),
                        startY = bottomEdge,
                        endY = h,
                    ),
                    topLeft = Offset(0f, bottomEdge),
                    size = Size(w, h - bottomEdge),
                )
            }

            AmbientBarLayout.None -> Unit
        }
    }
}
