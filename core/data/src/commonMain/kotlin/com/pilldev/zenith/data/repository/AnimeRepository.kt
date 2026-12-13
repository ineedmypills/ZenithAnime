package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.PlayerSettingsManager
import com.pilldev.zenith.data.local.PosterCacheEntity
import com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao
import com.pilldev.zenith.data.local.dao.ZenithAnimeFtsDao
import com.pilldev.zenith.data.local.dao.ZenithBookmarkDao
import com.pilldev.zenith.data.torrent.TorrentResult
import com.pilldev.zenith.data.torrent.TorrentSearcher
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.model.HomeDataResult
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.RelatedAnime
import com.pilldev.zenith.domain.model.ResolvedPoster
import com.pilldev.zenith.domain.model.SourceFetchResult
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.provider.CatalogProvider
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import io.github.reactivecircus.cache4k.Cache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.serialization.json.Json
import me.tatarka.inject.annotations.Inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

@AppScope
open class AnimeRepository
    @Inject
    constructor(
        private val sourceResolver: AnimeSourceResolver,
        private val providerRegistry: ProviderRegistry,
        private val playerSettingsManager: PlayerSettingsManager,
        private val bookmarkDao: ZenithBookmarkDao,
        private val animeCacheDao: ZenithAnimeCacheDao,
        private val animeFtsDao: ZenithAnimeFtsDao,
        private val json: Json,
        private val applicationScope: CoroutineScope,
        private val torrentSearcher: TorrentSearcher,
        private val appDispatchers: AppDispatchers,
        private val cacheManager: InMemoryAnimeCache,
        private val posterResolver: AnimePosterResolver,
    ) : AnimeRepository {
        private val relatedCache: Cache<Pair<String, Int>, List<RelatedAnime>> =
            Cache
                .Builder<Pair<String, Int>, List<RelatedAnime>>()
                .maximumCacheSize(200)
                .expireAfterAccess(1.hours)
                .build()
        private val sourceCache: Cache<String, List<VideoSource>> =
            Cache
                .Builder<String, List<VideoSource>>()
                .maximumCacheSize(200)
                .expireAfterAccess(1.hours)
                .build()

        override val bookmarksFlow: StateFlow<Map<Int, BookmarkItem>> =
            bookmarkDao
                .getAllBookmarks()
                .map { list ->
                    list.mapNotNull { it.toBookmarkItem(json) }.toMap()
                }.stateIn(applicationScope, SharingStarted.Eagerly, emptyMap())

        private fun getOrderedCatalogProviders(): List<CatalogProvider> {
            val selectedId = playerSettingsManager.metadataProvider.value
            val selected = selectedId.takeIf(String::isNotBlank)?.let {
                providerRegistry.getCatalogProvider(ProviderId(it))
            }
            if (selected != null) return listOf(selected)
            val all = providerRegistry.catalogProviders()
            if (all.isEmpty()) {
                co.touchlab.kermit.Logger
                    .withTag("AnimeRepository")
                    .w { "No catalog providers registered in ProviderRegistry (preferred: '$selectedId')" }
            }
            return all
        }

        private fun activeCatalogCacheKey(): String =
            getOrderedCatalogProviders()
                .firstOrNull()
                ?.manifest
                ?.id
                ?.value
                ?: playerSettingsManager.metadataProvider.value.takeIf(String::isNotBlank)
                ?: "default"

        override suspend fun getAnimeDetails(animeId: Int): Anime {
            val catalogs = getOrderedCatalogProviders()
            val activeCatalogId = catalogs
                .firstOrNull()
                ?.manifest
                ?.id
                ?.value
            val cachedResult = cacheManager.getAnimeDetailsForProvider(animeId, activeCatalogId)
            if (cachedResult != null) {
                val (cachedAnime, isStale) = cachedResult
                if (!isStale) {
                    return cachedAnime
                }
                applicationScope.launch(appDispatchers.io) {
                    runCatching {
                        for (catalog in catalogs) {
                            val detailsResult = catalog.getDetails(MediaRef(MediaId(animeId.toString())))
                            if (detailsResult is ProviderResult.Success) {
                                cacheManager.setAnimeDetailsForProvider(
                                    detailsResult.data.toAnime(catalog.manifest.id),
                                    catalog.manifest.id.value,
                                )
                                break
                            }
                        }
                    }.let { }
                }
                return cachedAnime
            }

            var resolvedDetails: Anime? = null
            var resolvedProviderId: String? = null
            for (catalog in catalogs) {
                try {
                    val detailsResult = catalog.getDetails(MediaRef(MediaId(animeId.toString())))
                    when (detailsResult) {
                        is ProviderResult.Success -> {
                            resolvedDetails = detailsResult.data.toAnime(catalog.manifest.id)
                            resolvedProviderId = catalog.manifest.id.value
                            break
                        }
                        is ProviderResult.Failure -> {
                            co.touchlab.kermit.Logger
                                .withTag("AnimeRepository")
                                .w { "Catalog ${catalog.manifest.id.value} getDetails($animeId) returned failure: ${detailsResult.message}" }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    co.touchlab.kermit.Logger
                        .withTag("AnimeRepository")
                        .w(e) { "Catalog ${catalog.manifest.id.value} threw exception in getDetails($animeId)" }
                }
            }

            if (resolvedDetails != null) {
                cacheManager.setAnimeDetailsForProvider(resolvedDetails, resolvedProviderId)
                return resolvedDetails
            }

            co.touchlab.kermit.Logger
                .withTag("AnimeRepository")
                .w { "Failed to fetch details for $animeId from catalogs, checking local cache" }
            val bookmarkAnime = bookmarkDao.getBookmarkById(animeId.toString())?.let {
                runCatching { json.decodeFromString<Anime>(it.animeJson) }.getOrNull()
            }
            if (bookmarkAnime != null) {
                val bookmarkSource = bookmarkAnime.sourceCatalogProviderId()
                if (bookmarkSource == null || activeCatalogId == null || bookmarkSource.equals(activeCatalogId, ignoreCase = true)) {
                    return bookmarkAnime
                }
            }
            return Anime(id = animeId, mediaRef = MediaRef(MediaId(animeId.toString())))
        }

        override suspend fun getRelatedAnimes(animeId: Int): List<RelatedAnime> {
            val catalogs = getOrderedCatalogProviders()
            val activeCatalogId = catalogs
                .firstOrNull()
                ?.manifest
                ?.id
                ?.value ?: "default"
            relatedCache.get(activeCatalogId to animeId)?.let { return it }
            for (catalog in catalogs) {
                try {
                    val result = catalog.getRelated(MediaRef(MediaId(animeId.toString())))
                    when (result) {
                        is ProviderResult.Success -> {
                            val related = result.data
                                .map { item ->
                                    RelatedAnime(
                                        relation = "related",
                                        relationRussian = "Связанное",
                                        anime = item.toAnime(catalog.manifest.id),
                                    )
                                }.filterValidRelated()
                            if (related.isNotEmpty()) {
                                relatedCache.put(catalog.manifest.id.value to animeId, related)
                                return related
                            }
                        }
                        is ProviderResult.Failure -> {
                            co.touchlab.kermit.Logger
                                .withTag("AnimeRepository")
                                .w { "Catalog ${catalog.manifest.id.value} getRelated($animeId) returned failure: ${result.message}" }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    co.touchlab.kermit.Logger
                        .withTag("AnimeRepository")
                        .w(e) { "Catalog ${catalog.manifest.id.value} threw exception in getRelated" }
                }
            }
            return emptyList()
        }

        override suspend fun getHomeData(
            maxRating: String?,
            showHentai: Boolean,
            forceRefresh: Boolean,
        ): HomeDataResult =
            fetchHomeDataDelegate(
                providerRegistry = providerRegistry,
                preferredCatalogId = playerSettingsManager.metadataProvider.value,
                cacheManager = cacheManager,
                forceRefresh = forceRefresh,
            )

        override suspend fun getPopularAnime(
            page: Int,
            limit: Int,
            maxRating: String?,
            showHentai: Boolean,
        ): List<Anime> =
            fetchPopularAnimeDelegate(
                catalogs = getOrderedCatalogProviders(),
                cacheManager = cacheManager,
                page = page,
                limit = limit,
            )

        override suspend fun getMalId(
            animeId: Int,
            name: String,
            russianName: String?,
        ): Int? {
            cacheManager
                .getAnimeDetailsForProvider(animeId, activeCatalogCacheKey())
                ?.first
                ?.malId
                ?.let { return it }
            return runCatching { getAnimeDetails(animeId).malId }.getOrNull()
        }

        override suspend fun getSources(
            animeId: Int,
            animeName: String,
            russianName: String?,
        ): SourceFetchResult {
            val mode = playerSettingsManager.playbackMode.value
            val enabledProviders =
                if (mode == PlaybackMode.STREAMING) {
                    sourceResolver.getEnabledMediaProviders()
                } else {
                    emptyList()
                }
            val activeTrackers =
                if (mode == PlaybackMode.TORRENTS) {
                    playerSettingsManager.activeTorrentSources.value
                } else {
                    emptySet()
                }
            if (mode == PlaybackMode.STREAMING && enabledProviders.isEmpty()) {
                return SourceFetchResult(emptyList(), false)
            }
            if (mode == PlaybackMode.TORRENTS && activeTrackers.isEmpty()) {
                return SourceFetchResult(emptyList(), false)
            }
            val activeSig =
                if (mode == PlaybackMode.STREAMING) {
                    enabledProviders.joinToString(",") { it.manifest.id.value }
                } else {
                    activeTrackers.sorted().joinToString(",")
                }
            val cacheKey = "$animeId:$mode:$activeSig"
            sourceCache.get(cacheKey)?.let {
                return SourceFetchResult(it, false)
            }

            return supervisorScope {
                val results: List<Pair<com.pilldev.zenith.provider.MediaSourceProvider, com.pilldev.zenith.provider.model.ProviderResult<List<com.pilldev.zenith.provider.model.ProviderVideoSource>>?>>
                val torrents: List<TorrentResult>
                var torrentFailure = false

                if (mode == PlaybackMode.STREAMING) {
                    val mediaRef = Anime(id = animeId, name = animeName, russian = russianName).mediaRef

                    val deferredProviders =
                        enabledProviders.map { provider ->
                            async {
                                try {
                                    provider to provider.getSources(mediaRef)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    co.touchlab.kermit.Logger
                                        .withTag("AnimeRepository")
                                        .w(e) { "Failed to fetch sources from ${provider.manifest.id.value}" }
                                    provider to null
                                }
                            }
                        }
                    results = deferredProviders.awaitAll()
                    torrents = emptyList()
                } else {
                    results = emptyList()
                    torrents = try {
                        torrentSearcher.searchAll(animeName, russianName)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        torrentFailure = true
                        co.touchlab.kermit.Logger
                            .withTag("AnimeRepository")
                            .w(e) { "Failed to search torrents for $animeName" }
                        emptyList()
                    }
                }

                val fetchResult = sourceResolver.combineAndMapSources(results, torrents, torrentFailure)
                if (fetchResult.sources.isNotEmpty()) {
                    sourceCache.put(cacheKey, fetchResult.sources)
                }
                fetchResult
            }
        }

        override suspend fun getPoster(
            animeId: Int,
            name: String,
            provider: String,
        ): String? {
            val poster = posterResolver.getPoster(animeId, name, provider)
            if (poster != null) animeCacheDao.insertPosterCache(PosterCacheEntity(animeId.toString(), poster, provider, Clock.System.now().toEpochMilliseconds()))
            return poster
        }

        override suspend fun resolvePoster(
            anime: Anime,
            chain: List<String>,
        ): String? = posterResolver.resolvePosterChain(anime, chain)

        override suspend fun resolvePosterWithProvider(
            anime: Anime,
            chain: List<String>,
        ): ResolvedPoster? = posterResolver.resolvePosterChainWithProvider(anime, chain)

        open suspend fun prefetchPosters(
            animes: List<Anime>,
            provider: String
        ): Unit =
            coroutineScope {
                val existing = animeCacheDao.getAnimeCacheByType(provider).map { it.id }.toSet()
                animes.filterNot { existing.contains(it.id) }.forEach { anime -> launch { getPoster(anime.id, anime.name, provider) } }
            }

        override suspend fun getPopularCache(): List<Anime>? = cacheManager.getCache("popular_${activeCatalogCacheKey()}", 86400000)

        override suspend fun setPopularCache(list: List<Anime>): Unit = cacheManager.setCache("popular_${activeCatalogCacheKey()}", list)

        override suspend fun getSearchCache(query: String): List<Anime>? = cacheManager.getSearchCache("${activeCatalogCacheKey()}|$query")

        override suspend fun setSearchCache(
            query: String,
            list: List<Anime>
        ): Unit = cacheManager.setSearchCache("${activeCatalogCacheKey()}|$query", list)

        override fun preCacheDetails(anime: Anime): Unit = cacheManager.preCacheDetails(anime)

        override suspend fun getTrendingCache(): List<Anime>? = cacheManager.getCache("trending_${activeCatalogCacheKey()}", 3600000)

        override suspend fun getSeasonalCache(): List<Anime>? = cacheManager.getCache("seasonal_${activeCatalogCacheKey()}", 3600000)

        override suspend fun searchAnimes(
            query: String,
            limit: Int,
            page: Int,
            order: String,
            status: String?,
            rating: String?,
            censored: Boolean?,
            genre: String?,
            kind: String?
        ): List<Anime> =
            searchAnimesDelegate(
                catalogs = getOrderedCatalogProviders(),
                activeCatalogId = activeCatalogCacheKey(),
                cacheManager = cacheManager,
                animeFtsDao = animeFtsDao,
                applicationScope = applicationScope,
                appDispatchers = appDispatchers,
                query = query,
                limit = limit,
                page = page,
                filters = buildMap {
                    if (order.isNotBlank()) {
                        put("order", order)
                        put("sort", order)
                    }
                    if (!status.isNullOrBlank()) put("status", status)
                    if (!rating.isNullOrBlank()) {
                        put("rating", rating)
                        put("maxRating", rating)
                    }
                    if (censored != null) {
                        put("censored", censored.toString())
                        put("allowAdult", (!censored).toString())
                    }
                    if (!genre.isNullOrBlank()) put("genre", genre)
                    if (!kind.isNullOrBlank()) {
                        put("kind", kind)
                        put("format", kind)
                    }
                },
            )

        override suspend fun getCatalogFilters(): List<com.pilldev.zenith.provider.model.FilterGroup> {
            val catalog = getOrderedCatalogProviders().firstOrNull() ?: return emptyList()
            return when (val result = catalog.getFilters()) {
                is com.pilldev.zenith.provider.model.ProviderResult.Success -> result.data
                is com.pilldev.zenith.provider.model.ProviderResult.Failure -> emptyList()
            }
        }

        override suspend fun getCatalogContentPolicy(): com.pilldev.zenith.provider.model.CatalogContentPolicy {
            val catalog = getOrderedCatalogProviders().firstOrNull()
                ?: return com.pilldev.zenith.provider.model
                    .CatalogContentPolicy()
            return when (val result = catalog.getContentPolicy()) {
                is com.pilldev.zenith.provider.model.ProviderResult.Success -> result.data
                is com.pilldev.zenith.provider.model.ProviderResult.Failure ->
                    com.pilldev.zenith.provider.model
                        .CatalogContentPolicy()
            }
        }

        open fun clearCache() {
            val activeCatalogId = activeCatalogCacheKey()
            sourceCache.invalidateAll()
            relatedCache.invalidateAll()
            cacheManager.clearMemoryCache()
            applicationScope.launch(appDispatchers.io) {
                animeCacheDao.clearAnimeCacheByType("details")
                animeCacheDao.clearAnimeCacheByType("details_$activeCatalogId")
            }
        }
    }
