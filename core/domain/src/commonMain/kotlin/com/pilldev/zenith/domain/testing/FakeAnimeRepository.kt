package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.model.HomeDataResult
import com.pilldev.zenith.domain.model.RelatedAnime
import com.pilldev.zenith.domain.model.ResolvedPoster
import com.pilldev.zenith.domain.model.SourceFetchResult
import com.pilldev.zenith.domain.repository.AnimeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeAnimeRepository(
    initialAnimes: List<Anime> = CanonicalAnimeFixtures.ALL,
) : AnimeRepository {
    private val animes = initialAnimes.associateBy { it.id }.toMutableMap()
    private val _bookmarksFlow = MutableStateFlow<Map<Int, BookmarkItem>>(emptyMap())
    override val bookmarksFlow: StateFlow<Map<Int, BookmarkItem>> = _bookmarksFlow.asStateFlow()

    public var searchResults: List<Anime> = initialAnimes
    public var relatedAnimes: Map<Int, List<RelatedAnime>> = emptyMap()
    public var getAnimeDetailsHandler: (suspend (animeId: Int) -> Anime)? = null

    override suspend fun getAnimeDetails(animeId: Int): Anime = getAnimeDetailsHandler?.invoke(animeId) ?: (animes[animeId] ?: Anime(id = animeId, name = "Anime $animeId"))

    public var sourcesResult: SourceFetchResult? = null
    public var sourcesHandler: (suspend (animeId: Int, animeName: String, russianName: String?) -> SourceFetchResult)? = null

    override suspend fun getSources(
        animeId: Int,
        animeName: String,
        russianName: String?,
    ): SourceFetchResult = sourcesResult ?: sourcesHandler?.invoke(animeId, animeName, russianName) ?: SourceFetchResult(sources = emptyList(), hasFailures = false)

    override suspend fun getPoster(
        animeId: Int,
        name: String,
        provider: String
    ): String? = animes[animeId]?.displayPoster

    public var providerPosters: MutableMap<String, String> = mutableMapOf()

    override suspend fun resolvePoster(
        anime: Anime,
        chain: List<String>,
    ): String? = resolvePosterWithProvider(anime, chain)?.url

    override suspend fun resolvePosterWithProvider(
        anime: Anime,
        chain: List<String>,
    ): ResolvedPoster? {
        for (provider in chain) {
            val key = "${anime.id}|$provider"
            val custom = providerPosters[key] ?: providerPosters[provider]
            if (custom != null) {
                return ResolvedPoster(url = custom, provider = provider)
            }
            if (provider.equals("Catalog", ignoreCase = true)) {
                val poster = anime.displayPoster ?: animes[anime.id]?.displayPoster
                if (poster != null) {
                    return ResolvedPoster(url = poster, provider = "Catalog")
                }
            }
        }
        return null
    }

    override suspend fun getRelatedAnimes(animeId: Int): List<RelatedAnime> = relatedAnimes[animeId] ?: emptyList()

    override suspend fun getHomeData(
        maxRating: String?,
        showHentai: Boolean,
        forceRefresh: Boolean,
    ): HomeDataResult =
        HomeDataResult(
            trending = animes.values.toList(),
            seasonal = animes.values.toList(),
        )

    override suspend fun getPopularAnime(
        page: Int,
        limit: Int,
        maxRating: String?,
        showHentai: Boolean,
    ): List<Anime> = animes.values.toList().take(limit)

    public var getMalIdHandler: (suspend (animeId: Int, name: String, russianName: String?) -> Int?)? = null

    override suspend fun getMalId(
        animeId: Int,
        name: String,
        russianName: String?
    ): Int? = getMalIdHandler?.invoke(animeId, name, russianName) ?: animeId

    public var searchAnimesHandler: (suspend (query: String, limit: Int) -> List<Anime>)? = null

    override suspend fun searchAnimes(
        query: String,
        limit: Int,
        page: Int,
        order: String,
        status: String?,
        rating: String?,
        censored: Boolean?,
        genre: String?,
        kind: String?,
    ): List<Anime> {
        val handler = searchAnimesHandler
        if (handler != null) {
            return handler(query, limit)
        }
        return searchResults
    }

    override suspend fun getPopularCache(): List<Anime>? = null

    override suspend fun setPopularCache(list: List<Anime>) {}

    override suspend fun getSearchCache(query: String): List<Anime>? = null

    override suspend fun setSearchCache(
        query: String,
        list: List<Anime>
    ) {}

    override fun preCacheDetails(anime: Anime) {}

    override suspend fun getTrendingCache(): List<Anime>? = null

    override suspend fun getSeasonalCache(): List<Anime>? = null
}
