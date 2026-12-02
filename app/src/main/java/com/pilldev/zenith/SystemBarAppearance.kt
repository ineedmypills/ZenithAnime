package com.pilldev.zenith

import android.graphics.Color
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat

internal data class SystemBarAppearance(
    val useLightStatusBars: Boolean,
    val useLightNavigationBars: Boolean,
)

internal fun resolveSystemBarAppearance(isDarkTheme: Boolean): SystemBarAppearance =
    SystemBarAppearance(
        useLightStatusBars = !isDarkTheme,
        useLightNavigationBars = !isDarkTheme,
    )

internal fun ComponentActivity.applyZenithSystemBars(
    isDarkTheme: Boolean,
    view: View = window.decorView,
) {
    val barStyle =
        if (isDarkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
    enableEdgeToEdge(
        statusBarStyle = barStyle,
        navigationBarStyle = barStyle,
    )
    syncZenithInsetsAppearance(isDarkTheme = isDarkTheme, view = view)
}

internal fun ComponentActivity.syncZenithInsetsAppearance(
    isDarkTheme: Boolean,
    view: View = window.decorView,
) {
    val appearance = resolveSystemBarAppearance(isDarkTheme)
    val controller = WindowCompat.getInsetsController(window, view)
    if (controller.isAppearanceLightStatusBars != appearance.useLightStatusBars) {
        controller.isAppearanceLightStatusBars = appearance.useLightStatusBars
    }
    if (controller.isAppearanceLightNavigationBars != appearance.useLightNavigationBars) {
        controller.isAppearanceLightNavigationBars = appearance.useLightNavigationBars
    }
}
