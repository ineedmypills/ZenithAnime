package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.feature.player.player.PlatformPlayerBridge
import com.pilldev.zenith.ui.LocalPlatformInfoProvider
import com.pilldev.zenith.ui.LocalWindowFullscreenController
import com.pilldev.zenith.ui.haptic.HapticType
import com.pilldev.zenith.ui.haptic.LocalHapticManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

public enum class DragMode {
    NONE,
    BRIGHTNESS,
    VOLUME,
    SEEK,
}

@Composable
public fun PlayerGestureLayer(
    isLocked: Boolean,
    platformBridge: PlatformPlayerBridge,
    onToggleControls: () -> Unit,
    onDoubleTapSeek: (isForward: Boolean) -> Unit,
    onTogglePlay: () -> Unit,
    onSpeedBoost: (isBoosted: Boolean) -> Unit,
    onHudUpdate: (GestureHudType?, Float) -> Unit,
    onShowLockHint: () -> Unit,
    modifier: Modifier = Modifier,
    isSeekActive: Boolean = false,
    gestureBrightnessEnabled: Boolean = true,
    gestureVolumeEnabled: Boolean = true,
    gestureSeekDoubleTapEnabled: Boolean = true,
    gestureSeekDragEnabled: Boolean = true,
    gestureHoldRequired: Boolean = false,
    onSeekByDelta: (deltaMs: Long) -> Unit = {},
) {
    var dragMode by remember { mutableStateOf(DragMode.NONE) }
    var initialBrightness by remember { mutableFloatStateOf(0.5f) }
    var initialVolume by remember { mutableFloatStateOf(1.0f) }
    var currentBrightness by remember { mutableFloatStateOf(0.5f) }
    var currentVolume by remember { mutableFloatStateOf(1.0f) }
    var accumulatedSeekDeltaMs by remember { mutableStateOf(0L) }
    var dragAnchorOffset by remember { mutableStateOf(Offset.Zero) }
    var isHoldingSpeed by remember { mutableStateOf(false) }
    var wasLongPress by remember { mutableStateOf(false) }
    var isHoldArmed by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val hapticManager = LocalHapticManager.current
    val isDesktop = LocalPlatformInfoProvider.current.platform == AppPlatform.Desktop
    val fullscreenController = LocalWindowFullscreenController.current
    var wheelHudJob by remember { mutableStateOf<Job?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isLocked, gestureVolumeEnabled) {
                if (isLocked || !gestureVolumeEnabled) return@pointerInput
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
                                val step = if (deltaY < 0f) 0.05f else -0.05f
                                val updated = (platformBridge.getVolume() + step).coerceIn(0f, 1f)
                                platformBridge.setVolume(updated)
                                onHudUpdate(GestureHudType.VOLUME, updated)
                                wheelHudJob?.cancel()
                                wheelHudJob = coroutineScope.launch {
                                    delay(1200)
                                    onHudUpdate(null, 0f)
                                }
                            }
                        }
                    }
                }
            }.pointerInput(isLocked, isSeekActive, gestureSeekDoubleTapEnabled, gestureHoldRequired, isDesktop) {
                detectTapGestures(
                    onPress = {
                        if (isLocked) {
                            onShowLockHint()
                            return@detectTapGestures
                        }
                        var isReleased = false
                        isHoldArmed = false
                        val longPressJob = coroutineScope.launch {
                            delay(viewConfiguration.longPressTimeoutMillis)
                            if (!isReleased) {
                                wasLongPress = true
                                isHoldArmed = true
                                if (gestureHoldRequired) {
                                    hapticManager.performHapticFeedback(HapticType.CLICK)
                                } else {
                                    isHoldingSpeed = true
                                    onSpeedBoost(true)
                                    onHudUpdate(GestureHudType.SPEED_2X, 1.0f)
                                }
                            }
                        }
                        tryAwaitRelease()
                        isReleased = true
                        isHoldArmed = false
                        longPressJob.cancel()
                        if (isHoldingSpeed) {
                            isHoldingSpeed = false
                            onSpeedBoost(false)
                            onHudUpdate(null, 0f)
                        }
                    },
                    onTap = { offset ->
                        if (wasLongPress) {
                            wasLongPress = false
                            return@detectTapGestures
                        }
                        if (isLocked) {
                            onShowLockHint()
                        } else if (isSeekActive && gestureSeekDoubleTapEnabled) {
                            val width = size.width
                            if (offset.x < width / 3f) {
                                onDoubleTapSeek(false)
                            } else if (offset.x > width * 2f / 3f) {
                                onDoubleTapSeek(true)
                            } else {
                                onToggleControls()
                            }
                        } else if (isDesktop) {
                            onTogglePlay()
                        } else {
                            onToggleControls()
                        }
                    },
                    onDoubleTap = { offset ->
                        if (isLocked) {
                            onShowLockHint()
                            return@detectTapGestures
                        }
                        if (isDesktop && fullscreenController != null) {
                            fullscreenController.toggleFullscreen()
                            return@detectTapGestures
                        }
                        val width = size.width
                        if (gestureSeekDoubleTapEnabled && offset.x < width / 3f) {
                            onDoubleTapSeek(false)
                        } else if (gestureSeekDoubleTapEnabled && offset.x > width * 2f / 3f) {
                            onDoubleTapSeek(true)
                        } else {
                            onTogglePlay()
                        }
                    },
                )
            }.pointerInput(
                isLocked,
                gestureBrightnessEnabled,
                gestureVolumeEnabled,
                gestureSeekDragEnabled,
                gestureHoldRequired,
            ) {
                if (isLocked) return@pointerInput

                detectDragGestures(
                    onDragStart = { offset: Offset ->
                        if (isHoldingSpeed) {
                            isHoldingSpeed = false
                            onSpeedBoost(false)
                            onHudUpdate(null, 0f)
                        }
                        dragAnchorOffset = offset
                        accumulatedSeekDeltaMs = 0L
                        dragMode = DragMode.NONE
                    },
                    onDragEnd = {
                        if (dragMode == DragMode.SEEK && accumulatedSeekDeltaMs != 0L) {
                            onSeekByDelta(accumulatedSeekDeltaMs)
                        }
                        if (isHoldingSpeed) {
                            isHoldingSpeed = false
                            onSpeedBoost(false)
                        }
                        dragMode = DragMode.NONE
                        accumulatedSeekDeltaMs = 0L
                        onHudUpdate(null, 0f)
                    },
                    onDragCancel = {
                        if (isHoldingSpeed) {
                            isHoldingSpeed = false
                            onSpeedBoost(false)
                        }
                        dragMode = DragMode.NONE
                        accumulatedSeekDeltaMs = 0L
                        onHudUpdate(null, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        if (gestureHoldRequired && !isHoldArmed) return@detectDragGestures
                        change.consume()

                        if (dragMode == DragMode.NONE) {
                            val width = size.width.toFloat().coerceAtLeast(1f)
                            val isHorizontal = abs(dragAmount.x) > abs(dragAmount.y)
                            dragMode = when {
                                isHorizontal && gestureSeekDragEnabled -> DragMode.SEEK
                                !isHorizontal && dragAnchorOffset.x < width * 0.4f && gestureBrightnessEnabled -> {
                                    initialBrightness = platformBridge.getBrightness()
                                    currentBrightness = initialBrightness
                                    DragMode.BRIGHTNESS
                                }
                                !isHorizontal && dragAnchorOffset.x > width * 0.6f && gestureVolumeEnabled -> {
                                    initialVolume = platformBridge.getVolume()
                                    currentVolume = initialVolume
                                    DragMode.VOLUME
                                }
                                else -> DragMode.NONE
                            }
                        }

                        val height = size.height.toFloat().coerceAtLeast(1f)
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val deltaPercent = -dragAmount.y / (height * 0.75f)

                        when (dragMode) {
                            DragMode.BRIGHTNESS -> {
                                currentBrightness = (currentBrightness + deltaPercent).coerceIn(0.01f, 1.0f)
                                platformBridge.setBrightness(currentBrightness)
                                onHudUpdate(GestureHudType.BRIGHTNESS, currentBrightness)
                            }
                            DragMode.VOLUME -> {
                                currentVolume = (currentVolume + deltaPercent).coerceIn(0.0f, 1.0f)
                                platformBridge.setVolume(currentVolume)
                                onHudUpdate(GestureHudType.VOLUME, currentVolume)
                            }
                            DragMode.SEEK -> {
                                val deltaMs = ((dragAmount.x / width) * 60_000f).toLong()
                                accumulatedSeekDeltaMs += deltaMs
                            }
                            DragMode.NONE -> {}
                        }
                    },
                )
            },
    )
}
