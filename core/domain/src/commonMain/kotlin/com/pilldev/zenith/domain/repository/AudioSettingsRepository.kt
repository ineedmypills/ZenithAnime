package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.AudioPreferences
import kotlinx.coroutines.flow.StateFlow

public interface AudioSettingsRepository {
    public val audioPreferences: StateFlow<AudioPreferences>

    public val volumeNormalization: StateFlow<Boolean>

    public fun updateAudio(transform: (AudioPreferences) -> AudioPreferences)

    public fun setVolumeNormalization(value: Boolean)
}
