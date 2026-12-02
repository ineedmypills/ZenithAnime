package com.pilldev.zenith.ui

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.PlatformInfoProvider

public val LocalPlatformInfoProvider: ProvidableCompositionLocal<PlatformInfoProvider> =
    staticCompositionLocalOf {
        DefaultPlatformInfoProvider
    }

public object DefaultPlatformInfoProvider : PlatformInfoProvider {
    override val platform: AppPlatform = AppPlatform.Desktop

    override fun getRunningPlatformName(): String = "Zenith"
}
