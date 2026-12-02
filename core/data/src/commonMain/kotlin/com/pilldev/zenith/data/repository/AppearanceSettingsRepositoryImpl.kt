package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.preferences.PreferencesStore
import com.pilldev.zenith.data.preferences.mapState
import com.pilldev.zenith.domain.model.AppearancePreferences
import com.pilldev.zenith.domain.repository.AppearanceSettingsRepository
import kotlinx.coroutines.flow.StateFlow

public class AppearanceSettingsRepositoryImpl(
    private val store: PreferencesStore,
) : AppearanceSettingsRepository {
    override val appearancePreferences: StateFlow<AppearancePreferences> = store.preferences.mapState { it.appearance }
    override val ambientModeEnabled: StateFlow<Boolean> = store.preferences.mapState { it.appearance.ambientModeEnabled }
    override val ambientModeIntensity: StateFlow<Float> = store.preferences.mapState { it.appearance.ambientModeIntensity }
    override val ambientModeType: StateFlow<String> = store.preferences.mapState { it.appearance.ambientModeType }

    override fun updateAppearance(transform: (AppearancePreferences) -> AppearancePreferences) {
        store.updatePreferences { it.copy(appearance = transform(it.appearance)) }
    }

    override fun setAmbientModeEnabled(enabled: Boolean) = updateAppearance { it.copy(ambientModeEnabled = enabled) }

    override fun setAmbientModeIntensity(intensity: Float) = updateAppearance { it.copy(ambientModeIntensity = intensity) }

    override fun setAmbientModeType(type: String) = updateAppearance { it.copy(ambientModeType = type) }
}
