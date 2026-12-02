package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.preferences.PreferencesStore
import com.pilldev.zenith.data.preferences.mapState
import com.pilldev.zenith.domain.model.SubtitlePreferences
import com.pilldev.zenith.domain.repository.SubtitleSettingsRepository
import kotlinx.coroutines.flow.StateFlow

public class SubtitleSettingsRepositoryImpl(
    private val store: PreferencesStore,
) : SubtitleSettingsRepository {
    override val subtitlePreferences: StateFlow<SubtitlePreferences> = store.preferences.mapState { it.subtitles }
    override val subtitleFontScale: StateFlow<Float> = store.preferences.mapState { it.subtitles.subtitleFontScale }
    override val subtitleDelay: StateFlow<Double> = store.preferences.mapState { it.subtitles.subtitleDelay }
    override val preferredSubtitleLanguage: StateFlow<String> = store.preferences.mapState { it.subtitles.preferredSubtitleLanguage }
    override val activeSubtitleProviders: StateFlow<Set<String>> = store.preferences.mapState { it.subtitles.activeSubtitleProviders }
    override val subtitleFallbackOrder: StateFlow<List<String>> = store.preferences.mapState { it.subtitles.subtitleFallbackOrder }

    override fun updateSubtitles(transform: (SubtitlePreferences) -> SubtitlePreferences) {
        store.updatePreferences { it.copy(subtitles = transform(it.subtitles)) }
    }

    override fun setSubtitleFontScale(scale: Float) = updateSubtitles { it.copy(subtitleFontScale = scale) }

    override fun setSubtitleDelay(delay: Double) = updateSubtitles { it.copy(subtitleDelay = delay) }

    override fun setPreferredSubtitleLanguage(lang: String) = updateSubtitles { it.copy(preferredSubtitleLanguage = lang) }

    override fun setActiveSubtitleProviders(providers: Set<String>) = updateSubtitles { it.copy(activeSubtitleProviders = providers) }

    override fun toggleSubtitleProvider(
        provider: String,
        active: Boolean,
    ) = updateSubtitles {
        val current = it.activeSubtitleProviders.toMutableSet()
        if (active) current.add(provider) else current.remove(provider)
        it.copy(activeSubtitleProviders = current)
    }

    override fun setSubtitleFallbackOrder(order: List<String>) = updateSubtitles { it.copy(subtitleFallbackOrder = order) }
}
