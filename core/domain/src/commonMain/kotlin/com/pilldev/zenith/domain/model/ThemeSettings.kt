package com.pilldev.zenith.domain.model

import kotlinx.coroutines.flow.StateFlow

public enum class ThemeMode {
    ZENITH,
    EXPRESSIVE,
    STANDARD,
}

public enum class DarkModeConfig {
    LIGHT,
    DARK,
    SYSTEM,
}

public interface ThemeSettingsDelegate {
    public val isReady: StateFlow<Boolean>
    public val themeMode: StateFlow<ThemeMode>
    public val isAmoledMode: StateFlow<Boolean>
    public val darkModeConfig: StateFlow<DarkModeConfig>
    public val isOnboarded: StateFlow<Boolean>
    public val isImmersiveModeEnabled: StateFlow<Boolean>
    public val appIcon: StateFlow<String>
    public val isBlurEnabled: StateFlow<Boolean>
    public val isBlurPanelsEnabled: StateFlow<Boolean>
    public val isBlurCardsEnabled: StateFlow<Boolean>
    public val isBlurDetailsEnabled: StateFlow<Boolean>
    public val isDynamicIconColorEnabled: StateFlow<Boolean>

    public fun getThemeMode(): ThemeMode = themeMode.value

    public fun isAmoledMode(): Boolean = isAmoledMode.value

    public fun getDarkModeConfig(): DarkModeConfig = darkModeConfig.value

    public fun isImmersiveModeEnabled(): Boolean = isImmersiveModeEnabled.value

    public fun getAppIcon(): String = appIcon.value

    public fun isBlurEnabled(): Boolean = isBlurEnabled.value

    public fun isBlurPanelsEnabled(): Boolean = isBlurPanelsEnabled.value

    public fun isBlurCardsEnabled(): Boolean = isBlurCardsEnabled.value

    public fun isBlurDetailsEnabled(): Boolean = isBlurDetailsEnabled.value

    public fun isDynamicIconColorEnabled(): Boolean = isDynamicIconColorEnabled.value

    public fun setThemeMode(mode: ThemeMode)

    public fun setAmoledMode(enabled: Boolean)

    public fun setDarkModeConfig(config: DarkModeConfig)

    public fun setImmersiveModeEnabled(enabled: Boolean)

    public fun setAppIcon(iconName: String)

    public fun setBlurEnabled(enabled: Boolean)

    public fun setBlurPanelsEnabled(enabled: Boolean) {}

    public fun setBlurCardsEnabled(enabled: Boolean) {}

    public fun setBlurDetailsEnabled(enabled: Boolean) {}

    public fun setDynamicIconColorEnabled(enabled: Boolean) {}

    public fun setOnboarded(enabled: Boolean)
}
