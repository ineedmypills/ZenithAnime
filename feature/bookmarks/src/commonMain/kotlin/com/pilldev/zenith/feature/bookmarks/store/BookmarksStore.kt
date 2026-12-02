package com.pilldev.zenith.feature.bookmarks.store

import com.arkivanov.mvikotlin.core.store.Store
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkItem
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

public interface BookmarksStore : Store<BookmarksStore.Intent, BookmarksStore.State, BookmarksStore.Label> {
    public sealed interface Intent {
        public object LoadBookmarks : Intent

        public data class UpdateBookmarkStatus(
            val anime: Anime,
            val status: String?,
        ) : Intent

        public data class FilterByStatus(
            val status: String,
        ) : Intent

        public object SyncToOnline : Intent

        public data class ToggleBookmark(
            val anime: Anime,
        ) : Intent
    }

    public data class State(
        val bookmarks: ImmutableList<BookmarkItem> = persistentListOf(),
        val isLoading: Boolean = false,
        val isUserLoggedIn: Boolean = false,
        val selectedStatus: String = "all",
        val error: String? = null,
        val resolvedPosters: ImmutableMap<Int, String> = persistentMapOf(),
    )

    public sealed interface Label {
        public data class ShowMessage(
            val message: String,
        ) : Label
    }
}
