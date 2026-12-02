package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.SourcePreferences
import kotlinx.coroutines.flow.StateFlow

public interface SourceSettingsRepository {
    public val sourcePreferences: StateFlow<SourcePreferences>

    public val skipProvider: StateFlow<String>
    public val skipFallbackOrder: StateFlow<List<String>>
    public val activeSkipProviders: StateFlow<Set<String>>
    public val posterProvider: StateFlow<String>
    public val posterFallbackOrder: StateFlow<List<String>>
    public val activePosters: StateFlow<Set<String>>
    public val sourceProvider: StateFlow<String>
    public val sourceFallbackOrder: StateFlow<List<String>>
    public val activeStreamingSources: StateFlow<Set<String>>
    public val activeTorrentSources: StateFlow<Set<String>>
    public val metadataProvider: StateFlow<String>
    public val balancerProvider: StateFlow<String>

    public fun updateSources(transform: (SourcePreferences) -> SourcePreferences)

    public fun setSkipProvider(provider: String)

    public fun setSkipFallbackOrder(order: List<String>)

    public fun toggleSkip(
        provider: String,
        active: Boolean
    )

    public fun setActiveSkipProviders(providers: Set<String>)

    public fun setPosterProvider(provider: String)

    public fun setPosterFallbackOrder(order: List<String>)

    public fun togglePoster(
        poster: String,
        active: Boolean
    )

    public fun setActivePosters(posters: Set<String>)

    public fun setSourceProvider(provider: String)

    public fun setSourceFallbackOrder(order: List<String>)

    public fun toggleStreamingSource(
        source: String,
        active: Boolean
    )

    public fun toggleTorrentSource(
        tracker: String,
        active: Boolean
    )

    public fun setActiveStreamingSources(sources: Set<String>)

    public fun setActiveTorrentSources(sources: Set<String>)

    public fun setMetadataProvider(provider: String)

    public fun setBalancerProvider(provider: String)
}
