package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.AniSkipResult
import com.pilldev.zenith.feature.player.model.SelectionMode
import com.pilldev.zenith.ui.LocalWindowFullscreenController
import com.pilldev.zenith.ui.components.ZenithRollingDigits
import com.pilldev.zenith.ui.components.ZenithRollingTimeText
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.CornerLarge
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.zenithMotion
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.desktop_action_fullscreen_toggle
import zenith.core.ui.generated.resources.player_controls_next_episode
import zenith.core.ui.generated.resources.player_controls_pause
import zenith.core.ui.generated.resources.player_controls_play
import zenith.core.ui.generated.resources.player_controls_prev_episode
import zenith.core.ui.generated.resources.player_controls_seek_back_10
import zenith.core.ui.generated.resources.player_controls_seek_fwd_10
import zenith.core.ui.generated.resources.player_skip_opening
import zenith.core.ui.generated.resources.player_skip_seconds_format

@Composable
public fun PlayerControlsBottomBar(
    currentPosition: Long,
    duration: Long,
    seekSession: SeekSession?,
    isDraggingSlider: Boolean,
    dragPositionMs: Float,
    playbackSpeed: Float = 1.0f,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    onSelectMode: (SelectionMode) -> Unit = {},
    isManualSkipVisible: Boolean = true,
    skipStepSeconds: Int = 85,
    onManualSkip: () -> Unit = {},
    isPlaying: Boolean = false,
    onTogglePlay: (() -> Unit)? = null,
    onRewind10: (() -> Unit)? = null,
    onForward10: (() -> Unit)? = null,
    onPreviousEpisode: (() -> Unit)? = null,
    onNextEpisode: (() -> Unit)? = null,
    hasPreviousEpisode: Boolean = false,
    hasNextEpisode: Boolean = false,
    modifier: Modifier = Modifier,
    skipTimes: ImmutableList<AniSkipResult> = persistentListOf(),
) {
    val motion = MaterialTheme.zenithMotion
    val skipButtonInteractionSource = remember { MutableInteractionSource() }
    val hudRequesters = LocalPlayerHudFocusRequesters.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.50f),
                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.88f),
                    ),
                ),
            ).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Interactive Smart Track with Skip Markers & Dynamic Expansion
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .let { base ->
                        if (hudRequesters != null) {
                            base
                                .focusRequester(hudRequesters.seekBar)
                                .onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown) {
                                        when (event.key) {
                                            Key.DirectionUp -> {
                                                runCatching { hudRequesters.playPause.requestFocus() }.let { }
                                                true
                                            }
                                            Key.DirectionDown -> {
                                                if (isManualSkipVisible) {
                                                    runCatching { hudRequesters.manualSkip.requestFocus() }.let { }
                                                }
                                                true
                                            }
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                }
                        } else {
                            base
                        }
                    },
            ) {
                PlayerProgressBar(
                    currentPositionMs = currentPosition,
                    durationMs = duration,
                    seekSession = seekSession,
                    isDragging = isDraggingSlider,
                    dragPositionMs = dragPositionMs,
                    onValueChange = onValueChange,
                    onValueChangeFinished = onValueChangeFinished,
                    skipTimes = skipTimes,
                )
            }

            // Timecode, Centered Transport Cluster (Desktop), & Secondary Controls
            val displayCur = if (isDraggingSlider) dragPositionMs.toLong() else currentPosition
            val hasTransportControls = onTogglePlay != null
            val playInteractionSource = remember { MutableInteractionSource() }

            Box(
                modifier = Modifier.fillMaxWidth(),
            ) {
                ZenithRollingTimeText(
                    currentPositionMs = displayCur,
                    durationMs = duration,
                    style = LocalEmphasizedTypography.current.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.CenterStart),
                )

                if (hasTransportControls) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (onPreviousEpisode != null) {
                            BottomBarTransportIconButton(
                                icon = Icons.Default.SkipPrevious,
                                contentDescription = stringResource(Res.string.player_controls_prev_episode),
                                enabled = hasPreviousEpisode,
                                onClick = onPreviousEpisode,
                            )
                        }

                        if (onRewind10 != null) {
                            BottomBarTransportIconButton(
                                icon = Icons.Default.FastRewind,
                                contentDescription = stringResource(Res.string.player_controls_seek_back_10),
                                onClick = onRewind10,
                            )
                        }

                        val playDesc = stringResource(
                            if (isPlaying) Res.string.player_controls_pause else Res.string.player_controls_play,
                        )
                        PlayerHudTooltip(tooltipText = playDesc) {
                            FilledIconButton(
                                onClick = onTogglePlay,
                                interactionSource = playInteractionSource,
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier
                                    .size(44.dp)
                                    .zenithPointerHand()
                                    .let { base ->
                                        if (hudRequesters != null) {
                                            base.focusRequester(hudRequesters.playPause)
                                        } else {
                                            base
                                        }
                                    }.zenithFocusRing(
                                        shape = CircleShape,
                                        interactionSource = playInteractionSource,
                                        focusedScale = 1.12f,
                                        focusable = false,
                                    ),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = playDesc,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }

                        if (onForward10 != null) {
                            BottomBarTransportIconButton(
                                icon = Icons.Default.FastForward,
                                contentDescription = stringResource(Res.string.player_controls_seek_fwd_10),
                                onClick = onForward10,
                            )
                        }

                        if (onNextEpisode != null) {
                            BottomBarTransportIconButton(
                                icon = Icons.Default.SkipNext,
                                contentDescription = stringResource(Res.string.player_controls_next_episode),
                                enabled = hasNextEpisode,
                                onClick = onNextEpisode,
                            )
                        }
                    }
                }

                val fullscreenController = LocalWindowFullscreenController.current
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnimatedVisibility(
                        visible = isManualSkipVisible,
                        enter = fadeIn(motion.fastEffects()) + expandHorizontally(motion.defaultSpatial()),
                        exit = fadeOut(motion.fastEffects()) + shrinkHorizontally(motion.defaultSpatial()),
                    ) {
                        FilledTonalButton(
                            onClick = onManualSkip,
                            interactionSource = skipButtonInteractionSource,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .zenithPointerHand()
                                .let { base ->
                                    if (hudRequesters != null) {
                                        base
                                            .focusRequester(hudRequesters.manualSkip)
                                            .focusProperties {
                                                up = hudRequesters.seekBar
                                                down = FocusRequester.Cancel
                                                left = FocusRequester.Cancel
                                                right = FocusRequester.Cancel
                                            }
                                    } else {
                                        base
                                    }
                                }.zenithFocusRing(
                                    shape = CornerLarge,
                                    interactionSource = skipButtonInteractionSource,
                                    focusedScale = 1.05f,
                                    focusable = false,
                                ),
                            shape = CornerLarge,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.80f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.FastForward,
                                contentDescription = stringResource(Res.string.player_skip_opening),
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            ZenithRollingDigits(
                                text = stringResource(Res.string.player_skip_seconds_format, skipStepSeconds),
                                style = LocalEmphasizedTypography.current.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    if (fullscreenController != null) {
                        BottomBarTransportIconButton(
                            icon = if (fullscreenController.isFullscreen) {
                                Icons.Rounded.FullscreenExit
                            } else {
                                Icons.Rounded.Fullscreen
                            },
                            contentDescription = stringResource(Res.string.desktop_action_fullscreen_toggle),
                            iconSize = 24.dp,
                            onClick = fullscreenController.toggleFullscreen,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomBarTransportIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    iconSize: Dp = 20.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val interactionSource = remember { MutableInteractionSource() }
    PlayerHudTooltip(tooltipText = contentDescription) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interactionSource,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .zenithPointerHand(enabled = enabled)
                .zenithFocusRing(
                    shape = CircleShape,
                    enabled = enabled,
                    interactionSource = interactionSource,
                    focusedScale = 1.15f,
                    focusable = false,
                ),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(iconSize),
                tint = if (enabled) tint else tint.copy(alpha = 0.38f),
            )
        }
    }
}
