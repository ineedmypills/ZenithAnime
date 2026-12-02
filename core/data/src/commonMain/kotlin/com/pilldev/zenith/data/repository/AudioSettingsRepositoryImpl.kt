package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.preferences.PreferencesStore
import com.pilldev.zenith.data.preferences.mapState
import com.pilldev.zenith.domain.model.AudioPreferences
import com.pilldev.zenith.domain.repository.AudioSettingsRepository
import kotlinx.coroutines.flow.StateFlow

public class AudioSettingsRepositoryImpl(
    private val store: PreferencesStore,
) : AudioSettingsRepository {
    override val audioPreferences: StateFlow<AudioPreferences> = store.preferences.mapState { it.audio }
    override val volumeNormalization: StateFlow<Boolean> = store.preferences.mapState { it.audio.volumeNormalization }

    override fun updateAudio(transform: (AudioPreferences) -> AudioPreferences) {
        store.updatePreferences { it.copy(audio = transform(it.audio)) }
    }

    override fun setVolumeNormalization(value: Boolean) = updateAudio { it.copy(volumeNormalization = value) }
}
