package com.pilldev.zenith.feature.search.ui

import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.feature.search.store.SearchStore
import com.pilldev.zenith.ui.layout.ZenithWidthSizeClass
import kotlinx.collections.immutable.persistentListOf
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchUiStateTest {
    @Test
    fun resolveSearchDisplayMode_distinguishesInitialErrorEmptyAndResults() {
        assertEquals(
            SearchDisplayMode.INITIAL,
            resolveSearchDisplayMode(SearchStore.State()),
        )
        assertEquals(
            SearchDisplayMode.CATALOG_MISSING,
            resolveSearchDisplayMode(SearchStore.State(isCatalogMissing = true)),
        )
        assertEquals(
            SearchDisplayMode.LOADING,
            resolveSearchDisplayMode(SearchStore.State(isLoading = true)),
        )
        assertEquals(
            SearchDisplayMode.ERROR,
            resolveSearchDisplayMode(SearchStore.State(error = "Network timeout", hasSearched = true)),
        )
        assertEquals(
            SearchDisplayMode.EMPTY,
            resolveSearchDisplayMode(SearchStore.State(hasSearched = true, query = "nonexistent")),
        )
        assertEquals(
            SearchDisplayMode.RESULTS,
            resolveSearchDisplayMode(
                SearchStore.State(
                    hasSearched = true,
                    searchResults = persistentListOf(CanonicalAnimeFixtures.HORIMIYA),
                ),
            ),
        )
        assertEquals(
            SearchDisplayMode.RESULTS,
            resolveSearchDisplayMode(
                SearchStore.State(
                    isLoading = true,
                    error = "Partial failure",
                    hasSearched = true,
                    searchResults = persistentListOf(CanonicalAnimeFixtures.HORIMIYA),
                ),
            ),
        )
    }

    @Test
    fun searchGridMinSize_adaptsByWidthSizeClass() {
        assertEquals(340.dp, searchGridMinSize(ZenithWidthSizeClass.Compact))
        assertEquals(300.dp, searchGridMinSize(ZenithWidthSizeClass.Medium))
        assertEquals(360.dp, searchGridMinSize(ZenithWidthSizeClass.Expanded))
        assertEquals(360.dp, searchGridMinSize(ZenithWidthSizeClass.Large))
    }
}
