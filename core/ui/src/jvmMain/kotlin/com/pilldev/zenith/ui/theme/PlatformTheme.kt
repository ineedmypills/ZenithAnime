package com.pilldev.zenith.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

@Composable
public actual fun rememberPlatformWallpaperSeed(isDark: Boolean): Color =
    remember(isDark) {
        DesktopAccentColorProber.probe().accentColor ?: Purple40
    }
