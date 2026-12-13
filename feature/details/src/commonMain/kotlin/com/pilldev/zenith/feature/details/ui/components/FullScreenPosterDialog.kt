package com.pilldev.zenith.feature.details.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.ui.components.ZenithAnimePoster
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.rememberZenithPredictiveBackState
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.close_content_description
import kotlin.math.roundToInt

/** Full-screen poster viewer with shared-bounds container transform, zoom, and pan. */
@Composable
public fun FullScreenPosterDialog(
    visible: Boolean,
    anime: Anime,
    posterUrl: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sourceBounds: Rect? = null,
) {
    val predictiveBack = rememberZenithPredictiveBackState(enabled = visible, onBackCompleted = onDismiss)

    val focusRequester = remember { FocusRequester() }
    val motion = MaterialTheme.zenithMotion
    val reduceMotion = LocalIsLowPerf.current || motion.isReducedMotion
    val density = LocalDensity.current

    val openProgress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = motion.defaultSpatial(),
        label = "PosterSharedTransformProgress",
    )
    val scrimAlpha by animateFloatAsState(
        targetValue = if (visible) 0.90f else 0f,
        animationSpec = motion.fastEffects(),
        label = "PosterScrimAlpha",
    )

    var targetScale by remember(visible) { mutableFloatStateOf(1f) }
    var panOffset by remember(visible) { mutableStateOf(Offset.Zero) }
    val animatedZoom by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = motion.fastSpatial(),
        label = "PosterZoomScale",
    )

    LaunchedEffect(visible) {
        if (visible) {
            targetScale = 1f
            panOffset = Offset.Zero
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
                // Ignore if focus target is not yet attached
            }
        } else {
            targetScale = 1f
            panOffset = Offset.Zero
        }
    }

    if (!visible && openProgress <= 0.005f) return

    val closeInteraction = remember { MutableInteractionSource() }

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .zIndex(100f)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                        onDismiss()
                        true
                    } else {
                        false
                    }
                }.background(Color.Black.copy(alpha = scrimAlpha.coerceIn(0f, 1f)))
                .pointerInput(visible) {
                    if (visible) {
                        detectTapGestures(onTap = { onDismiss() })
                    }
                }.pointerInput(visible) {
                    if (!visible) return@pointerInput
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Scroll) {
                                val deltaY = event.changes
                                    .firstOrNull()
                                    ?.scrollDelta
                                    ?.y ?: 0f
                                if (deltaY != 0f) {
                                    event.changes.forEach { it.consume() }
                                    val nextScale = (targetScale * if (deltaY < 0f) 1.18f else 0.85f).coerceIn(1f, 4f)
                                    targetScale = nextScale
                                    if (nextScale <= 1.01f) {
                                        panOffset = Offset.Zero
                                    }
                                }
                            }
                        }
                    }
                },
    ) {
        val viewportWidthPx = constraints.maxWidth.toFloat()
        val viewportHeightPx = constraints.maxHeight.toFloat()

        // Compute centered 2:3 target rect inside viewport
        val maxTargetHeight = viewportHeightPx * 0.86f
        val maxTargetWidth = viewportWidthPx * 0.90f
        val targetWidthPx = minOf(maxTargetWidth, maxTargetHeight * (2f / 3f))
        val targetHeightPx = targetWidthPx * 1.5f
        val targetLeftPx = (viewportWidthPx - targetWidthPx) / 2f
        val targetTopPx = (viewportHeightPx - targetHeightPx) / 2f

        val startBounds =
            sourceBounds ?: Rect(
                left = targetLeftPx + targetWidthPx * 0.08f,
                top = targetTopPx + targetHeightPx * 0.08f,
                right = targetLeftPx + targetWidthPx * 0.92f,
                bottom = targetTopPx + targetHeightPx * 0.92f,
            )

        val p = openProgress.coerceIn(0f, 1.15f)
        val currentLeftPx = lerp(startBounds.left, targetLeftPx, p)
        val currentTopPx = lerp(startBounds.top, targetTopPx, p)
        val currentWidthPx = lerp(startBounds.width, targetWidthPx, p).coerceAtLeast(1f)
        val currentHeightPx = lerp(startBounds.height, targetHeightPx, p).coerceAtLeast(1f)
        val currentCornerDp = lerp(24f, 20f, p.coerceIn(0f, 1f)).dp

        val currentWidthDp = with(density) { currentWidthPx.toDp() }
        val currentHeightDp = with(density) { currentHeightPx.toDp() }
        val posterShape = RoundedCornerShape(currentCornerDp)

        Box(
            modifier =
                Modifier
                    .offset {
                        IntOffset(
                            x = (currentLeftPx + panOffset.x).roundToInt(),
                            y = (currentTopPx + panOffset.y).roundToInt(),
                        )
                    }.size(width = currentWidthDp, height = currentHeightDp)
                    .graphicsLayer {
                        val backScale =
                            if (predictiveBack.isInProgress && !reduceMotion) {
                                1f - (0.12f * predictiveBack.progress)
                            } else {
                                1f
                            }
                        val effectiveScale = animatedZoom * backScale
                        scaleX = effectiveScale
                        scaleY = effectiveScale
                        if (predictiveBack.isInProgress && !reduceMotion) {
                            alpha = 1f - (0.25f * predictiveBack.progress)
                        }
                    }.pointerInput(visible) {
                        if (!visible) return@pointerInput
                        detectTapGestures(
                            onTap = {
                                if (targetScale <= 1.05f) {
                                    onDismiss()
                                }
                            },
                            onDoubleTap = {
                                if (targetScale > 1.2f) {
                                    targetScale = 1f
                                    panOffset = Offset.Zero
                                } else {
                                    targetScale = 2.5f
                                }
                            },
                        )
                    }.pointerInput(visible) {
                        if (!visible) return@pointerInput
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (targetScale * zoom).coerceIn(1f, 4f)
                            targetScale = nextScale
                            if (nextScale > 1.02f) {
                                val maxX = (size.width * (nextScale - 1f)) / 2f
                                val maxY = (size.height * (nextScale - 1f)) / 2f
                                panOffset =
                                    Offset(
                                        x = (panOffset.x + pan.x).coerceIn(-maxX, maxX),
                                        y = (panOffset.y + pan.y).coerceIn(-maxY, maxY),
                                    )
                            } else {
                                panOffset = Offset.Zero
                            }
                        }
                    },
        ) {
            ZenithAnimePoster(
                anime = anime,
                posterUrl = posterUrl,
                contentScale = ContentScale.Crop,
                shape = posterShape,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .clip(posterShape),
            )
        }

        if (scrimAlpha > 0.05f) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 16.dp, end = 20.dp)
                        .graphicsLayer { alpha = (scrimAlpha / 0.90f).coerceIn(0f, 1f) },
            ) {
                val closeLabel = stringResource(Res.string.close_content_description)
                ZenithTooltip(text = closeLabel) {
                    IconButton(
                        onClick = onDismiss,
                        interactionSource = closeInteraction,
                        colors =
                            IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        modifier =
                            Modifier
                                .zenithPointerHand()
                                .zenithFocusRing(
                                    shape = CircleShape,
                                    interactionSource = closeInteraction,
                                    focusable = false,
                                ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = closeLabel,
                        )
                    }
                }
            }
        }
    }
}
