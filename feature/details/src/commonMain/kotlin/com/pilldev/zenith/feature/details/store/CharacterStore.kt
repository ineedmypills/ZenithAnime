package com.pilldev.zenith.feature.details.store

import com.arkivanov.mvikotlin.core.store.Store
import com.pilldev.zenith.domain.model.Character

public interface CharacterStore : Store<CharacterStore.Intent, CharacterStore.State, CharacterStore.Label> {
    public sealed interface Intent {
        public data object Refresh : Intent
    }

    public data class State(
        val character: Character? = null,
        val isLoading: Boolean = false,
        val error: String? = null,
    )

    public sealed interface Label
}
