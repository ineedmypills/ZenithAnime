package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.model.AspectRatioMode
import com.pilldev.zenith.feature.player.model.SelectionMode
import com.pilldev.zenith.feature.player.player.LocalPlatformPlayerBridge
import com.pilldev.zenith.feature.player.player.PlaybackState
import com.pilldev.zenith.feature.player.player.rememberPlatformPlayerBridge
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.theme.ZenithSurface
import com.pilldev.zenith.ui.theme.zenithMotion
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
public fun PlayerContent(
    component: PlayerComponent,
    animeId: Int,
    animeName: String = "",
    russianName: String? = null,
    episodeNumber: Int = 1,
    kind: String? = null,
    status: String? = null,
    totalEpisodes: Int = 0,
    episodesAired: Int? = null,
    onBack: () -> Unit,
    isTestMode: Boolean = false,
    onOpenStore: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    videoUrl: String? = null,
) {
    val state by component.models.subscribeAsState()
    val player = component.player
    val platformBridge = rememberPlatformPlayerBridge(player)
    val playerHazeState = rememberHazeState()

    val isPlaying by player.isPlaying.collectAsState()
    val isBuffering by player.isBuffering.collectAsState()
    val currentPosition by player.currentPosition.collectAsState()
    val duration by player.duration.collectAsState()
    val playbackSpeed by player.playbackSpeed.collectAsState()
    val playbackState by player.playbackState.collectAsState()
    val videoSize by player.videoSize.collectAsState()
    val ambientColors by player.ambientColors.collectAsState()
    val ambientImage by player.ambientImage.collectAsState()
    val ambientEnabled by component.playerSettingsManager.ambientModeEnabled.collectAsState()
    val ambientIntensity by component.playerSettingsManager.ambientModeIntensity.collectAsState()
    val ambientType by component.playerSettingsManager.ambientModeType.collectAsState()
    val anamorphicCrop by component.playerSettingsManager.anamorphicCrop.collectAsState()
    val anamorphicSafeZone by component.playerSettingsManager.anamorphicSafeZone.collectAsState()
    val anamorphicExponent by component.playerSettingsManager.anamorphicExponent.collectAsState()
    val skipOpeningEnabled by component.playerSettingsManager.skipOpeningEnabled.collectAsState()
    val skipType by component.playerSettingsManager.skipType.collectAsState()
    val skipStep by component.playerSettingsManager.skipStep.collectAsState()
    val seekStep by component.playerSettingsManager.seekStep.collectAsState()
    val horizontalOnly by component.playerSettingsManager.playerHorizontalOnly.collectAsState()
    val autoPipEnabled by component.playerSettingsManager.autoPipEnabled.collectAsState()
    val showSkipSegments by component.playerSettingsManager.showSkipSegmentsOnTimeline.collectAsState()
    val gestureBrightnessEnabled by component.playerSettingsManager.gestureBrightnessEnabled.collectAsState()
    val gestureVolumeEnabled by component.playerSettingsManager.gestureVolumeEnabled.collectAsState()
    val gestureSeekDoubleTapEnabled by component.playerSettingsManager.gestureSeekDoubleTapEnabled.collectAsState()
    val gestureSeekDragEnabled by component.playerSettingsManager.gestureSeekDragEnabled.collectAsState()
    val gestureHoldRequired by component.playerSettingsManager.gestureHoldRequired.collectAsState()

    DisposableEffect(autoPipEnabled, isPlaying, platformBridge) {
        platformBridge.setAutoPipEnabled(autoPipEnabled && isPlaying)
        onDispose { platformBridge.setAutoPipEnabled(false) }
    }

    DisposableEffect(horizontalOnly, platformBridge) {
        platformBridge.setScreenOrientation(horizontalOnly)
        onDispose { platformBridge.setScreenOrientation(false) }
    }

    var showControls by rememberSaveable { mutableStateOf(true) }
    var isLocked by rememberSaveable { mutableStateOf(false) }
    var showLockHint by remember { mutableStateOf(false) }
    var aspectRatioMode by rememberSaveable { mutableStateOf(AspectRatioMode.FIT) }
    var selectionMode by rememberSaveable { mutableStateOf(SelectionMode.NONE) }
    val isTabletopPosture = rememberIsTabletopPosture()
    var seekSession by remember { mutableStateOf<SeekSession?>(null) }
    var wasPlayingBeforeSeek by remember { mutableStateOf(false) }
    var basePositionBeforeSeek by remember { mutableLongStateOf(0L) }
    var hudType by remember { mutableStateOf<GestureHudType?>(null) }
    var hudValue by remember { mutableFloatStateOf(1.0f) }
    var baseSpeedBeforeBoost by remember { mutableFloatStateOf(1.0f) }

    val coroutineScope = rememberCoroutineScope()
    var hudHideJob by remember { mutableStateOf<Job?>(null) }
    var lockHintJob by remember { mutableStateOf<Job?>(null) }
    val focusRequester = remember { FocusRequester() }
    val playFocusRequester = remember { FocusRequester() }
    val isMpvMissing = rememberIsMpvMissing(player)
    val motion = MaterialTheme.zenithMotion

    fun onTriggerSeek(isForward: Boolean) {
        val dur = player.duration.value
        val stepSec = seekStep.coerceAtLeast(5)
        val activeSession = seekSession

        val (anchorMs, currentAccum) = when {
            activeSession == null -> {
                wasPlayingBeforeSeek = isPlaying
                if (isPlaying) player.pause()
                val curPos = player.currentPosition.value
                basePositionBeforeSeek = curPos
                curPos to stepSec
            }
            activeSession.isForward == isForward -> {
                basePositionBeforeSeek to (activeSession.accumulatedSeconds + stepSec)
            }
            else -> {
                val newAnchor = activeSession.targetPositionMs
                basePositionBeforeSeek = newAnchor
                newAnchor to stepSec
            }
        }

        val deltaMs = if (isForward) currentAccum * 1000L else -currentAccum * 1000L
        val maxBound = if (dur > 0L) dur else Long.MAX_VALUE
        val targetMs = (anchorMs + deltaMs).coerceIn(0L, maxBound)
        seekSession = SeekSession(
            accumulatedSeconds = currentAccum,
            isForward = isForward,
            targetPositionMs = targetMs,
        )
        player.seekTo(targetMs)
    }

    fun handleTogglePlay() {
        if (seekSession != null) seekSession = null
        if (isPlaying) player.pause() else player.play()
    }

    LaunchedEffect(seekSession) {
        if (seekSession == null) return@LaunchedEffect
        delay(700)
        val shouldResume = wasPlayingBeforeSeek
        seekSession = null
        if (shouldResume) player.play()
    }

    LaunchedEffect(animeId, episodeNumber, animeName, russianName, videoUrl) {
        component.onIntent(
            PlayerStore.Intent.LoadSources(
                animeId = animeId,
                animeName = animeName,
                russianName = russianName,
                initialEpisode = episodeNumber,
                kind = kind,
                status = status,
                totalEpisodes = totalEpisodes,
                episodesAired = episodesAired,
                isTestMode = isTestMode,
                videoUrl = videoUrl,
            ),
        )
    }

    LaunchedEffect(state.resolvedUrl) {
        val url = state.resolvedUrl
        if (!url.isNullOrBlank()) {
            player.setMediaUrl(url, state.resolvedHeaders, state.startPositionMs)
            player.play()
        }
    }

    LaunchedEffect(state.animeId, state.currentEpisodeNumber, state.malId, duration > 0L) {
        if (state.animeId > 0 && duration > 0L) {
            component.onIntent(PlayerStore.Intent.FetchSkipTimes(durationMs = duration))
        }
    }

    LaunchedEffect(currentPosition, duration, isPlaying, playbackState) {
        val isPausedOrEnded = !isPlaying || playbackState == PlaybackState.ENDED
        component.onIntent(
            PlayerStore.Intent.UpdatePosition(
                position = currentPosition,
                duration = duration,
                isPausedOrEnded = isPausedOrEnded,
            ),
        )
    }

    var hudInteractionTick by remember { mutableLongStateOf(0L) }
    var isHudControlFocused by remember { mutableStateOf(false) }
    var isPointerOverControls by remember { mutableStateOf(false) }
    var isSeekingSlider by remember { mutableStateOf(false) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) {
            showControls = true
        }
    }

    DisposableEffect(platformBridge, isPlaying) {
        platformBridge.setKeepScreenOn(isPlaying)
        onDispose {
            platformBridge.setKeepScreenOn(false)
        }
    }

    LaunchedEffect(platformBridge, showControls, selectionMode, isLocked) {
        val shouldShowBars = (showControls && !isLocked) || selectionMode != SelectionMode.NONE
        platformBridge.setSystemBarsVisible(shouldShowBars)
    }

    DisposableEffect(platformBridge) {
        onDispose {
            platformBridge.setSystemBarsVisible(true)
        }
    }

    LaunchedEffect(
        showControls,
        isPlaying,
        isLocked,
        selectionMode,
        hudInteractionTick,
        isPointerOverControls,
        isSeekingSlider,
    ) {
        if (showControls &&
            isPlaying &&
            !isLocked &&
            selectionMode == SelectionMode.NONE &&
            !isPointerOverControls &&
            !isSeekingSlider
        ) {
            delay(3500)
            showControls = false
        }
    }

    LaunchedEffect(showControls, selectionMode, isLocked, isMpvMissing) {
        if (isMpvMissing) return@LaunchedEffect
        if (!showControls || isLocked) {
            isHudControlFocused = false
        }
        if (selectionMode == SelectionMode.NONE) {
            if (showControls && !isLocked) {
                withFrameNanos { }
                runCatching { playFocusRequester.requestFocus() }.let { }
            } else if (!isLocked || !showLockHint) {
                runCatching { focusRequester.requestFocus() }.let { }
            }
        }
    }

    val currentSec = currentPosition / 1000.0
    val activeSkip = state.skipTimes.firstOrNull { skip ->
        val start = skip.start ?: skip.interval?.startTime ?: 0.0
        val end = skip.end ?: skip.interval?.endTime ?: 0.0
        currentSec in start..end && end > start
    }

    val isMediaLoading = (isBuffering || state.isResolving || state.isLoading) && state.error == null

    val fullscreenController = com.pilldev.zenith.ui.LocalWindowFullscreenController.current
    val onKeyEventAction: (androidx.compose.ui.input.key.KeyEvent) -> Boolean = { event ->
        if (isMpvMissing) {
            if (event.type == KeyEventType.KeyDown && (event.key == Key.Escape || event.key == Key.Back)) {
                onBack()
                true
            } else {
                false
            }
        } else if (isLocked && event.type == KeyEventType.KeyDown) {
            if (event.key == Key.Escape || event.key == Key.Back) {
                onBack()
            } else {
                showLockHint = true
                lockHintJob?.cancel()
                lockHintJob = coroutineScope.launch {
                    delay(2500)
                    showLockHint = false
                }
            }
            true
        } else {
            handlePlayerKeyEvent(
                event = event,
                isPlaying = isPlaying,
                showControls = showControls,
                selectionMode = selectionMode,
                state = state,
                component = component,
                onTogglePlay = { handleTogglePlay() },
                onTriggerSeek = { isForward -> onTriggerSeek(isForward) },
                onShowControlsChange = { showControls = it },
                onSelectionModeChange = { selectionMode = it },
                onBack = onBack,
                hasFocusedControl = isHudControlFocused && showControls && !isLocked,
                onToggleFullscreen = fullscreenController?.toggleFullscreen,
            )
        }
    }

    val skipBottomPadding by animateDpAsState(
        targetValue = if (showControls && !isLocked) 108.dp else 24.dp,
        animationSpec = motion.defaultSpatial(),
        label = "SkipOverlayBottomPadding",
    )

    CompositionLocalProvider(
        LocalPlatformPlayerBridge provides platformBridge,
        LocalPlayerPlayFocusRequester provides playFocusRequester,
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ZenithSurface)
                .focusRequester(focusRequester)
                .focusProperties {
                    canFocus = (!showControls || (isLocked && !showLockHint)) && selectionMode == SelectionMode.NONE
                }.focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        hudInteractionTick++
                    }
                    false
                }.pointerInput(isLocked, selectionMode) {
                    var lastMoveBumpMs = 0L
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                            if (event.type == androidx.compose.ui.input.pointer.PointerEventType.Move &&
                                !isLocked &&
                                selectionMode == SelectionMode.NONE
                            ) {
                                val now = event.changes.firstOrNull()?.uptimeMillis ?: 0L
                                if (!showControls || now - lastMoveBumpMs >= 300L) {
                                    lastMoveBumpMs = now
                                    showControls = true
                                    hudInteractionTick++
                                }
                            }
                        }
                    }
                }.onKeyEvent(onKeyEventAction),
        ) {
            val videoCanvasContent: @Composable BoxScope.() -> Unit = {
                PlayerVideoStage(
                    player = player,
                    state = state,
                    playerHazeState = playerHazeState,
                    platformBridge = platformBridge,
                    aspectRatioMode = aspectRatioMode,
                    isPlaying = isPlaying,
                    playbackState = playbackState,
                    videoSize = videoSize,
                    ambientImage = ambientImage,
                    ambientColors = ambientColors,
                    ambientEnabled = ambientEnabled,
                    ambientIntensity = ambientIntensity,
                    ambientType = ambientType,
                    anamorphicCrop = anamorphicCrop,
                    anamorphicSafeZone = anamorphicSafeZone,
                    anamorphicExponent = anamorphicExponent,
                    isMpvMissing = isMpvMissing,
                    isLocked = isLocked,
                    showControls = showControls,
                    isMediaLoading = isMediaLoading,
                    seekSession = seekSession,
                    hudType = hudType,
                    hudValue = hudValue,
                    activeSkip = activeSkip,
                    skipOpeningEnabled = skipOpeningEnabled,
                    skipBottomPadding = skipBottomPadding,
                    gestureBrightnessEnabled = gestureBrightnessEnabled,
                    gestureVolumeEnabled = gestureVolumeEnabled,
                    gestureSeekDoubleTapEnabled = gestureSeekDoubleTapEnabled,
                    gestureSeekDragEnabled = gestureSeekDragEnabled,
                    gestureHoldRequired = gestureHoldRequired,
                    onUserActivity = {
                        showControls = true
                        hudInteractionTick++
                    },
                    onToggleControls = { showControls = !showControls },
                    onSeekByDelta = { deltaMs ->
                        val dur = player.duration.value
                        val maxBound = if (dur > 0L) dur else Long.MAX_VALUE
                        val target = (player.currentPosition.value + deltaMs).coerceIn(0L, maxBound)
                        player.seekTo(target)
                    },
                    onDoubleTapSeek = { isForward -> onTriggerSeek(isForward) },
                    onTogglePlay = { handleTogglePlay() },
                    onSpeedBoost = { isBoosted ->
                        if (isBoosted) baseSpeedBeforeBoost = playbackSpeed
                        player.setPlaybackSpeed(if (isBoosted) 2.0f else baseSpeedBeforeBoost)
                    },
                    onHudUpdate = { type, value ->
                        hudType = type
                        hudValue = value
                        hudHideJob?.cancel()
                        if (type != null && type != GestureHudType.SPEED_2X) {
                            hudHideJob = coroutineScope.launch {
                                delay(1200)
                                hudType = null
                            }
                        }
                    },
                    onShowLockHint = {
                        showLockHint = true
                        lockHintJob?.cancel()
                        lockHintJob = coroutineScope.launch {
                            delay(2500)
                            showLockHint = false
                        }
                    },
                )
            }

            val controlsOverlayContent: @Composable (Boolean) -> Unit = { inTabletopBottomPane ->
                PlayerControlsOverlay(
                    state = state,
                    isPlaying = isPlaying,
                    currentPosition = currentPosition,
                    duration = duration,
                    playbackSpeed = playbackSpeed,
                    russianName = russianName,
                    animeName = animeName,
                    aspectRatioMode = aspectRatioMode,
                    isLocked = isLocked,
                    showLockHint = showLockHint || inTabletopBottomPane,
                    seekSession = seekSession,
                    onBack = onBack,
                    onTogglePlay = { handleTogglePlay() },
                    onSeekTo = { player.seekTo(it) },
                    onRewind10 = { onTriggerSeek(isForward = false) },
                    onForward10 = { onTriggerSeek(isForward = true) },
                    onPreviousEpisode = {
                        if (state.currentEpisodeNumber > 1) {
                            component.onIntent(PlayerStore.Intent.SelectEpisode(state.currentEpisodeNumber - 1))
                        }
                    },
                    onNextEpisode = {
                        component.onIntent(PlayerStore.Intent.SelectEpisode(state.currentEpisodeNumber + 1))
                    },
                    onToggleAspectRatio = {
                        aspectRatioMode = if (aspectRatioMode == AspectRatioMode.FIT) AspectRatioMode.ZOOM else AspectRatioMode.FIT
                    },
                    onToggleLock = {
                        isLocked = !isLocked
                        showLockHint = false
                        showControls = !isLocked
                    },
                    onSelectMode = { selectionMode = it },
                    onToggleControls = if (inTabletopBottomPane) {
                        {}
                    } else {
                        { showControls = !showControls }
                    },
                    isManualSkipVisible = (skipType != "smart" || !skipOpeningEnabled) && duration > 0L,
                    skipStepSeconds = skipStep.coerceAtLeast(5),
                    onManualSkip = {
                        val step = skipStep.coerceAtLeast(5)
                        val maxBound = if (duration > 0L) duration else Long.MAX_VALUE
                        val target = (player.currentPosition.value + step * 1000L).coerceIn(0L, maxBound)
                        seekSession = SeekSession(step, isForward = true, targetPositionMs = target)
                        player.seekTo(target)
                    },
                    isLoading = isMediaLoading,
                    isPanelOpen = selectionMode != SelectionMode.NONE,
                    isPipSupported = platformBridge.isPipSupported,
                    onEnterPip = { platformBridge.enterPip() },
                    showTimelineSkipSegments = showSkipSegments,
                    onControlsHoverChange = { isPointerOverControls = it },
                    onSeekingChange = { isSeekingSlider = it },
                    modifier = Modifier.onFocusChanged { isHudControlFocused = it.hasFocus },
                )
            }

            if (isTabletopPosture && !platformBridge.isInPipMode) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(ZenithSurface),
                    ) {
                        videoCanvasContent()
                    }
                    if (!isMpvMissing) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
                        ) {
                            controlsOverlayContent(true)
                        }
                    }
                }
            } else {
                videoCanvasContent()

                AnimatedVisibility(
                    visible = (showControls || (isLocked && showLockHint)) && !isMpvMissing && !platformBridge.isInPipMode,
                    enter = fadeIn(motion.fastEffects()),
                    exit = fadeOut(motion.fastEffects()),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    controlsOverlayContent(false)
                }

                AnimatedVisibility(
                    visible = !showControls && seekSession != null && !isLocked && !isMpvMissing,
                    enter = fadeIn(motion.fastEffects()),
                    exit = fadeOut(motion.fastEffects()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                ) {
                    PlayerProgressBar(
                        currentPositionMs = currentPosition,
                        durationMs = duration,
                        seekSession = seekSession,
                        isDragging = false,
                        dragPositionMs = 0f,
                        onValueChange = {},
                        onValueChangeFinished = {},
                        skipTimes = state.skipTimes,
                    )
                }
            }

            if (!isMpvMissing) {
                // Non-modal error card: centered over the video stage without blocking top/bottom HUD or side panels.
                AnimatedVisibility(
                    visible = state.error != null && selectionMode == SelectionMode.NONE && !platformBridge.isInPipMode,
                    enter = fadeIn(motion.fastEffects()),
                    exit = fadeOut(motion.fastEffects()),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    PlayerErrorDialogHost(
                        state = state,
                        component = component,
                        onBack = onBack,
                        onOpenStore = onOpenStore,
                        onSelectMode = { selectionMode = it },
                        onShowControls = { showControls = true },
                    )
                }

                PlayerPanelsOverlay(
                    selectionMode = selectionMode,
                    state = state,
                    component = component,
                    playbackSpeed = playbackSpeed,
                    aspectRatioMode = aspectRatioMode,
                    onAspectRatioChange = { mode -> aspectRatioMode = mode },
                    onSelectionModeChange = { mode -> selectionMode = mode },
                    onSpeedSelected = { speed -> player.setPlaybackSpeed(speed) },
                    hazeState = playerHazeState,
                    onOpenStore = onOpenStore,
                )
            }
        }
    }
}
