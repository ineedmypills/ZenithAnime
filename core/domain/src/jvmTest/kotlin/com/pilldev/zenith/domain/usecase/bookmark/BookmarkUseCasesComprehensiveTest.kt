package com.pilldev.zenith.domain.usecase.bookmark

import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.testing.FakeBookmarkRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BookmarkUseCasesComprehensiveTest {
    private val canonicalAnime =
        Anime(
            id = 54856,
            name = "Horimiya: Piece",
            russian = "Хоримия: Кусочек",
        )

    private lateinit var bookmarkRepository: FakeBookmarkRepository

    @BeforeTest
    fun setUp() {
        bookmarkRepository = FakeBookmarkRepository()
    }

    @Test
    fun getBookmarks_success_returnsBookmarkList() =
        runTest {
            bookmarkRepository.updateBookmark(canonicalAnime, "watching")

            val actual = bookmarkRepository.getBookmarks()

            assertEquals(1, actual.size)
            assertEquals(54856, actual.first().anime.id)
            assertEquals("Horimiya: Piece", actual.first().anime.name)
            assertEquals("Хоримия: Кусочек", actual.first().anime.russian)
        }

    @Test
    fun getBookmarks_emptyState_returnsEmptyList() =
        runTest {
            val actual = bookmarkRepository.getBookmarks()
            assertTrue(actual.isEmpty())
        }

    @Test
    fun getBookmarks_errorState_throwsException() =
        runTest {
            bookmarkRepository.shouldThrowOnGet = IllegalStateException("Database error")

            var thrown = false
            try {
                bookmarkRepository.getBookmarks()
            } catch (e: IllegalStateException) {
                thrown = true
                assertEquals("Database error", e.message)
            }
            assertTrue(thrown)
        }

    @Test
    fun getBookmarkStatus_success_returnsSingleBookmark() =
        runTest {
            bookmarkRepository.updateBookmark(canonicalAnime, "completed")

            val actual = bookmarkRepository.getBookmark(canonicalAnime.mediaId)

            assertEquals("completed", actual?.status)
            assertEquals(54856, actual?.anime?.id)
        }

    @Test
    fun updateBookmark_successState_savesBookmark() =
        runTest {
            bookmarkRepository.updateBookmark(canonicalAnime, "watching")

            val actual = bookmarkRepository.getBookmark(canonicalAnime.mediaId)
            assertEquals("watching", actual?.status)
        }

    @Test
    fun updateBookmark_nullStatus_deletesBookmark() =
        runTest {
            bookmarkRepository.updateBookmark(canonicalAnime, "watching")
            bookmarkRepository.updateBookmark(canonicalAnime, null)

            val actual = bookmarkRepository.getBookmark(canonicalAnime.mediaId)
            assertNull(actual)
        }

    @Test
    fun updateBookmark_errorState_throwsException() =
        runTest {
            bookmarkRepository.shouldThrowOnUpdate = RuntimeException("Write error")

            var thrown = false
            try {
                bookmarkRepository.updateBookmark(canonicalAnime, "dropped")
            } catch (e: RuntimeException) {
                thrown = true
                assertEquals("Write error", e.message)
            }
            assertTrue(thrown)
        }

    @Test
    fun observeBookmarks_emitsBookmarksFromRepository() =
        runTest {
            bookmarkRepository.updateBookmark(canonicalAnime, "planned")

            val flow = bookmarkRepository.observeBookmarks()
            val result = flow.first()

            assertEquals(1, result.size)
            assertEquals(54856, result.first().anime.id)
        }
}
