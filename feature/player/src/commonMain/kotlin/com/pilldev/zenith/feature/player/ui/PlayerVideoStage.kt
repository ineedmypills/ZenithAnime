package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.AniSkipResult
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.model.AspectRatioMode
import com.pilldev.zenith.feature.player.model.SelectionMode
import com.pilldev.zenith.feature.player.player.PlatformPlayerBridge
import com.pilldev.zenith.feature.player.player.PlaybackState
import com.pilldev.zenith.feature.player.player.ZenithPlayer
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.theme.zenithMotion
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
internal fun BoxScope.PlayerVideoStage(
    player: ZenithPlayer,
    state: PlayerStore.State,
    playerHazeState: HazeState,
    platformBridge: PlatformPlayerBridge,
    aspectRatioMode: AspectRatioMode,
    isPlaying: Boolean,
    playbackState: PlaybackState,
    videoSize: Pair<Int, Int>,
    ambientImage: ImageBitmap?,
    ambientColors: List<Color>,
    ambientEnabled: Boolean,
    ambientIntensity: Float,
    ambientType: String,
    anamorphicCrop: Float,
    anamorphicSafeZone: Float,
    anamorphicExponent: Float,
    isMpvMissing: Boolean,
    isLocked: Boolean,
    showControls: Boolean,
    isMediaLoading: Boolean,
    seekSession: SeekSession?,
    hudType: GestureHudType?,
    hudValue: Float,
    activeSkip: AniSkipResult?,
    skipOpeningEnabled: Boolean,
    skipBottomPadding: Dp,
    gestureBrightnessEnabled: Boolean,
    gestureVolumeEnabled: Boolean,
    gestureSeekDoubleTapEnabled: Boolean,
    gestureSeekDragEnabled: Boolean,
    gestureHoldRequired: Boolean,
    onUserActivity: () -> Unit,
    onToggleControls: () -> Unit,
    onSeekByDelta: (Long) -> Unit,
    onDoubleTapSeek: (Boolean) -> Unit,
    onTogglePlay: () -> Unit,
    onSpeedBoost: (Boolean) -> Unit,
    onHudUpdate: (GestureHudType?, Float) -> Unit,
    onShowLockHint: () -> Unit,
) {
    val motion = MaterialTheme.zenithMotion

    Box(modifier = Modifier.fillMaxSize().hazeSource(state = playerHazeState)) {
        VideoPlayerHost(
            player = player,
            aspectRatioMode = aspectRatioMode,
            modifier = Modifier.fillMaxSize(),
            onUserActivity = onUserActivity,
            onToggleControls = onToggleControls,
        )

        AmbientLightLayer(
            ambientImage = ambientImage,
            ambientColors = ambientColors,
            isEnabled = ambientEnabled,
            intensity = ambientIntensity,
            ambientType = ambientType,
            isPlaying = isPlaying,
            playbackState = playbackState,
            videoSize = videoSize,
            aspectRatioMode = aspectRatioMode,
            anamorphicCrop = anamorphicCrop,
            anamorphicSafeZone = anamorphicSafeZone,
            anamorphicExponent = anamorphicExponent,
            modifier = Modifier.fillMaxSize(),
        )
    }

    if (!isMpvMissing) {
        SeekRippleOverlay(
            seekSession = seekSession,
            modifier = Modifier.fillMaxSize(),
        )

        PlayerGestureLayer(
            isLocked = isLocked,
            isSeekActive = seekSession != null,
            platformBridge = platformBridge,
            gestureBrightnessEnabled = gestureBrightnessEnabled,
            gestureVolumeEnabled = gestureVolumeEnabled,
            gestureSeekDoubleTapEnabled = gestureSeekDoubleTapEnabled,
            gestureSeekDragEnabled = gestureSeekDragEnabled,
            gestureHoldRequired = gestureHoldRequired,
            onSeekByDelta = onSeekByDelta,
            onToggleControls = onToggleControls,
            onDoubleTapSeek = onDoubleTapSeek,
            onTogglePlay = onTogglePlay,
            onSpeedBoost = onSpeedBoost,
            onHudUpdate = onHudUpdate,
            onShowLockHint = onShowLockHint,
        )

        PlayerGestureHud(
            hudType = hudType,
            valuePercent = hudValue,
            modifier = Modifier.align(Alignment.Center),
        )
    }

    AnimatedVisibility(
        visible = !showControls && isMediaLoading && !isMpvMissing,
        enter = fadeIn(motion.fastEffects()),
        exit = fadeOut(motion.fastEffects()),
        modifier = Modifier.align(Alignment.Center),
    ) {
        PlayerLoadingIndicator(size = 56.dp)
    }

    if (!isMpvMissing) {
        TorrentPlayerHud(
            state = state,
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 72.dp, start = 16.dp),
        )

        PlayerProminentSkipOverlay(
            activeSkip = activeSkip,
            onSkip = { targetMs -> player.seekTo(targetMs) },
            autoSkip = skipOpeningEnabled,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(end = 24.dp, bottom = skipBottomPadding),
        )
    }
}

@Composable
internal fun PlayerErrorDialogHost(
    state: PlayerStore.State,
    component: PlayerComponent,
    onBack: () -> Unit,
    onOpenStore: (() -> Unit)?,
    onSelectMode: (SelectionMode) -> Unit,
    onShowControls: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentError = state.error ?: return
    val availableSourceCount =
        if (state.playbackMode == PlaybackMode.TORRENTS) {
            state.torrentSources.size
        } else {
            state.translationGroups.sumOf { it.players.size }
        }
    PlayerErrorDialog(
        error = currentError,
        onRetry = { component.onIntent(PlayerStore.Intent.Retry) },
        onExit = onBack,
        modifier = modifier,
        onChangeSource =
            if (availableSourceCount > 1) {
                {
                    component.onIntent(PlayerStore.Intent.DismissError)
                    onSelectMode(
                        if (state.playbackMode == PlaybackMode.TORRENTS) {
                            SelectionMode.TORRENTS
                        } else {
                            SelectionMode.AUDIO
                        },
                    )
                }
            } else {
                null
            },
        onOpenStore = onOpenStore,
        onDismiss =
            if (availableSourceCount > 0) {
                {
                    component.onIntent(PlayerStore.Intent.DismissError)
                    onShowControls()
                }
            } else {
                onBack
            },
    )
}
