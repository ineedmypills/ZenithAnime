package com.pilldev.zenith.feature.settings.store

import com.arkivanov.mvikotlin.core.store.Store
import com.pilldev.zenith.domain.model.StorageAnimeItem
import com.pilldev.zenith.domain.model.StorageStats
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

interface MemoryManagementStore : Store<MemoryManagementStore.Intent, MemoryManagementStore.State, MemoryManagementStore.Label> {
    sealed interface Intent {
        data object LoadStats : Intent

        data object ClearCoilCache : Intent

        data object ClearMetadataCache : Intent

        data class DeleteAnime(
            val animeId: Int,
        ) : Intent

        /**
         * Intent to delete specific voiceover version.
         *
         * @property animeId Anime ID.
         * @property voiceoverName Name of voiceover.
         * @property quality Video quality.
         */
        data class DeleteVoiceover(
            val animeId: Int,
            val voiceoverName: String,
            val quality: String,
        ) : Intent
    }

    data class State(
        val stats: StorageStats? = null,
        val downloadedAnimes: ImmutableList<StorageAnimeItem> = persistentListOf(),
        val isLoading: Boolean = false,
        val error: String? = null,
    )

    sealed interface Label {
        data class ShowMessage(
            val message: String,
        ) : Label
    }
}
