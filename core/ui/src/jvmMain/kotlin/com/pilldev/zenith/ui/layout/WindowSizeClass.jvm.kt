package com.pilldev.zenith.ui.layout

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
public actual fun calculateWindowSize(): WindowSizeClass = calculateWindowSizeClass()

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
public actual fun calculateZenithWidthSizeClass(): ZenithWidthSizeClass {
    val containerWidthPx = LocalWindowInfo.current.containerSize.width
    if (containerWidthPx > 0) {
        val widthDp = with(LocalDensity.current) { containerWidthPx.toDp() }
        return ZenithWidthSizeClass.fromWidth(widthDp)
    }
    return when (calculateWindowSizeClass().widthSizeClass) {
        WindowWidthSizeClass.Compact -> ZenithWidthSizeClass.Compact
        WindowWidthSizeClass.Medium -> ZenithWidthSizeClass.Medium
        else -> ZenithWidthSizeClass.Expanded
    }
}
