package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.AppearancePreferences
import kotlinx.coroutines.flow.StateFlow

public interface AppearanceSettingsRepository {
    public val appearancePreferences: StateFlow<AppearancePreferences>

    public val ambientModeEnabled: StateFlow<Boolean>
    public val ambientModeIntensity: StateFlow<Float>
    public val ambientModeType: StateFlow<String>

    public fun updateAppearance(transform: (AppearancePreferences) -> AppearancePreferences)

    public fun setAmbientModeEnabled(enabled: Boolean)

    public fun setAmbientModeIntensity(intensity: Float)

    public fun setAmbientModeType(type: String)
}
