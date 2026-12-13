package com.pilldev.zenith.feature.player.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.model.SelectionMode
import com.pilldev.zenith.feature.player.store.PlayerStore

internal fun handlePlayerKeyEvent(
    event: KeyEvent,
    isPlaying: Boolean,
    showControls: Boolean,
    selectionMode: SelectionMode,
    state: PlayerStore.State,
    component: PlayerComponent,
    onTogglePlay: () -> Unit,
    onTriggerSeek: (isForward: Boolean) -> Unit,
    onShowControlsChange: (Boolean) -> Unit,
    onSelectionModeChange: (SelectionMode) -> Unit,
    onBack: () -> Unit,
    hasFocusedControl: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    return handlePlayerKey(
        key = event.key,
        isPlaying = isPlaying,
        showControls = showControls,
        selectionMode = selectionMode,
        state = state,
        component = component,
        onTogglePlay = onTogglePlay,
        onTriggerSeek = onTriggerSeek,
        onShowControlsChange = onShowControlsChange,
        onSelectionModeChange = onSelectionModeChange,
        onBack = onBack,
        hasFocusedControl = hasFocusedControl,
        onToggleFullscreen = onToggleFullscreen,
    )
}

internal fun handlePlayerKey(
    key: Key,
    isPlaying: Boolean,
    showControls: Boolean,
    selectionMode: SelectionMode,
    state: PlayerStore.State,
    component: PlayerComponent,
    onTogglePlay: () -> Unit,
    onTriggerSeek: (isForward: Boolean) -> Unit,
    onShowControlsChange: (Boolean) -> Unit,
    onSelectionModeChange: (SelectionMode) -> Unit,
    onBack: () -> Unit,
    hasFocusedControl: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
): Boolean =
    when (key) {
        Key.Spacebar, Key.K, Key.MediaPlayPause -> {
            onTogglePlay()
            onShowControlsChange(true)
            true
        }
        Key.MediaPlay -> {
            if (!isPlaying) onTogglePlay()
            onShowControlsChange(true)
            true
        }
        Key.MediaPause -> {
            if (isPlaying) onTogglePlay()
            onShowControlsChange(true)
            true
        }
        Key.MediaRewind, Key.J -> {
            onTriggerSeek(false)
            onShowControlsChange(true)
            true
        }
        Key.MediaFastForward, Key.L -> {
            onTriggerSeek(true)
            onShowControlsChange(true)
            true
        }
        Key.DirectionLeft -> {
            if (!showControls && selectionMode == SelectionMode.NONE) {
                onTriggerSeek(false)
                onShowControlsChange(true)
                true
            } else {
                false
            }
        }
        Key.DirectionRight -> {
            if (!showControls && selectionMode == SelectionMode.NONE) {
                onTriggerSeek(true)
                onShowControlsChange(true)
                true
            } else {
                false
            }
        }
        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
            if (!showControls && selectionMode == SelectionMode.NONE) {
                onShowControlsChange(true)
                true
            } else if (showControls && selectionMode == SelectionMode.NONE && !hasFocusedControl) {
                onTogglePlay()
                true
            } else {
                false
            }
        }
        Key.DirectionUp, Key.DirectionDown -> {
            if (!showControls && selectionMode == SelectionMode.NONE) {
                onShowControlsChange(true)
                true
            } else {
                false
            }
        }
        Key.MediaNext -> {
            val hasNext = state.episodes.any { it.number == state.currentEpisodeNumber + 1 } ||
                (state.totalEpisodes > 0 && state.currentEpisodeNumber < state.totalEpisodes)
            if (hasNext) {
                component.onIntent(PlayerStore.Intent.SelectEpisode(state.currentEpisodeNumber + 1))
                true
            } else {
                false
            }
        }
        Key.MediaPrevious -> {
            if (state.currentEpisodeNumber > 1) {
                component.onIntent(PlayerStore.Intent.SelectEpisode(state.currentEpisodeNumber - 1))
                true
            } else {
                false
            }
        }
        Key.F -> {
            if (onToggleFullscreen != null) {
                onToggleFullscreen()
                true
            } else {
                false
            }
        }
        Key.C, Key.Menu -> {
            onShowControlsChange(!showControls)
            true
        }
        Key.A -> {
            onSelectionModeChange(if (selectionMode == SelectionMode.AUDIO) SelectionMode.NONE else SelectionMode.AUDIO)
            true
        }
        Key.V -> {
            onSelectionModeChange(if (selectionMode == SelectionMode.QUALITY) SelectionMode.NONE else SelectionMode.QUALITY)
            true
        }
        Key.S -> {
            onSelectionModeChange(if (selectionMode == SelectionMode.ANIME4K) SelectionMode.NONE else SelectionMode.ANIME4K)
            true
        }
        Key.E -> {
            onSelectionModeChange(if (selectionMode == SelectionMode.EPISODES) SelectionMode.NONE else SelectionMode.EPISODES)
            true
        }
        Key.Escape, Key.Back -> {
            if (selectionMode != SelectionMode.NONE) {
                onSelectionModeChange(SelectionMode.NONE)
            } else if (showControls) {
                onShowControlsChange(false)
            } else {
                onBack()
            }
            true
        }
        else -> false
    }
