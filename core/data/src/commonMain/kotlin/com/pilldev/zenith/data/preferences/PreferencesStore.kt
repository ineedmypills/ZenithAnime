package com.pilldev.zenith.data.preferences

import com.pilldev.zenith.domain.model.AppPreferences
import kotlinx.coroutines.flow.StateFlow

public interface PreferencesStore {
    public val preferences: StateFlow<AppPreferences>

    public fun updatePreferences(transform: (AppPreferences) -> AppPreferences)
}
