package com.pilldev.zenith.domain.model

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
) {
    public val hasAny: Boolean
        get() = hasCatalog || hasVideo || hasSubtitles || hasSkipTimings || hasPosters || hasTrackers || hasImport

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

    for (provider in this) {
        val caps = provider.manifest.capabilities
        if (ProviderCapability.CATALOG in caps || provider is CatalogProvider) {
            hasCatalog = true
        }
        if (ProviderCapability.MEDIA_SOURCE in caps ||
            ProviderCapability.TORRENT_SOURCE in caps ||
            provider is MediaSourceProvider ||
            provider is TorrentSourceProvider
        ) {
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
    }

    return ProviderAvailability(
        hasCatalog = hasCatalog,
        hasVideo = hasVideo,
        hasSubtitles = hasSubtitles,
        hasSkipTimings = hasSkipTimings,
        hasPosters = hasPosters,
        hasTrackers = hasTrackers,
        hasImport = hasImport,
    )
}
