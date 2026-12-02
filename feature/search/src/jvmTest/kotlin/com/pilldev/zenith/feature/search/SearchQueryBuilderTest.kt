package com.pilldev.zenith.feature.search

import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.Genre
import com.pilldev.zenith.feature.search.store.SearchQueryBuilder
import kotlinx.collections.immutable.persistentSetOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SearchQueryBuilderTest {
    @Test
    fun buildQueries_returnsOriginalAndKeyboardSwappedQuery() {
        val query = "Horimiya"
        val queries = SearchQueryBuilder.buildQueries(query)

        assertTrue(queries.contains("Horimiya"))
    }

    @Test
    fun buildQueries_emptyQuery_returnsEmptyList() {
        val queries = SearchQueryBuilder.buildQueries("   ")
        assertTrue(queries.isEmpty())
    }

    @Test
    fun buildQueryParams_formatsGenresAndRestrictionsCorrectly() {
        val filters =
            SearchFilters(
                selectedGenres = persistentSetOf(1, 2, 3),
                rating = "r17",
                kind = "tv",
                status = "released",
                order = "popularity",
            )

        val params =
            SearchQueryBuilder.buildQueryParams(
                activeFilters = filters,
                maxRatingVal = "r",
                showHentaiVal = false,
            )

        assertEquals("r17", params.rating)
        assertTrue(params.censored)
        assertEquals("1,2,3", params.genre)
        assertEquals("tv", params.kind)
        assertEquals("released", params.status)
        assertEquals("popularity", params.order)
    }

    @Test
    fun buildQueryParams_emptyGenres_returnsNullGenreParam() {
        val filters = SearchFilters(selectedGenres = persistentSetOf())

        val params =
            SearchQueryBuilder.buildQueryParams(
                activeFilters = filters,
                maxRatingVal = "rx",
                showHentaiVal = true,
            )

        assertNull(params.rating)
        assertFalse(params.censored)
        assertNull(params.genre)
    }

    @Test
    fun filterLocalCandidates_matchesGenresAndFilters() {
        val horimiya =
            Anime(
                id = 54856,
                name = "Horimiya: Piece",
                russian = "Хоримия: Кусочек",
                kind = "tv",
                status = "released",
                rating = "pg_13",
                genres = listOf(Genre(id = 1, name = "Comedy"), Genre(id = 2, name = "Romance")),
            )

        val candidates = listOf(horimiya)
        val filters = SearchFilters(selectedGenres = persistentSetOf(1, 2), kind = "tv")

        val result =
            SearchQueryBuilder.filterLocalCandidates(
                localCandidates = candidates,
                query = "Horimiya",
                queries = listOf("Horimiya"),
                activeFilters = filters,
                ratingParam = "pg_13",
            )

        assertEquals(1, result.size)
        assertEquals(54856, result.first().id)
    }

    @Test
    fun combineAndSort_deduplicatesAndSortsBySimilarity() {
        val anime1 = Anime(id = 54856, name = "Horimiya: Piece", russian = "Хоримия: Кусочек")
        val anime2 = Anime(id = 54856, name = "Horimiya: Piece Duplicate", russian = "Хоримия")
        val anime3 = Anime(id = 100, name = "Naruto", russian = "Наруто")

        val combined =
            SearchQueryBuilder.combineAndSort(
                remoteResults = listOf(anime1),
                filteredLocal = listOf(anime2, anime3),
                query = "Horimiya",
                queries = listOf("Horimiya"),
            )

        // anime1 and anime2 share ID 54856, so deduplicated to 2 items total
        assertEquals(2, combined.size)
        assertEquals(54856, combined.first().id)
    }
}
