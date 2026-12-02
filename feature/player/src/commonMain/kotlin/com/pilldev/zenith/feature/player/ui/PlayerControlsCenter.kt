package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_controls_next_episode
import zenith.core.ui.generated.resources.player_controls_pause
import zenith.core.ui.generated.resources.player_controls_play
import zenith.core.ui.generated.resources.player_controls_prev_episode
import zenith.core.ui.generated.resources.player_controls_seek_back_10
import zenith.core.ui.generated.resources.player_controls_seek_fwd_10

@Composable
public fun PlayerControlsCenter(
    isPlaying: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onRewind10: () -> Unit,
    onForward10: () -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
) {
    val motion = MaterialTheme.zenithMotion
    val morphSpring = motion.fastSpatial<Dp>()
    val hudRequesters = LocalPlayerHudFocusRequesters.current
    val playFocusRequester = hudRequesters?.playPause ?: LocalPlayerPlayFocusRequester.current

    // Play/Pause Master Button Interaction & Shape Morphing
    val playInteractionSource = remember { MutableInteractionSource() }
    val isPlayPressed by playInteractionSource.collectIsPressedAsState()
    val playCornerRadius by animateDpAsState(
        targetValue = if (isPlayPressed) 20.dp else 38.dp,
        animationSpec = morphSpring,
        label = "playCornerRadius",
    )
    val playShape = RoundedCornerShape(playCornerRadius)

    // Rewind -10s Interaction & Shape Morphing
    val rewindInteractionSource = remember { MutableInteractionSource() }
    val isRewindPressed by rewindInteractionSource.collectIsPressedAsState()
    val rewindCornerRadius by animateDpAsState(
        targetValue = if (isRewindPressed) 12.dp else 26.dp,
        animationSpec = morphSpring,
        label = "rewindCornerRadius",
    )
    val rewindShape = RoundedCornerShape(rewindCornerRadius)

    // Forward +10s Interaction & Shape Morphing
    val forwardInteractionSource = remember { MutableInteractionSource() }
    val isForwardPressed by forwardInteractionSource.collectIsPressedAsState()
    val forwardCornerRadius by animateDpAsState(
        targetValue = if (isForwardPressed) 12.dp else 26.dp,
        animationSpec = morphSpring,
        label = "forwardCornerRadius",
    )
    val forwardShape = RoundedCornerShape(forwardCornerRadius)

    // Previous Episode Interaction & Shape Morphing
    val prevInteractionSource = remember { MutableInteractionSource() }
    val isPrevPressed by prevInteractionSource.collectIsPressedAsState()
    val prevCornerRadius by animateDpAsState(
        targetValue = if (isPrevPressed) 10.dp else 24.dp,
        animationSpec = morphSpring,
        label = "prevCornerRadius",
    )
    val prevShape = RoundedCornerShape(prevCornerRadius)

    // Next Episode Interaction & Shape Morphing
    val nextInteractionSource = remember { MutableInteractionSource() }
    val isNextPressed by nextInteractionSource.collectIsPressedAsState()
    val nextCornerRadius by animateDpAsState(
        targetValue = if (isNextPressed) 10.dp else 24.dp,
        animationSpec = morphSpring,
        label = "nextCornerRadius",
    )
    val nextShape = RoundedCornerShape(nextCornerRadius)

    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
    val disabledOutlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.08f)

    val prevDesc = stringResource(Res.string.player_controls_prev_episode)
    val rewindDesc = stringResource(Res.string.player_controls_seek_back_10)
    val playDesc = stringResource(if (isPlaying) Res.string.player_controls_pause else Res.string.player_controls_play)
    val forwardDesc = stringResource(Res.string.player_controls_seek_fwd_10)
    val nextDesc = stringResource(Res.string.player_controls_next_episode)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Previous Episode Button
        PlayerHudTooltip(tooltipText = prevDesc) {
            IconButton(
                onClick = onPreviousEpisode,
                enabled = hasPrevious,
                interactionSource = prevInteractionSource,
                shape = prevShape,
                modifier = Modifier
                    .size(48.dp)
                    .zenithPointerHand(enabled = hasPrevious)
                    .let { base ->
                        if (hasPrevious && hudRequesters != null) {
                            base
                                .focusRequester(hudRequesters.prev)
                                .focusProperties {
                                    left = FocusRequester.Cancel
                                    right = hudRequesters.rewind
                                    up = hudRequesters.back
                                    down = hudRequesters.seekBar
                                }
                        } else {
                            base
                        }
                    }.zenithFocusRing(
                        shape = prevShape,
                        interactionSource = prevInteractionSource,
                        enabled = hasPrevious,
                        focusedScale = 1.15f,
                        focusable = false,
                    ).clip(prevShape)
                    .border(
                        width = 1.dp,
                        color = if (hasPrevious) outlineColor else disabledOutlineColor,
                        shape = prevShape,
                    ),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.20f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                ),
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = prevDesc,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        // Rewind -10s Button
        PlayerHudTooltip(tooltipText = rewindDesc) {
            IconButton(
                onClick = onRewind10,
                interactionSource = rewindInteractionSource,
                shape = rewindShape,
                modifier = Modifier
                    .size(52.dp)
                    .zenithPointerHand()
                    .let { base ->
                        if (hudRequesters != null) {
                            base
                                .focusRequester(hudRequesters.rewind)
                                .focusProperties {
                                    left = if (hasPrevious) hudRequesters.prev else FocusRequester.Cancel
                                    right = hudRequesters.playPause
                                    up = hudRequesters.back
                                    down = hudRequesters.seekBar
                                }
                        } else {
                            base
                        }
                    }.zenithFocusRing(
                        shape = rewindShape,
                        interactionSource = rewindInteractionSource,
                        focusedScale = 1.15f,
                        focusable = false,
                    ).clip(rewindShape)
                    .border(
                        width = 1.dp,
                        color = outlineColor,
                        shape = rewindShape,
                    ),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Icon(
                    imageVector = Icons.Default.FastRewind,
                    contentDescription = rewindDesc,
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        // Central Play / Pause Master Hero Button (76dp) — remains mounted while loading so D-Pad focus never drops
        Box(
            modifier = Modifier.size(76.dp),
            contentAlignment = Alignment.Center,
        ) {
            PlayerHudTooltip(tooltipText = playDesc) {
                FilledIconButton(
                    onClick = onTogglePlay,
                    interactionSource = playInteractionSource,
                    modifier = Modifier
                        .size(76.dp)
                        .zenithPointerHand()
                        .let { base -> if (playFocusRequester != null) base.focusRequester(playFocusRequester) else base }
                        .let { base ->
                            if (hudRequesters != null) {
                                base.focusProperties {
                                    left = hudRequesters.rewind
                                    right = hudRequesters.forward
                                    up = hudRequesters.back
                                    down = hudRequesters.seekBar
                                }
                            } else {
                                base
                            }
                        }.zenithFocusRing(
                            shape = playShape,
                            interactionSource = playInteractionSource,
                            focusedScale = 1.15f,
                            focusable = false,
                        ).clip(playShape),
                    shape = playShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    AnimatedContent(
                        targetState = isLoading to isPlaying,
                        transitionSpec = {
                            (scaleIn(motion.fastSpatial()) + fadeIn(motion.fastEffects()))
                                .togetherWith(scaleOut(motion.fastSpatial()) + fadeOut(motion.fastEffects()))
                                .using(SizeTransform(clip = false))
                        },
                        label = "PlayPauseLoadingTransition",
                    ) { (loading, playing) ->
                        if (loading) {
                            PlayerLoadingIndicator(size = 36.dp)
                        } else {
                            Icon(
                                imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = stringResource(
                                    if (playing) Res.string.player_controls_pause else Res.string.player_controls_play,
                                ),
                                modifier = Modifier.size(42.dp),
                            )
                        }
                    }
                }
            }
        }

        // Forward +10s Button
        PlayerHudTooltip(tooltipText = forwardDesc) {
            IconButton(
                onClick = onForward10,
                interactionSource = forwardInteractionSource,
                shape = forwardShape,
                modifier = Modifier
                    .size(52.dp)
                    .zenithPointerHand()
                    .let { base ->
                        if (hudRequesters != null) {
                            base
                                .focusRequester(hudRequesters.forward)
                                .focusProperties {
                                    left = hudRequesters.playPause
                                    right = if (hasNext) hudRequesters.next else FocusRequester.Cancel
                                    up = hudRequesters.speed
                                    down = hudRequesters.seekBar
                                }
                        } else {
                            base
                        }
                    }.zenithFocusRing(
                        shape = forwardShape,
                        interactionSource = forwardInteractionSource,
                        focusedScale = 1.15f,
                        focusable = false,
                    ).clip(forwardShape)
                    .border(
                        width = 1.dp,
                        color = outlineColor,
                        shape = forwardShape,
                    ),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Icon(
                    imageVector = Icons.Default.FastForward,
                    contentDescription = forwardDesc,
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        // Next Episode Button
        PlayerHudTooltip(tooltipText = nextDesc) {
            IconButton(
                onClick = onNextEpisode,
                enabled = hasNext,
                interactionSource = nextInteractionSource,
                shape = nextShape,
                modifier = Modifier
                    .size(48.dp)
                    .zenithPointerHand(enabled = hasNext)
                    .let { base ->
                        if (hasNext && hudRequesters != null) {
                            base
                                .focusRequester(hudRequesters.next)
                                .focusProperties {
                                    left = hudRequesters.forward
                                    right = FocusRequester.Cancel
                                    up = hudRequesters.settings
                                    down = hudRequesters.seekBar
                                }
                        } else {
                            base
                        }
                    }.zenithFocusRing(
                        shape = nextShape,
                        interactionSource = nextInteractionSource,
                        enabled = hasNext,
                        focusedScale = 1.15f,
                        focusable = false,
                    ).clip(nextShape)
                    .border(
                        width = 1.dp,
                        color = if (hasNext) outlineColor else disabledOutlineColor,
                        shape = nextShape,
                    ),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.20f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                ),
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = nextDesc,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}
