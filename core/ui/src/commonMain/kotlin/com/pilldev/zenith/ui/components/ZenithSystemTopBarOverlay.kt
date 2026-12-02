package com.pilldev.zenith.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pilldev.zenith.ui.theme.LocalBlurSettings
import com.pilldev.zenith.ui.theme.LocalHazeState
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.material3.Material3

/**
 * Унифицированная системная плашка (строка уведомлений/статуса) для всех экранов приложения Zenith.
 * А) При выключенном блюре: прямое продолжение контента с Masked-затемнением (сверху вниз 1 -> 0 прозрачности).
 * Б) При включенном блюре: прямое продолжение контента с Masked-размытием (сверху вниз 1 -> 0 интенсивности).
 */
@Composable
public fun ZenithSystemTopBarOverlay(
    modifier: Modifier = Modifier,
) {
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    if (statusBarHeight <= 0.dp) return

    val isBlurEnabled = LocalBlurSettings.current.panels
    val hazeState = LocalHazeState.current
    val overlayHeight = statusBarHeight + 12.dp
    val surfaceColor = MaterialTheme.colorScheme.surface
    val backgroundColor = MaterialTheme.colorScheme.background

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(overlayHeight)
                .zIndex(25f)
                .then(
                    if (isBlurEnabled && hazeState != null) {
                        Modifier.hazeBlur(
                            input = HazeInput.Backdrop(hazeState),
                            style =
                                HazeBlurStyle.Material3(containerColor = surfaceColor) {
                                    blurRadius(24.dp)
                                    noiseFactor(0.02f)
                                    progressive(
                                        HazeProgressive.verticalGradient(
                                            startIntensity = 1f,
                                            endIntensity = 0f,
                                        ),
                                    )
                                },
                        )
                    } else {
                        Modifier.background(
                            Brush.verticalGradient(
                                colors =
                                    listOf(
                                        backgroundColor.copy(alpha = 0.85f),
                                        Color.Transparent,
                                    ),
                            ),
                        )
                    },
                ),
    )
}
