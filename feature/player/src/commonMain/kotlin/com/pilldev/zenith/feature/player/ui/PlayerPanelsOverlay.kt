package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.model.AspectRatioMode
import com.pilldev.zenith.feature.player.model.SelectionMode
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.theme.zenithMotion
import dev.chrisbanes.haze.HazeState

@Composable
public fun PlayerPanelsOverlay(
    selectionMode: SelectionMode,
    state: PlayerStore.State,
    component: PlayerComponent,
    playbackSpeed: Float,
    aspectRatioMode: AspectRatioMode,
    onAspectRatioChange: (AspectRatioMode) -> Unit,
    onSelectionModeChange: (SelectionMode) -> Unit,
    onSpeedSelected: (Float) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    onOpenStore: (() -> Unit)? = null,
) {
    val onDismiss = { onSelectionModeChange(SelectionMode.NONE) }
    val isVisible = selectionMode != SelectionMode.NONE
    val motion = MaterialTheme.zenithMotion
    val panelFocusRequester = remember { FocusRequester() }

    LaunchedEffect(selectionMode) {
        if (selectionMode != SelectionMode.NONE) {
            withFrameNanos { }
            runCatching { panelFocusRequester.requestFocus() }.let { }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isPortrait = maxWidth < maxHeight && maxWidth < 600.dp
        val panelAlignment = if (isPortrait) Alignment.BottomCenter else Alignment.CenterEnd

        // Scrim overlay - fades smoothly with Effects spring
        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(animationSpec = motion.fastEffects()),
            exit = fadeOut(animationSpec = motion.fastEffects()),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.60f))
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onDismiss() })
                    },
            )
        }

        // Adaptive Expressive Sheet: Bottom Sheet in portrait, Side Sheet in landscape/desktop
        AnimatedVisibility(
            visible = isVisible,
            enter = if (isPortrait) {
                slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = motion.defaultSpatial<IntOffset>(),
                ) + fadeIn(animationSpec = motion.fastEffects())
            } else {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = motion.defaultSpatial<IntOffset>(),
                ) + fadeIn(animationSpec = motion.fastEffects())
            },
            exit = if (isPortrait) {
                slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = motion.defaultSpatial<IntOffset>(),
                ) + fadeOut(animationSpec = motion.fastEffects())
            } else {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = motion.defaultSpatial<IntOffset>(),
                ) + fadeOut(animationSpec = motion.fastEffects())
            },
            modifier = Modifier
                .align(panelAlignment)
                .focusRequester(panelFocusRequester)
                .focusGroup()
                .focusProperties {
                    onExit = { cancelFocusChange() }
                }.onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown &&
                        (keyEvent.key == Key.Escape || keyEvent.key == Key.Back)
                    ) {
                        onDismiss()
                        true
                    } else {
                        false
                    }
                },
        ) {
            when (selectionMode) {
                SelectionMode.NONE -> {}
                SelectionMode.EPISODES -> {
                    PlayerEpisodeSheet(
                        currentEpisode = state.currentEpisodeNumber,
                        episodes = state.episodes,
                        totalEpisodes = state.totalEpisodes,
                        watchedPositions = state.watchedPositions,
                        episodeDurations = state.episodeDurations,
                        onEpisodeSelected = { ep ->
                            component.onIntent(PlayerStore.Intent.SelectEpisode(ep))
                            onDismiss()
                        },
                        onDismissRequest = onDismiss,
                        hazeState = hazeState,
                        isPortrait = isPortrait,
                    )
                }
                SelectionMode.AUDIO -> {
                    PlayerSettingsSheet(
                        component = component,
                        state = state,
                        initialTab = PlayerSettingsTab.AUDIO,
                        hazeState = hazeState,
                        onDismissRequest = onDismiss,
                        isPortrait = isPortrait,
                    )
                }
                SelectionMode.QUALITY -> {
                    PlayerSettingsSheet(
                        component = component,
                        state = state,
                        initialTab = PlayerSettingsTab.VIDEO,
                        hazeState = hazeState,
                        onDismissRequest = onDismiss,
                        onOpenStore = onOpenStore,
                        isPortrait = isPortrait,
                    )
                }
                SelectionMode.SUBTITLES -> {
                    PlayerSettingsSheet(
                        component = component,
                        state = state,
                        initialTab = PlayerSettingsTab.SUBTITLES,
                        hazeState = hazeState,
                        onDismissRequest = onDismiss,
                        onOpenStore = onOpenStore,
                        isPortrait = isPortrait,
                    )
                }
                SelectionMode.ANIME4K -> {
                    PlayerSettingsSheet(
                        component = component,
                        state = state,
                        initialTab = PlayerSettingsTab.SHADERS,
                        hazeState = hazeState,
                        onDismissRequest = onDismiss,
                        onOpenStore = onOpenStore,
                        isPortrait = isPortrait,
                    )
                }
                SelectionMode.SPEED -> {
                    PlayerSpeedSheet(
                        playbackSpeed = playbackSpeed,
                        onSpeedChange = { newSpeed ->
                            component.player.setPlaybackSpeed(newSpeed)
                            component.playerSettingsManager.setPlaybackSpeed(newSpeed)
                            onSpeedSelected(newSpeed)
                        },
                        onDismissRequest = onDismiss,
                        hazeState = hazeState,
                        isPortrait = isPortrait,
                    )
                }
                SelectionMode.TORRENTS -> {
                    PlayerSettingsSheet(
                        component = component,
                        state = state,
                        initialTab = PlayerSettingsTab.TORRENTS,
                        hazeState = hazeState,
                        onDismissRequest = onDismiss,
                        onOpenStore = onOpenStore,
                        isPortrait = isPortrait,
                    )
                }
                SelectionMode.SETTINGS,
                SelectionMode.COLOR,
                SelectionMode.PLAYER_SETTINGS,
                -> {
                    PlayerSettingsSheet(
                        component = component,
                        state = state,
                        initialTab = PlayerSettingsTab.VIDEO,
                        hazeState = hazeState,
                        onDismissRequest = onDismiss,
                        onOpenStore = onOpenStore,
                        isPortrait = isPortrait,
                    )
                }
            }
        }
    }
}
