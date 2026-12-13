package com.pilldev.zenith.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.PlatformInfoProvider

@Immutable
public data class WindowFullscreenController(
    val isFullscreen: Boolean,
    val toggleFullscreen: () -> Unit,
)

public val LocalWindowFullscreenController: ProvidableCompositionLocal<WindowFullscreenController?> =
    staticCompositionLocalOf { null }

public val LocalPlatformInfoProvider: ProvidableCompositionLocal<PlatformInfoProvider> =
    staticCompositionLocalOf {
        DefaultPlatformInfoProvider
    }

public object DefaultPlatformInfoProvider : PlatformInfoProvider {
    override val platform: AppPlatform = AppPlatform.Desktop

    override fun getRunningPlatformName(): String = "Zenith"
}
