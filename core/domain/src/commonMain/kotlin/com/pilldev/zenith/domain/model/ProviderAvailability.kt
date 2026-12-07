package com.pilldev.zenith.domain.model

import com.pilldev.zenith.provider.BalancerProvider
import com.pilldev.zenith.provider.CatalogProvider
import com.pilldev.zenith.provider.ImportProvider
import com.pilldev.zenith.provider.MediaSourceProvider
import com.pilldev.zenith.provider.PosterSourceProvider
import com.pilldev.zenith.provider.SkipTimingsProvider
import com.pilldev.zenith.provider.SubtitleSourceProvider
import com.pilldev.zenith.provider.TorrentSourceProvider
import com.pilldev.zenith.provider.TrackerProvider
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.ProviderCapability
import kotlinx.serialization.Serializable

@Serializable
public data class ProviderAvailability(
    val hasCatalog: Boolean = false,
    val hasVideo: Boolean = false,
    val hasSubtitles: Boolean = false,
    val hasSkipTimings: Boolean = false,
    val hasPosters: Boolean = false,
    val hasTrackers: Boolean = false,
    val hasImport: Boolean = false,
    val hasStreaming: Boolean = false,
    val hasTorrents: Boolean = false,
    val hasBalancer: Boolean = false,
) {
    public val hasAny: Boolean
        get() = hasCatalog || hasVideo || hasSubtitles || hasSkipTimings || hasPosters || hasTrackers || hasImport || hasBalancer

    public companion object {
        public val NONE: ProviderAvailability = ProviderAvailability()
    }
}

public fun Collection<ZenithProvider>.toProviderAvailability(): ProviderAvailability {
    var hasCatalog = false
    var hasVideo = false
    var hasSubtitles = false
    var hasSkipTimings = false
    var hasPosters = false
    var hasTrackers = false
    var hasImport = false
    var hasStreaming = false
    var hasTorrents = false
    var hasBalancer = false

    for (provider in this) {
        val caps = provider.manifest.capabilities
        if (ProviderCapability.CATALOG in caps || provider is CatalogProvider) {
            hasCatalog = true
        }
        val streaming = ProviderCapability.MEDIA_SOURCE in caps || provider is MediaSourceProvider
        val torrents = ProviderCapability.TORRENT_SOURCE in caps || provider is TorrentSourceProvider
        if (streaming) hasStreaming = true
        if (torrents) hasTorrents = true
        if (streaming || torrents) {
            hasVideo = true
        }
        if (ProviderCapability.SUBTITLES in caps || provider is SubtitleSourceProvider) {
            hasSubtitles = true
        }
        if (ProviderCapability.SKIP_TIMINGS in caps || provider is SkipTimingsProvider) {
            hasSkipTimings = true
        }
        if (ProviderCapability.POSTER_SOURCE in caps || provider is PosterSourceProvider) {
            hasPosters = true
        }
        if (ProviderCapability.TRACKER in caps || provider is TrackerProvider) {
            hasTrackers = true
        }
        if (ProviderCapability.IMPORT in caps || provider is ImportProvider) {
            hasImport = true
        }
        if (ProviderCapability.BALANCER in caps || provider is BalancerProvider) {
            hasBalancer = true
        }
    }

    return ProviderAvailability(
        hasCatalog = hasCatalog,
        hasVideo = hasVideo,
        hasSubtitles = hasSubtitles,
        hasSkipTimings = hasSkipTimings,
        hasPosters = hasPosters,
        hasTrackers = hasTrackers,
        hasImport = hasImport,
        hasStreaming = hasStreaming,
        hasTorrents = hasTorrents,
        hasBalancer = hasBalancer,
    )
}
