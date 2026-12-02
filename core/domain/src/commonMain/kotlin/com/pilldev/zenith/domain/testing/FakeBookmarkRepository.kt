package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.repository.BookmarkRepository
import com.pilldev.zenith.provider.model.MediaId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

public class FakeBookmarkRepository(
    initialBookmarks: List<BookmarkItem> = emptyList(),
) : BookmarkRepository {
    private val _bookmarks = MutableStateFlow(initialBookmarks.associateBy { it.anime.mediaId })

    public var shouldThrowOnGet: Throwable? = null
    public var shouldThrowOnUpdate: Throwable? = null
    public var onUpdateBookmark: ((Anime, String?) -> Unit)? = null

    override fun observeBookmarks(): Flow<List<BookmarkItem>> = _bookmarks.map { it.values.toList() }

    override suspend fun getBookmarks(): List<BookmarkItem> {
        shouldThrowOnGet?.let { throw it }
        return _bookmarks.value.values.toList()
    }

    override suspend fun getBookmark(mediaId: MediaId): BookmarkItem? = _bookmarks.value[mediaId]

    override suspend fun updateBookmark(
        anime: Anime,
        status: String?,
    ) {
        shouldThrowOnUpdate?.let { throw it }
        onUpdateBookmark?.invoke(anime, status)
        val current = _bookmarks.value.toMutableMap()
        if (status == null) {
            current.remove(anime.mediaId)
        } else {
            current[anime.mediaId] = BookmarkItem(anime = anime, status = status, updatedAt = 1700000000000L)
        }
        _bookmarks.value = current
    }
}
