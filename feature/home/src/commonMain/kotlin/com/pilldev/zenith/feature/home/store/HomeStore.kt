package com.pilldev.zenith.feature.home.store

import com.arkivanov.mvikotlin.core.store.Store
import com.pilldev.zenith.domain.model.Anime
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

public interface HomeStore : Store<HomeStore.Intent, HomeStore.State, HomeStore.Label> {
    public sealed class Intent {
        public object LoadInitialData : Intent()

        public object LoadMore : Intent()

        public data class UpdateHeroColor(
            val posterUrl: String,
            val color: Long,
        ) : Intent()
    }

    public data class State(
        val heroAnime: Anime? = null,
        val seasonalAnime: ImmutableList<Anime> = persistentListOf(),
        val trendingAnime: ImmutableList<Anime> = persistentListOf(),
        val resolvedPosters: ImmutableMap<Int, String> = persistentMapOf(),
        val isLoading: Boolean = false,
        val isLoadingMore: Boolean = false,
        val currentPage: Int = 1,
        val canLoadMore: Boolean = true,
        val error: String? = null,
        val heroColor: Long? = null,
        val isCatalogMissing: Boolean = false,
    ) {
        val alPosters: ImmutableMap<Int, String> get() = resolvedPosters
    }

    public sealed class Label {
        public data class NavigateToDetails(
            val animeId: Int,
        ) : Label()
    }
}
