package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.AniSkipResult
import com.pilldev.zenith.ui.components.ZenithRollingDigits
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.format.formatPlayerTime
import com.pilldev.zenith.ui.theme.zenithMotion
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_seek_forward_format
import zenith.core.ui.generated.resources.player_seek_rewind_format

public data class SeekSession(
    val accumulatedSeconds: Int,
    val isForward: Boolean,
    val targetPositionMs: Long,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerProgressBar(
    currentPositionMs: Long,
    durationMs: Long,
    seekSession: SeekSession?,
    isDragging: Boolean,
    dragPositionMs: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    skipTimes: ImmutableList<AniSkipResult> = persistentListOf(),
) {
    val effectiveDuration = durationMs.coerceAtLeast(1L).toFloat()
    val rawPosition = when {
        isDragging -> dragPositionMs
        seekSession != null -> seekSession.targetPositionMs.toFloat()
        else -> currentPositionMs.toFloat()
    }
    val sliderValue = rawPosition.coerceIn(0f, effectiveDuration)

    val interactionSource = remember { MutableInteractionSource() }

    var lastSession by remember { mutableStateOf<SeekSession?>(null) }
    if (seekSession != null) {
        lastSession = seekSession
    }

    val isSeeking = seekSession != null
    val currentSession = seekSession ?: lastSession
    val isActive = isDragging || isSeeking

    val motion = MaterialTheme.zenithMotion
    val reduceMotion = com.pilldev.zenith.ui.theme.LocalIsLowPerf.current || motion.isReducedMotion
    val fastSpatialDp = if (reduceMotion) {
        androidx.compose.animation.core
            .snap()
    } else {
        motion.fastSpatial<androidx.compose.ui.unit.Dp>()
    }
    val defaultSpatialDp = if (reduceMotion) {
        androidx.compose.animation.core
            .snap()
    } else {
        motion.defaultSpatial<androidx.compose.ui.unit.Dp>()
    }
    val defaultEffectsFloat = if (reduceMotion) {
        androidx.compose.animation.core
            .snap()
    } else {
        motion.defaultEffects<Float>()
    }
    val defaultSpatialFloat = if (reduceMotion) {
        androidx.compose.animation.core
            .snap()
    } else {
        motion.defaultSpatial<Float>()
    }

    // M3 Expressive Smart Track: 4dp at rest, expands to 10dp when active
    val trackHeight by animateDpAsState(
        targetValue = if (isActive) 10.dp else 4.dp,
        animationSpec = fastSpatialDp,
        label = "trackHeight",
    )

    val targetWidth = when {
        isSeeking -> if ((currentSession?.accumulatedSeconds ?: 0) >= 100) 44.dp else 38.dp
        isDragging -> 14.dp
        else -> 4.dp
    }
    val targetHeight = when {
        isSeeking -> 26.dp
        isDragging -> 24.dp
        else -> 16.dp
    }
    val targetCorner = when {
        isSeeking -> 8.dp
        isDragging -> 6.dp
        else -> 2.dp
    }
    val targetElevation = when {
        isSeeking -> 6.dp
        isDragging -> 4.dp
        else -> 0.dp
    }
    val targetTextAlpha = if (isSeeking) 1f else 0f
    val targetTextScale = if (isSeeking) 1f else 0.5f

    val thumbWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = fastSpatialDp,
        label = "thumbWidth",
    )
    val thumbHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = fastSpatialDp,
        label = "thumbHeight",
    )
    val cornerRadius by animateDpAsState(
        targetValue = targetCorner,
        animationSpec = fastSpatialDp,
        label = "cornerRadius",
    )
    val thumbElevation by animateDpAsState(
        targetValue = targetElevation,
        animationSpec = defaultSpatialDp,
        label = "thumbElevation",
    )
    val textAlpha by animateFloatAsState(
        targetValue = targetTextAlpha,
        animationSpec = defaultEffectsFloat,
        label = "textAlpha",
    )
    val textScale by animateFloatAsState(
        targetValue = targetTextScale,
        animationSpec = defaultSpatialFloat,
        label = "textScale",
    )

    val sliderColors = SliderDefaults.colors(
        activeTrackColor = MaterialTheme.colorScheme.primary,
        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
    )

    val opColor = MaterialTheme.colorScheme.tertiary
    val edColor = MaterialTheme.colorScheme.secondary
    val genericSkipColor = MaterialTheme.colorScheme.tertiaryContainer

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        val sliderState = remember(effectiveDuration) {
            SliderState(value = sliderValue, trackRange = 0f..effectiveDuration)
        }
        sliderState.value = sliderValue
        Slider(
            state = sliderState,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            interactionSource = interactionSource,
            colors = sliderColors,
            thumb = {
                val session = currentSession
                val displayText = if (session != null) {
                    if (session.isForward) {
                        stringResource(Res.string.player_seek_forward_format, session.accumulatedSeconds)
                    } else {
                        stringResource(Res.string.player_seek_rewind_format, session.accumulatedSeconds)
                    }
                } else {
                    ""
                }

                Box(
                    modifier = Modifier
                        .width(thumbWidth)
                        .height(thumbHeight)
                        .shadow(
                            elevation = thumbElevation.coerceAtLeast(0.dp),
                            shape = RoundedCornerShape(cornerRadius),
                            clip = false,
                        ).background(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(cornerRadius),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (displayText.isNotEmpty()) {
                        ZenithRollingDigits(
                            text = displayText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.graphicsLayer {
                                alpha = textAlpha
                                scaleX = textScale
                                scaleY = textScale
                            },
                        )
                    }
                }
            },
            track = { sliderState ->
                SliderDefaults.Track(
                    sliderState = sliderState,
                    colors = sliderColors,
                    modifier = Modifier
                        .height(trackHeight)
                        .drawWithContent {
                            drawContent()
                            if (durationMs > 0L && skipTimes.isNotEmpty()) {
                                val totalDur = durationMs.toFloat()
                                for (skip in skipTimes) {
                                    val startSec = skip.start ?: skip.interval?.startTime ?: 0.0
                                    val endSec = skip.end ?: skip.interval?.endTime ?: 0.0
                                    val startMs = (startSec * 1000.0).toFloat().coerceIn(0f, totalDur)
                                    val endMs = (endSec * 1000.0).toFloat().coerceIn(0f, totalDur)
                                    if (endMs > startMs) {
                                        val startRatio = startMs / totalDur
                                        val endRatio = endMs / totalDur
                                        val startX = size.width * startRatio
                                        val segmentWidth = (size.width * endRatio) - startX
                                        if (segmentWidth > 0f) {
                                            val markerColor = when (skip.skipType) {
                                                "op", "mixed-op" -> opColor
                                                "ed", "mixed-ed" -> edColor
                                                else -> genericSkipColor
                                            }
                                            drawRoundRect(
                                                color = markerColor.copy(alpha = 0.85f),
                                                topLeft = Offset(startX, 0f),
                                                size = Size(segmentWidth, size.height),
                                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                            )
                                        }
                                    }
                                }
                            }
                        },
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .zenithPointerHand(),
        )

        // Floating timestamp preview badge during dragging
        AnimatedVisibility(
            visible = isDragging,
            enter = fadeIn(defaultEffectsFloat) + scaleIn(defaultSpatialFloat),
            exit = fadeOut(defaultEffectsFloat) + scaleOut(defaultSpatialFloat),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-36).dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.95f),
            ) {
                Text(
                    text = formatPlayerTime(sliderValue.toLong()),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}
