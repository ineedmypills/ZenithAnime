package com.pilldev.zenith.feature.search.store

import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.AnimeTitleMatcher
import com.pilldev.zenith.feature.search.SearchFilters
import com.pilldev.zenith.feature.search.domain.KeyboardLayoutTranslator

public object SearchQueryBuilder {
    public fun buildQueries(query: String): List<String> {
        val queries = mutableListOf<String>()
        if (query.isNotBlank()) {
            queries.add(query)
            val swapped = KeyboardLayoutTranslator.translate(query)
            if (swapped != query) {
                queries.add(swapped)
            }
        }
        return queries
    }

    public fun buildQueryParams(
        activeFilters: SearchFilters,
        maxRatingVal: String,
        showHentaiVal: Boolean,
    ): QueryParams {
        val ratingParam = activeFilters.rating ?: if (maxRatingVal.isBlank() || maxRatingVal == "rx" || maxRatingVal == "r_plus") {
            null
        } else {
            val allowedRatings = mutableListOf<String>()
            val allRatings = listOf("g", "pg", "pg_13", "r", "r_plus", "rx")
            for (r in allRatings) {
                allowedRatings.add(r)
                if (r == maxRatingVal) break
            }
            allowedRatings.joinToString(",")
        }
        val censoredParam = !showHentaiVal
        val genreParam =
            if (activeFilters.selectedGenres.isNotEmpty()) {
                activeFilters.selectedGenres.joinToString(
                    ",",
                )
            } else {
                null
            }
        return QueryParams(
            rating = ratingParam,
            censored = censoredParam,
            genre = genreParam,
            kind = activeFilters.kind,
            status = activeFilters.status,
            order = activeFilters.order,
        )
    }

    public fun filterLocalCandidates(
        localCandidates: List<Anime>,
        query: String,
        queries: List<String>,
        activeFilters: SearchFilters,
        ratingParam: String?,
    ): List<Anime> {
        return if (query.isNotBlank()) {
            localCandidates.filter { anime ->
                if (activeFilters.selectedGenres.isNotEmpty()) {
                    val animeGenreIds = anime.genres?.map { it.id }?.toSet() ?: emptySet()
                    if (!animeGenreIds.containsAll(activeFilters.selectedGenres)) return@filter false
                }
                if (activeFilters.kind != null && anime.kind != activeFilters.kind) return@filter false
                if (activeFilters.status != null && anime.status != activeFilters.status) return@filter false
                if (activeFilters.rating != null && anime.rating != activeFilters.rating) return@filter false

                val score = AnimeTitleMatcher.getSimilarityScore(anime, queries)
                score >= 0.4
            }
        } else {
            emptyList()
        }
    }

    public fun combineAndSort(
        remoteResults: List<Anime>,
        filteredLocal: List<Anime>,
        query: String,
        queries: List<String>,
    ): List<Anime> {
        val combinedList = (remoteResults + filteredLocal).distinctBy { it.id }
        return if (query.isNotBlank() && queries.isNotEmpty()) {
            combinedList.sortedByDescending { AnimeTitleMatcher.getSimilarityScore(it, queries) }
        } else {
            combinedList
        }
    }

    public data class QueryParams(
        val rating: String?,
        val censored: Boolean,
        val genre: String?,
        val kind: String?,
        val status: String?,
        val order: String?,
    )
}
