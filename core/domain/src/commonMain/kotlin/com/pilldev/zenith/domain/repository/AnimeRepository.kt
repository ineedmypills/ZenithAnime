package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.HomeDataResult
import com.pilldev.zenith.domain.model.RelatedAnime
import com.pilldev.zenith.domain.model.ResolvedPoster
import com.pilldev.zenith.provider.model.CatalogContentPolicy
import com.pilldev.zenith.provider.model.FilterGroup

public interface AnimeRepository {
    public val bookmarksFlow: kotlinx.coroutines.flow.StateFlow<Map<Int, com.pilldev.zenith.domain.model.BookmarkItem>>

    public suspend fun getAnimeDetails(animeId: Int): Anime

    public suspend fun getSources(
        animeId: Int,
        animeName: String,
        russianName: String?,
    ): com.pilldev.zenith.domain.model.SourceFetchResult

    public suspend fun getPoster(
        animeId: Int,
        name: String,
        provider: String,
    ): String?

    public suspend fun resolvePoster(
        anime: Anime,
        chain: List<String>,
    ): String?

    public suspend fun resolvePosterWithProvider(
        anime: Anime,
        chain: List<String>,
    ): ResolvedPoster? =
        resolvePoster(anime, chain)?.let {
            ResolvedPoster(url = it, provider = chain.firstOrNull() ?: "Catalog")
        }

    public suspend fun getRelatedAnimes(animeId: Int): List<RelatedAnime>

    public suspend fun getHomeData(
        maxRating: String?,
        showHentai: Boolean,
        forceRefresh: Boolean = false,
    ): HomeDataResult

    public suspend fun getPopularAnime(
        page: Int,
        limit: Int = 20,
        maxRating: String?,
        showHentai: Boolean,
    ): List<Anime>

    public suspend fun getMalId(
        animeId: Int,
        name: String,
        russianName: String?,
    ): Int?

    public suspend fun searchAnimes(
        query: String,
        limit: Int = 50,
        page: Int = 1,
        order: String = "popularity",
        status: String? = null,
        rating: String? = null,
        censored: Boolean? = null,
        genre: String? = null,
        kind: String? = null,
    ): List<Anime>

    public suspend fun getPopularCache(): List<Anime>?

    public suspend fun setPopularCache(list: List<Anime>)

    public suspend fun getSearchCache(query: String): List<Anime>?

    public suspend fun setSearchCache(
        query: String,
        list: List<Anime>,
    )

    public fun preCacheDetails(anime: Anime)

    public suspend fun getTrendingCache(): List<Anime>?

    public suspend fun getSeasonalCache(): List<Anime>?

    public suspend fun getCatalogFilters(): List<FilterGroup> = emptyList()

    public suspend fun getCatalogContentPolicy(): CatalogContentPolicy = CatalogContentPolicy()
}
