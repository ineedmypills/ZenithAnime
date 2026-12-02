package com.pilldev.zenith.feature.details.store

import com.arkivanov.mvikotlin.core.store.Store
import com.pilldev.zenith.domain.model.Manga

public interface MangaStore : Store<MangaStore.Intent, MangaStore.State, MangaStore.Label> {
    public sealed interface Intent {
        public data object Refresh : Intent
    }

    public data class State(
        val manga: Manga? = null,
        val isLoading: Boolean = false,
        val error: String? = null,
    )

    public sealed interface Label
}
