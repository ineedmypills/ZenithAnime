package com.pilldev.zenith.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/**
 * Applies [PointerIcon.Hand] when hovering over an interactive element on pointer-capable
 * platforms (Desktop, Android with mouse/trackpad).
 */
public fun Modifier.zenithPointerHand(enabled: Boolean = true): Modifier = if (enabled) pointerHoverIcon(PointerIcon.Hand) else this

@Composable
public fun rememberDebouncedClick(
    debounceTime: Long = 500L,
    onClick: () -> Unit,
): () -> Unit {
    val debounceDuration = remember(debounceTime) { debounceTime.milliseconds }
    var lastClickMark by remember { mutableStateOf<ComparableTimeMark?>(null) }
    return {
        val now = TimeSource.Monotonic.markNow()
        val last = lastClickMark
        if (last == null || (now - last) > debounceDuration) {
            lastClickMark = now
            onClick()
        }
    }
}
