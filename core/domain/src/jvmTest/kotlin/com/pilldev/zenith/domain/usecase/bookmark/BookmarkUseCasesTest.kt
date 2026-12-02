package com.pilldev.zenith.domain.usecase.bookmark

import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.repository.BookmarkRepository
import com.pilldev.zenith.provider.model.MediaId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookmarkUseCasesTest {
    private val canonicalAnime =
        Anime(
            id = 54856,
            name = "Horimiya: Piece",
            russian = "Хоримия: Кусочек",
        )

    private class FakeBookmarkRepository : BookmarkRepository {
        private val storage = mutableMapOf<MediaId, BookmarkItem>()
        private val flow = kotlinx.coroutines.flow.MutableSharedFlow<List<BookmarkItem>>(replay = 1)

        override fun observeBookmarks(): kotlinx.coroutines.flow.Flow<List<BookmarkItem>> {
            flow.tryEmit(storage.values.toList())
            return flow
        }

        override suspend fun getBookmarks(): List<BookmarkItem> = storage.values.toList()

        override suspend fun getBookmark(mediaId: MediaId): BookmarkItem? = storage[mediaId]

        override suspend fun updateBookmark(
            anime: Anime,
            status: String?,
        ) {
            if (status == null) {
                storage.remove(anime.mediaId)
            } else {
                storage[anime.mediaId] = BookmarkItem(anime = anime, status = status)
            }
            flow.tryEmit(storage.values.toList())
        }
    }

    private val fakeBookmarkRepository: BookmarkRepository = FakeBookmarkRepository()

    @Test
    fun observeBookmarks_emitsUpdatedList() =
        runTest {
            fakeBookmarkRepository.updateBookmark(canonicalAnime, "planned")
            val bookmarks = fakeBookmarkRepository.observeBookmarks()
            val latest = bookmarks.first()

            assertEquals(1, latest.size)
            assertEquals("planned", latest.first().status)
        }

    @Test
    fun addAndFetchBookmark_returnsCanonicalHorimiyaBookmark() =
        runTest {
            fakeBookmarkRepository.updateBookmark(canonicalAnime, "watching")

            val bookmarks = fakeBookmarkRepository.getBookmarks()
            assertEquals(1, bookmarks.size)
            assertEquals(54856, bookmarks.first().anime.id)
            assertEquals("Horimiya: Piece", bookmarks.first().anime.name)
            assertEquals("Хоримия: Кусочек", bookmarks.first().anime.russian)
            assertEquals("watching", bookmarks.first().status)
        }

    @Test
    fun getBookmarkStatus_singleItemLookup_returnsCorrectStatus() =
        runTest {
            fakeBookmarkRepository.updateBookmark(canonicalAnime, "completed")

            val found = fakeBookmarkRepository.getBookmark(canonicalAnime.mediaId)
            assertNotNull(found)
            assertEquals("completed", found?.status)

            val notFound = fakeBookmarkRepository.getBookmark(MediaId("999"))
            assertNull(notFound)
        }

    @Test
    fun updateBookmarkStatus_modifiesExistingBookmark() =
        runTest {
            fakeBookmarkRepository.updateBookmark(canonicalAnime, "watching")
            fakeBookmarkRepository.updateBookmark(canonicalAnime, "completed")

            val bookmarks = fakeBookmarkRepository.getBookmarks()
            assertEquals(1, bookmarks.size)
            assertEquals("completed", bookmarks.first().status)
        }

    @Test
    fun removeBookmark_deletesBookmarkFromRepository() =
        runTest {
            fakeBookmarkRepository.updateBookmark(canonicalAnime, "planned")
            val initialBookmarks = fakeBookmarkRepository.getBookmarks()
            assertEquals(1, initialBookmarks.size)

            fakeBookmarkRepository.updateBookmark(canonicalAnime, null)
            val finalBookmarks = fakeBookmarkRepository.getBookmarks()
            assertTrue(finalBookmarks.isEmpty())
        }
}
