package com.pilldev.zenith.feature.search.store
import com.arkivanov.mvikotlin.core.store.Store
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.feature.search.SearchFilters
import com.pilldev.zenith.provider.model.CatalogContentPolicy
import com.pilldev.zenith.provider.model.FilterGroup
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

public interface SearchStore : Store<SearchStore.Intent, SearchStore.State, SearchStore.Label> {
    public sealed interface Intent {
        public data class Search(
            val query: String,
        ) : Intent

        public data class ToggleGenre(
            val genreId: Int,
        ) : Intent

        public data class SetRating(
            val rating: String?,
        ) : Intent

        public data class SetKind(
            val kind: String?,
        ) : Intent

        public data class SetStatus(
            val status: String?,
        ) : Intent

        public data class SetOrder(
            val order: String,
        ) : Intent

        public object ResetFilters : Intent
    }

    public data class State(
        val searchResults: ImmutableList<Anime> = persistentListOf(),
        val resolvedPosters: ImmutableMap<Int, String> = persistentMapOf(),
        val isLoading: Boolean = false,
        val filters: SearchFilters = SearchFilters(),
        val query: String = "",
        val maxRating: String = "r_plus",
        val showHentai: Boolean = false,
        val catalogFilters: ImmutableList<FilterGroup> = persistentListOf(),
        val catalogContentPolicy: CatalogContentPolicy = CatalogContentPolicy(),
        val isCatalogMissing: Boolean = false,
        val hasSearched: Boolean = false,
        val error: String? = null,
    ) {
        public val isInitial: Boolean
            get() = !isLoading && !hasSearched && error == null && searchResults.isEmpty() && !isCatalogMissing
    }

    public sealed interface Label
}
