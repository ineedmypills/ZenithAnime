package com.pilldev.zenith.domain.usecase.anime

import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.model.HomeDataResult
import com.pilldev.zenith.domain.model.RelatedAnime
import com.pilldev.zenith.domain.model.SourceFetchResult
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AppDispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GetAnimeDetailsUseCaseTest {
    private fun createDispatchers(dispatcher: kotlinx.coroutines.test.TestDispatcher): AppDispatchers =
        object : AppDispatchers {
            override val main = dispatcher
            override val io = dispatcher
            override val default = dispatcher
            override val unconfined = dispatcher
        }

    private val canonicalAnime =
        Anime(
            id = 54856,
            name = "Horimiya: Piece",
            russian = "Хоримия: Кусочек",
        )

    private fun createRepository(
        detailsResult: Anime = canonicalAnime,
        posterResult: String? = "https://cdn.example.com/poster.jpg",
        relatedResult: List<RelatedAnime> =
            listOf(RelatedAnime(relation = "Adaptation", relationRussian = "Адаптация", anime = canonicalAnime)),
        shouldThrow: Boolean = false,
    ) = object : AnimeRepository {
        override val bookmarksFlow: StateFlow<Map<Int, BookmarkItem>> = MutableStateFlow(emptyMap())

        override suspend fun getHomeData(
            maxRating: String?,
            showHentai: Boolean,
            forceRefresh: Boolean,
        ): HomeDataResult = HomeDataResult(trending = listOf(canonicalAnime), seasonal = listOf(canonicalAnime))

        override suspend fun getAnimeDetails(animeId: Int): Anime {
            if (shouldThrow) error("API connection failed")
            return detailsResult
        }

        override suspend fun getSources(
            animeId: Int,
            animeName: String,
            russianName: String?,
        ): SourceFetchResult = SourceFetchResult(sources = emptyList(), hasFailures = false)

        override suspend fun getPoster(
            animeId: Int,
            name: String,
            provider: String,
        ): String? = posterResult

        override suspend fun resolvePoster(
            anime: Anime,
            chain: List<String>,
        ): String? =
            if (chain.contains("Catalog")) {
                anime.displayPoster
            } else if (chain.isNotEmpty()) {
                posterResult
            } else {
                null
            }

        override suspend fun getRelatedAnimes(animeId: Int): List<RelatedAnime> = relatedResult

        override suspend fun getPopularAnime(
            page: Int,
            limit: Int,
            maxRating: String?,
            showHentai: Boolean,
        ): List<Anime> = listOf(canonicalAnime)

        override suspend fun getMalId(
            animeId: Int,
            name: String,
            russianName: String?,
        ): Int? = 54856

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
        ): List<Anime> = listOf(canonicalAnime)

        override suspend fun getPopularCache(): List<Anime>? = null

        override suspend fun setPopularCache(list: List<Anime>) {}

        override suspend fun getSearchCache(query: String): List<Anime>? = null

        override suspend fun setSearchCache(
            query: String,
            list: List<Anime>,
        ) {}

        override fun preCacheDetails(anime: Anime) {}

        override suspend fun getTrendingCache(): List<Anime>? = null

        override suspend fun getSeasonalCache(): List<Anime>? = null
    }

    @Test
    fun getAnimeDetailsUseCase_catalogProvider_emitsDetailsAndRelated() =
        runTest {
            val appDispatchers = createDispatchers(UnconfinedTestDispatcher(testScheduler))
            val repository = createRepository()
            val useCase = GetAnimeFullDetailsUseCase(repository, appDispatchers)
            val results = useCase(54856, "Catalog").toList()

            assertTrue(results.isNotEmpty())
            val firstResult = results.first() as FullDetailsResult.Details
            assertEquals(54856, firstResult.anime.id)
            assertEquals("Хоримия: Кусочек", firstResult.anime.russian)

            val mainPoster = results.filterIsInstance<FullDetailsResult.MainPoster>().firstOrNull()
            assertNull(mainPoster?.url)
        }

    @Test
    fun getAnimeDetailsUseCase_nonCatalogProvider_emitsMainPosterAndRelatedPosters() =
        runTest {
            val appDispatchers = createDispatchers(UnconfinedTestDispatcher(testScheduler))
            val repository = createRepository(posterResult = "https://cdn.example.com/poster.jpg")
            val useCase = GetAnimeFullDetailsUseCase(repository, appDispatchers)
            val results = useCase(54856, "ProviderA").toList()

            val mainPoster = results.filterIsInstance<FullDetailsResult.MainPoster>().first()
            assertEquals("https://cdn.example.com/poster.jpg", mainPoster.url)

            val relatedPosters = results.filterIsInstance<FullDetailsResult.RelatedPosters>().first()
            assertEquals("https://cdn.example.com/poster.jpg", relatedPosters.posters[54856])
        }

    @Test
    fun getAnimeDetailsUseCase_repositoryError_emitsErrorResult() =
        runTest {
            val appDispatchers = createDispatchers(UnconfinedTestDispatcher(testScheduler))
            val repository = createRepository(shouldThrow = true)
            val useCase = GetAnimeFullDetailsUseCase(repository, appDispatchers)
            val results = useCase(54856, "Catalog").toList()

            assertTrue(results.any { it is FullDetailsResult.Error })
            val error = results.filterIsInstance<FullDetailsResult.Error>().first()
            assertEquals("API connection failed", error.message)
        }

    @Test
    fun getAnimeDetailsUseCase_allThreeCanonicalAnime_resolvesSuccessfully() =
        runTest {
            val appDispatchers = createDispatchers(UnconfinedTestDispatcher(testScheduler))
            for (anime in com.pilldev.zenith.domain.model.CanonicalAnimeFixtures.ALL) {
                val repository = createRepository(detailsResult = anime)
                val useCase = GetAnimeFullDetailsUseCase(repository, appDispatchers)
                val results = useCase(anime.id, "Catalog").toList()

                assertTrue(results.isNotEmpty())
                val firstResult = results.first() as FullDetailsResult.Details
                assertEquals(anime.id, firstResult.anime.id)
                assertEquals(anime.russian, firstResult.anime.russian)
                assertEquals(anime.name, firstResult.anime.name)
            }
        }
}
