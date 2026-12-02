package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.provider.model.MediaId
import kotlinx.coroutines.flow.Flow

public interface BookmarkRepository {
    public fun observeBookmarks(): Flow<List<BookmarkItem>>

    public suspend fun getBookmarks(): List<BookmarkItem>

    public suspend fun getBookmark(mediaId: MediaId): BookmarkItem?

    public suspend fun updateBookmark(
        anime: Anime,
        status: String?,
    )
}
