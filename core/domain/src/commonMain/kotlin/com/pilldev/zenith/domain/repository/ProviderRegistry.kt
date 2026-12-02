package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.ProviderAvailability
import com.pilldev.zenith.provider.BalancerProvider
import com.pilldev.zenith.provider.CatalogProvider
import com.pilldev.zenith.provider.ImportProvider
import com.pilldev.zenith.provider.MediaSourceProvider
import com.pilldev.zenith.provider.PosterSourceProvider
import com.pilldev.zenith.provider.SkipTimingsProvider
import com.pilldev.zenith.provider.StreamExtractor
import com.pilldev.zenith.provider.StreamExtractorProvider
import com.pilldev.zenith.provider.SubtitleSourceProvider
import com.pilldev.zenith.provider.TorrentSourceProvider
import com.pilldev.zenith.provider.TrackerProvider
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderTestResult
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.StateFlow

public interface ProviderRegistry {
    public val providers: StateFlow<ImmutableList<ZenithProvider>>
    public val availability: StateFlow<ProviderAvailability>

    public fun hasCatalogProvider(): Boolean = availability.value.hasCatalog

    public fun hasVideoProvider(): Boolean = availability.value.hasVideo

    public fun hasSubtitleProvider(): Boolean = availability.value.hasSubtitles

    public fun hasSkipTimingsProvider(): Boolean = availability.value.hasSkipTimings

    public fun mediaSourceProviders(): List<MediaSourceProvider> =
        providers.value
            .filter { ProviderCapability.MEDIA_SOURCE in it.manifest.capabilities }
            .filterIsInstance<MediaSourceProvider>()

    public fun posterProviders(): List<PosterSourceProvider> =
        providers.value
            .filter { ProviderCapability.POSTER_SOURCE in it.manifest.capabilities }
            .filterIsInstance<PosterSourceProvider>()

    public fun skipProviders(): List<SkipTimingsProvider> =
        providers.value
            .filter { ProviderCapability.SKIP_TIMINGS in it.manifest.capabilities }
            .filterIsInstance<SkipTimingsProvider>()

    public fun subtitleProviders(): List<SubtitleSourceProvider> =
        providers.value
            .filter { ProviderCapability.SUBTITLES in it.manifest.capabilities }
            .filterIsInstance<SubtitleSourceProvider>()

    public fun torrentProviders(): List<TorrentSourceProvider> =
        providers.value
            .filter { ProviderCapability.TORRENT_SOURCE in it.manifest.capabilities }
            .filterIsInstance<TorrentSourceProvider>()

    public fun streamExtractors(): List<StreamExtractor> =
        providers.value
            .filter { ProviderCapability.STREAM_EXTRACTOR in it.manifest.capabilities }
            .flatMap { provider ->
                when (provider) {
                    is StreamExtractor -> listOf(provider)
                    is StreamExtractorProvider -> provider.streamExtractors()
                    else -> emptyList()
                }
            }

    public fun importProviders(): List<ImportProvider> =
        providers.value
            .filter { ProviderCapability.IMPORT in it.manifest.capabilities }
            .filterIsInstance<ImportProvider>()

    public fun catalogProviders(): List<CatalogProvider> =
        providers.value
            .filter { ProviderCapability.CATALOG in it.manifest.capabilities }
            .filterIsInstance<CatalogProvider>()

    public fun trackerProviders(): List<TrackerProvider> =
        providers.value
            .filter { ProviderCapability.TRACKER in it.manifest.capabilities }
            .filterIsInstance<TrackerProvider>()

    public fun balancerProviders(): List<BalancerProvider> =
        providers.value
            .filter { ProviderCapability.BALANCER in it.manifest.capabilities }
            .filterIsInstance<BalancerProvider>()

    public fun getBalancerProvider(id: ProviderId): BalancerProvider? = balancerProviders().find { it.manifest.id == id }

    public fun resolveAssetPath(
        providerId: ProviderId,
        relativePath: String,
    ): String? = null

    public fun findImportProvider(extension: String): ImportProvider? =
        importProviders().firstOrNull { provider ->
            provider.supportedExtensions.any { it.equals(extension, ignoreCase = true) }
        }

    public fun getCatalogProvider(id: ProviderId): CatalogProvider? = catalogProviders().find { it.manifest.id == id }

    public fun getTrackerProvider(id: ProviderId): TrackerProvider? = trackerProviders().find { it.manifest.id == id }

    public fun getProvider(id: ProviderId): ZenithProvider?

    public fun getMediaProvider(id: ProviderId): MediaSourceProvider? = mediaSourceProviders().find { it.manifest.id == id }

    public fun getPosterProvider(id: ProviderId): PosterSourceProvider? = posterProviders().find { it.manifest.id == id }

    public fun getSkipProvider(id: ProviderId): SkipTimingsProvider? = skipProviders().find { it.manifest.id == id }

    public fun getSubtitleProvider(id: ProviderId): SubtitleSourceProvider? = subtitleProviders().find { it.manifest.id == id }

    public fun getTorrentProvider(id: ProviderId): com.pilldev.zenith.provider.TorrentSourceProvider? = torrentProviders().find { it.manifest.id == id }

    public suspend fun testProvider(id: ProviderId): ProviderTestResult? = null

    public suspend fun executeProviderAction(
        id: ProviderId,
        actionId: String
    ): ProviderResult<String>? = null

    public suspend fun register(provider: ZenithProvider)

    public suspend fun registerAll(providers: Collection<ZenithProvider>) {
        for (provider in providers) register(provider)
    }

    public suspend fun unregister(id: ProviderId)
}
