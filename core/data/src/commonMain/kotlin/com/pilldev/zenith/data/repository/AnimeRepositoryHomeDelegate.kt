package com.pilldev.zenith.data.repository

import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.model.HomeDataResult
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult

private val logger = Logger.withTag("AnimeRepositoryHomeDelegate")

internal suspend fun fetchHomeDataDelegate(
    providerRegistry: ProviderRegistry,
    preferredCatalogId: String?,
    cacheManager: InMemoryAnimeCache,
    forceRefresh: Boolean,
): HomeDataResult {
    val preferredId = preferredCatalogId?.takeIf(String::isNotBlank)?.let { ProviderId(it) }
    val catalog = if (preferredId != null) {
        providerRegistry.getCatalogProvider(preferredId)
    } else {
        providerRegistry.catalogProviders().firstOrNull()
    }

    if (catalog == null) {
        val available = providerRegistry.catalogProviders().map { it.manifest.id.value }
        logger.w { "No catalog provider found to fetch home data (preferredCatalogId=$preferredCatalogId, available=$available)" }
        return HomeDataResult(emptyList(), emptyList())
    }

    val providerId = catalog.manifest.id
    val trendingCacheKey = "trending_${providerId.value}"
    val seasonalCacheKey = "seasonal_${providerId.value}"

    if (!forceRefresh) {
        val homeTtlMillis = 6 * 3600 * 1000L
        val cachedTrending = cacheManager.getCache(trendingCacheKey, homeTtlMillis)
        val cachedSeasonal = cacheManager.getCache(seasonalCacheKey, homeTtlMillis)
        if (cachedTrending != null && cachedSeasonal != null && (cachedTrending.isNotEmpty() || cachedSeasonal.isNotEmpty())) {
            logger.d { "Returning cached home data for '${providerId.value}' (${cachedTrending.size} trending, ${cachedSeasonal.size} seasonal)" }
            return HomeDataResult(cachedTrending, cachedSeasonal)
        }
    }

    logger.d { "Fetching home sections from catalog '${providerId.value}'" }
    val sectionsResult = catalog.getHomeSections()
    val sections = when (sectionsResult) {
        is ProviderResult.Success -> {
            logger.d { "Catalog '${providerId.value}' returned ${sectionsResult.data.size} home sections" }
            sectionsResult.data
        }
        is ProviderResult.Failure -> {
            logger.e { "Failed to get home sections from catalog '${providerId.value}': ${sectionsResult.message}" }
            emptyList()
        }
    }
    val trending = sections.firstOrNull()?.items?.map { it.toAnime(providerId) } ?: emptyList()
    val seasonal = (sections.getOrNull(1)?.items ?: emptyList()).map { it.toAnime(providerId) }

    if (trending.isNotEmpty() || seasonal.isNotEmpty()) {
        (trending + seasonal).forEach { cacheManager.preCacheDetails(it) }
        cacheManager.setCache(trendingCacheKey, trending)
        cacheManager.setCache(seasonalCacheKey, seasonal)
    } else {
        logger.w { "Catalog '${providerId.value}' home data returned 0 trending and 0 seasonal items" }
    }
    return HomeDataResult(trending, seasonal)
}
