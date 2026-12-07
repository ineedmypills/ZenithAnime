package com.pilldev.zenith.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable

/**
 * Snapshot of an in-progress system Predictive Back gesture.
 * [progress] is in `0f..1f`; [swipeEdge] is `0` for left edge and `1` for right edge.
 */
@Immutable
public data class PredictiveBackState(
    val isInProgress: Boolean = false,
    val progress: Float = 0f,
    val swipeEdge: Int = 0,
)

/**
 * Universal platform-aware BackHandler for Zenith.App.
 * On Android, intercepts system back gestures/buttons via NavigationEvent.
 * On Desktop JVM, handles Esc or navigation key events where applicable.
 */
@Composable
public expect fun ZenithBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit,
)

/**
 * Platform-aware Predictive Back handler returning live gesture progress for M3 Expressive motion.
 * On Android, uses `NavigationBackHandler` with `rememberNavigationEventState`.
 * On Desktop JVM, returns an idle [PredictiveBackState].
 */
@Composable
public expect fun rememberZenithPredictiveBackState(
    enabled: Boolean = true,
    onBackCompleted: () -> Unit,
): PredictiveBackState
