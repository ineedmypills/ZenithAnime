package com.pilldev.zenith.ui.components

import androidx.compose.runtime.Composable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

@Composable
public actual fun ZenithBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    val navigationState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = navigationState,
        isBackEnabled = enabled,
        onBackCompleted = onBack,
    )
}

@Composable
public actual fun rememberZenithPredictiveBackState(
    enabled: Boolean,
    onBackCompleted: () -> Unit,
): PredictiveBackState {
    val navigationState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = navigationState,
        isBackEnabled = enabled,
        onBackCompleted = onBackCompleted,
    )
    val transitionState = navigationState.transitionState
    return if (transitionState is NavigationEventTransitionState.InProgress) {
        val latest = transitionState.latestEvent
        PredictiveBackState(
            isInProgress = true,
            progress = latest.progress.coerceIn(0f, 1f),
            swipeEdge = latest.swipeEdge,
        )
    } else {
        PredictiveBackState()
    }
}
