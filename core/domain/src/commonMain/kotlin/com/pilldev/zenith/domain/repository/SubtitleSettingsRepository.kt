package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.SubtitlePreferences
import kotlinx.coroutines.flow.StateFlow

public interface SubtitleSettingsRepository {
    public val subtitlePreferences: StateFlow<SubtitlePreferences>

    public val subtitleFontScale: StateFlow<Float>
    public val subtitleDelay: StateFlow<Double>
    public val preferredSubtitleLanguage: StateFlow<String>
    public val activeSubtitleProviders: StateFlow<Set<String>>
    public val subtitleFallbackOrder: StateFlow<List<String>>

    public fun updateSubtitles(transform: (SubtitlePreferences) -> SubtitlePreferences)

    public fun setSubtitleFontScale(scale: Float)

    public fun setSubtitleDelay(delay: Double)

    public fun setPreferredSubtitleLanguage(lang: String)

    public fun setActiveSubtitleProviders(providers: Set<String>)

    public fun toggleSubtitleProvider(
        provider: String,
        active: Boolean
    )

    public fun setSubtitleFallbackOrder(order: List<String>)
}
