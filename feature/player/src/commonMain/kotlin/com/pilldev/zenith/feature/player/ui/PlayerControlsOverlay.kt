package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.feature.player.model.AspectRatioMode
import com.pilldev.zenith.feature.player.model.SelectionMode
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.preview.FormFactorPreviews
import com.pilldev.zenith.ui.theme.ZenithTheme
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_controls_unlock_screen

internal class PlayerHudFocusRequesters(
    val playPause: FocusRequester,
    val back: FocusRequester = FocusRequester(),
    val episodes: FocusRequester = FocusRequester(),
    val speed: FocusRequester = FocusRequester(),
    val aspect: FocusRequester = FocusRequester(),
    val lock: FocusRequester = FocusRequester(),
    val audio: FocusRequester = FocusRequester(),
    val settings: FocusRequester = FocusRequester(),
    val prev: FocusRequester = FocusRequester(),
    val rewind: FocusRequester = FocusRequester(),
    val forward: FocusRequester = FocusRequester(),
    val next: FocusRequester = FocusRequester(),
    val seekBar: FocusRequester = FocusRequester(),
    val manualSkip: FocusRequester = FocusRequester(),
    val unlock: FocusRequester = FocusRequester(),
)

internal val LocalPlayerHudFocusRequesters = staticCompositionLocalOf<PlayerHudFocusRequesters?> { null }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerHudTooltip(
    tooltipText: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip {
                Text(text = tooltipText)
            }
        },
        state = rememberTooltipState(),
        modifier = modifier,
        focusable = false,
        content = content,
    )
}

@Composable
public fun PlayerControlsOverlay(
    state: PlayerStore.State,
    isPlaying: Boolean,
    currentPosition: Long,
    duration: Long,
    playbackSpeed: Float,
    russianName: String?,
    animeName: String,
    aspectRatioMode: AspectRatioMode,
    isLocked: Boolean,
    showLockHint: Boolean,
    seekSession: SeekSession?,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onRewind10: () -> Unit,
    onForward10: () -> Unit,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onToggleAspectRatio: () -> Unit,
    onToggleLock: () -> Unit,
    onSelectMode: (SelectionMode) -> Unit,
    modifier: Modifier = Modifier,
    isManualSkipVisible: Boolean = true,
    skipStepSeconds: Int = 85,
    onManualSkip: () -> Unit = {},
    onToggleControls: () -> Unit = {},
    isLoading: Boolean = false,
    isPanelOpen: Boolean = false,
    isPipSupported: Boolean = false,
    onEnterPip: () -> Unit = {},
    showTimelineSkipSegments: Boolean = true,
) {
    val motion = MaterialTheme.zenithMotion
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragPosition by remember { mutableFloatStateOf(0f) }
    val unlockInteractionSource = remember { MutableInteractionSource() }
    val playFocusRequester = LocalPlayerPlayFocusRequester.current
    val hudFocusRequesters = remember(playFocusRequester) {
        PlayerHudFocusRequesters(playPause = playFocusRequester ?: FocusRequester())
    }

    LaunchedEffect(isLocked, showLockHint) {
        if (isLocked && showLockHint) {
            withFrameNanos { }
            runCatching { hudFocusRequesters.unlock.requestFocus() }
        }
    }

    val hasPrevious = state.currentEpisodeNumber > 1
    val hasNext = state.episodes.any { it.number == state.currentEpisodeNumber + 1 } ||
        (state.totalEpisodes > 0 && state.currentEpisodeNumber < state.totalEpisodes)

    CompositionLocalProvider(LocalPlayerHudFocusRequesters provides hudFocusRequesters) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .focusProperties {
                    canFocus = !isPanelOpen
                    if (isPanelOpen) {
                        onEnter = { cancelFocusChange() }
                    }
                }.pointerInput(isLocked) {
                    if (!isLocked) {
                        detectTapGestures(onTap = { onToggleControls() })
                    }
                },
        ) {
            if (!isLocked) {
                // Floating Expressive Top Bar Island
                PlayerControlsTopBar(
                    title = russianName ?: animeName,
                    episodeNumber = state.currentEpisodeNumber,
                    aspectRatioMode = aspectRatioMode,
                    playbackSpeed = playbackSpeed,
                    onBack = onBack,
                    onOpenEpisodes = { onSelectMode(SelectionMode.EPISODES) },
                    onOpenSpeed = { onSelectMode(SelectionMode.SPEED) },
                    onToggleAspectRatio = onToggleAspectRatio,
                    onToggleLock = onToggleLock,
                    onOpenAudio = { onSelectMode(SelectionMode.AUDIO) },
                    onOpenSettings = { onSelectMode(SelectionMode.SETTINGS) },
                    isPipSupported = isPipSupported,
                    onEnterPip = onEnterPip,
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                // Center Hero Controls Cluster (hidden while settings or episode panel is open to avoid background clutter)
                if (!isPanelOpen) {
                    PlayerControlsCenter(
                        isPlaying = isPlaying,
                        hasPrevious = hasPrevious,
                        hasNext = hasNext,
                        onPreviousEpisode = onPreviousEpisode,
                        onNextEpisode = onNextEpisode,
                        onRewind10 = onRewind10,
                        onForward10 = onForward10,
                        onTogglePlay = onTogglePlay,
                        isLoading = isLoading,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                // Floating Expressive Bottom Bar Island with Smart Track
                PlayerControlsBottomBar(
                    currentPosition = currentPosition,
                    duration = duration,
                    seekSession = seekSession,
                    isDraggingSlider = isDraggingSlider,
                    dragPositionMs = dragPosition,
                    playbackSpeed = playbackSpeed,
                    onValueChange = {
                        isDraggingSlider = true
                        dragPosition = it
                    },
                    onValueChangeFinished = {
                        onSeekTo(dragPosition.toLong())
                        isDraggingSlider = false
                    },
                    onSelectMode = onSelectMode,
                    isManualSkipVisible = isManualSkipVisible,
                    skipStepSeconds = skipStepSeconds,
                    onManualSkip = onManualSkip,
                    skipTimes = if (showTimelineSkipSegments) state.skipTimes else kotlinx.collections.immutable.persistentListOf(),
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            } else {
                // Locked floating unlock pill with spring physics
                AnimatedVisibility(
                    visible = showLockHint,
                    enter = fadeIn(motion.fastEffects()) + scaleIn(motion.defaultSpatial()),
                    exit = fadeOut(motion.fastEffects()) + scaleOut(motion.defaultSpatial()),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(24.dp),
                ) {
                    val unlockLabel = stringResource(Res.string.player_controls_unlock_screen)
                    PlayerHudTooltip(tooltipText = unlockLabel) {
                        FilledIconButton(
                            onClick = onToggleLock,
                            interactionSource = unlockInteractionSource,
                            modifier = Modifier
                                .size(56.dp)
                                .zenithPointerHand()
                                .focusRequester(hudFocusRequesters.unlock)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                    down = FocusRequester.Cancel
                                    left = FocusRequester.Cancel
                                    right = FocusRequester.Cancel
                                }.zenithFocusRing(
                                    shape = CircleShape,
                                    interactionSource = unlockInteractionSource,
                                    focusedScale = 1.15f,
                                    focusable = false,
                                ),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = unlockLabel,
                            )
                        }
                    }
                }
            }
        }
    }
}

@FormFactorPreviews
@Composable
private fun PlayerControlsOverlayPreview() {
    ZenithTheme {
        PlayerControlsOverlay(
            state = PlayerStore.State(
                animeId = 1,
                currentEpisodeNumber = 4,
                totalEpisodes = 12,
            ),
            isPlaying = true,
            currentPosition = 325_000L,
            duration = 1_420_000L,
            playbackSpeed = 1.0f,
            russianName = "Провожающая в последний путь Фрирен",
            animeName = "Sousou no Frieren",
            aspectRatioMode = AspectRatioMode.FIT,
            isLocked = false,
            showLockHint = false,
            seekSession = null,
            onBack = {},
            onTogglePlay = {},
            onSeekTo = {},
            onRewind10 = {},
            onForward10 = {},
            onPreviousEpisode = {},
            onNextEpisode = {},
            onToggleAspectRatio = {},
            onToggleLock = {},
            onSelectMode = {},
        )
    }
}
