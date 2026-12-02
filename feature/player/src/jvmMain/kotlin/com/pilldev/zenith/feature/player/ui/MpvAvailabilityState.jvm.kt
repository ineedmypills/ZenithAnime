package com.pilldev.zenith.feature.player.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.pilldev.zenith.feature.player.player.DesktopZenithPlayer
import com.pilldev.zenith.feature.player.player.ZenithPlayer

@Composable
internal actual fun rememberIsMpvMissing(player: ZenithPlayer): Boolean {
    val desktopPlayer = player as? DesktopZenithPlayer ?: return false
    val guide by desktopPlayer.mpvGuide.collectAsState()
    return !guide.isInstalled
}
