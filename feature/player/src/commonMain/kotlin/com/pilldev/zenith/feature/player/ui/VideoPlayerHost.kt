package com.pilldev.zenith.feature.player.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.pilldev.zenith.feature.player.model.AspectRatioMode
import com.pilldev.zenith.feature.player.player.ZenithPlayer

@Composable
public expect fun VideoPlayerHost(
    player: ZenithPlayer,
    aspectRatioMode: AspectRatioMode,
    modifier: Modifier = Modifier,
    onUserActivity: (() -> Unit)? = null,
    onToggleControls: (() -> Unit)? = null,
    overlay: (@Composable () -> Unit)? = null,
)
