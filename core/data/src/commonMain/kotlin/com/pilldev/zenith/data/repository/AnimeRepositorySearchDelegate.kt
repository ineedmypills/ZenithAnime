package com.pilldev.zenith.data.repository

import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.local.AnimeFtsEntity
import com.pilldev.zenith.data.local.dao.ZenithAnimeFtsDao
import com.pilldev.zenith.data.local.dao.safeSearchMediaIds
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.provider.CatalogProvider
import com.pilldev.zenith.provider.model.ProviderResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private val logger = Logger.withTag("AnimeRepositorySearchDelegate")

internal suspend fun fetchPopularAnimeDelegate(
    catalogs: List<CatalogProvider>,
    cacheManager: InMemoryAnimeCache,
    page: Int,
    limit: Int,
): List<Anime> {
    if (catalogs.isEmpty()) {
        logger.w { "No catalog providers available for getPopularAnime" }
        return emptyList()
    }
    for (catalog in catalogs) {
        try {
            val result = catalog.search("", page = page, pageSize = limit)
            when (result) {
                is ProviderResult.Success -> {
                    if (result.data.items.isNotEmpty()) {
                        val list = result.data.items.map { it.toAnime(catalog.manifest.id) }
                        list.forEach { cacheManager.preCacheDetails(it) }
                        return list
                    } else {
                        logger.d { "Catalog ${catalog.manifest.id.value} returned 0 popular anime items" }
                    }
                }
                is ProviderResult.Failure -> {
                    logger.w { "Catalog ${catalog.manifest.id.value} returned search failure: ${result.message}" }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logger.w(e) { "Catalog ${catalog.manifest.id.value} failed search, falling back" }
        }
    }
    return emptyList()
}

internal suspend fun searchAnimesDelegate(
    catalogs: List<CatalogProvider>,
    activeCatalogId: String,
    cacheManager: InMemoryAnimeCache,
    animeFtsDao: ZenithAnimeFtsDao,
    applicationScope: CoroutineScope,
    appDispatchers: AppDispatchers,
    query: String,
    limit: Int,
    page: Int,
    filters: Map<String, String> = emptyMap(),
): List<Anime> {
    if (catalogs.isEmpty()) {
        logger.w { "No catalog providers available for searchAnimes('$query')" }
        return emptyList()
    }
    for (catalog in catalogs) {
        try {
            val result = catalog.search(query = query, page = page, pageSize = limit, filters = filters)
            when (result) {
                is ProviderResult.Success -> {
                    if (result.data.items.isNotEmpty()) {
                        val list = result.data.items.map { it.toAnime(catalog.manifest.id) }
                        list.forEach { cacheManager.preCacheDetails(it) }
                        applicationScope.launch(appDispatchers.io) {
                            animeFtsDao.insertAll(
                                list.map { anime ->
                                    AnimeFtsEntity(
                                        rowId = 0,
                                        mediaId = anime.mediaId.value,
                                        russian = anime.russian.orEmpty(),
                                        english = anime.name,
                                        romaji = "",
                                        synonyms = anime.mediaRef.alternateTitles.joinToString(" "),
                                        synopsis = anime.description.orEmpty(),
                                    )
                                },
                            )
                        }
                        return list
                    } else {
                        logger.d { "Catalog ${catalog.manifest.id.value} returned 0 search items for '$query'" }
                    }
                }
                is ProviderResult.Failure -> {
                    logger.w { "Catalog ${catalog.manifest.id.value} returned search failure for '$query': ${result.message}" }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logger.w(e) { "Catalog ${catalog.manifest.id.value} failed search '$query', trying fallback" }
        }
    }
    val ftsMatches = animeFtsDao.safeSearchMediaIds(query)
    if (ftsMatches.isNotEmpty()) {
        val localAnimes =
            ftsMatches.mapNotNull { mediaId ->
                mediaId.toIntOrNull()?.let { id ->
                    cacheManager.getAnimeDetailsForProvider(id, activeCatalogId)?.first
                        ?: cacheManager.detailCache.get(id)?.takeIf { cached ->
                            val source = cached.sourceCatalogProviderId()
                            source == null || source.equals(activeCatalogId, ignoreCase = true)
                        }
                }
            }
        if (localAnimes.isNotEmpty()) return localAnimes
    }
    return emptyList()
}
