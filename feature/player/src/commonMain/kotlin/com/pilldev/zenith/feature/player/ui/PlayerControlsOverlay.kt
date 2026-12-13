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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.feature.player.model.AspectRatioMode
import com.pilldev.zenith.feature.player.model.SelectionMode
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.LocalPlatformInfoProvider
import com.pilldev.zenith.ui.LocalWindowFullscreenController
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
    val tooltipState = rememberTooltipState()
    val coroutineScope = rememberCoroutineScope()
    var hoverJob by remember { mutableStateOf<Job?>(null) }

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Text(
                    text = tooltipText,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        },
        state = tooltipState,
        modifier = modifier.pointerInput(tooltipState) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    when (event.type) {
                        PointerEventType.Enter -> {
                            hoverJob?.cancel()
                            hoverJob = coroutineScope.launch {
                                delay(550)
                                tooltipState.show()
                            }
                        }
                        PointerEventType.Exit, PointerEventType.Press -> {
                            hoverJob?.cancel()
                            hoverJob = null
                            if (tooltipState.isVisible) {
                                tooltipState.dismiss()
                            }
                        }
                    }
                }
            }
        },
        focusable = false,
        enableUserInput = false,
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
    onControlsHoverChange: (Boolean) -> Unit = {},
    onSeekingChange: (Boolean) -> Unit = {},
) {
    val motion = MaterialTheme.zenithMotion
    val isDesktop = LocalPlatformInfoProvider.current.platform == AppPlatform.Desktop
    val fullscreenController = LocalWindowFullscreenController.current
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragPosition by remember { mutableFloatStateOf(0f) }
    var isHoveringTop by remember { mutableStateOf(false) }
    var isHoveringBottom by remember { mutableStateOf(false) }
    val unlockInteractionSource = remember { MutableInteractionSource() }
    val playFocusRequester = LocalPlayerPlayFocusRequester.current
    val hudFocusRequesters = remember(playFocusRequester) {
        PlayerHudFocusRequesters(playPause = playFocusRequester ?: FocusRequester())
    }

    LaunchedEffect(isHoveringTop, isHoveringBottom) {
        onControlsHoverChange(isHoveringTop || isHoveringBottom)
    }

    LaunchedEffect(isDraggingSlider) {
        onSeekingChange(isDraggingSlider)
    }

    LaunchedEffect(isLocked, showLockHint) {
        if (isLocked && showLockHint) {
            withFrameNanos { }
            runCatching { hudFocusRequesters.unlock.requestFocus() }.let { }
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
                }.pointerInput(isLocked, isDesktop, fullscreenController) {
                    if (!isLocked) {
                        detectTapGestures(
                            onTap = {
                                if (isDesktop) {
                                    onTogglePlay()
                                } else {
                                    onToggleControls()
                                }
                            },
                            onDoubleTap = if (isDesktop && fullscreenController != null) {
                                { fullscreenController.toggleFullscreen() }
                            } else {
                                null
                            },
                        )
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
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    when (event.type) {
                                        PointerEventType.Enter -> isHoveringTop = true
                                        PointerEventType.Exit -> isHoveringTop = false
                                    }
                                }
                            }
                        },
                )

                // Center Hero Controls Cluster: touch/mobile uses center cluster; Desktop moves transport to bottom bar
                if (!isPanelOpen) {
                    if (!isDesktop) {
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
                    } else if (isLoading) {
                        PlayerLoadingIndicator(
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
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
                    isPlaying = isPlaying,
                    onTogglePlay = if (isDesktop) onTogglePlay else null,
                    onRewind10 = if (isDesktop) onRewind10 else null,
                    onForward10 = if (isDesktop) onForward10 else null,
                    onPreviousEpisode = if (isDesktop) onPreviousEpisode else null,
                    onNextEpisode = if (isDesktop) onNextEpisode else null,
                    hasPreviousEpisode = hasPrevious,
                    hasNextEpisode = hasNext,
                    skipTimes = if (showTimelineSkipSegments) state.skipTimes else kotlinx.collections.immutable.persistentListOf(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    when (event.type) {
                                        PointerEventType.Enter -> isHoveringBottom = true
                                        PointerEventType.Exit -> isHoveringBottom = false
                                    }
                                }
                            }
                        },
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
