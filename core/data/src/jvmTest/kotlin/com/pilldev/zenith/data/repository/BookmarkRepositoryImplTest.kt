package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAuthRepository
import com.pilldev.zenith.domain.testing.FakeDriveSyncRepository
import com.pilldev.zenith.provider.model.MediaId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class BookmarkRepositoryImplTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main = Dispatchers.Unconfined
            override val io = Dispatchers.Unconfined
            override val default = Dispatchers.Unconfined
            override val unconfined = Dispatchers.Unconfined
        }

    private val canonicalAnime =
        Anime(
            id = 54856,
            name = "Horimiya: Piece",
            russian = "Хоримия: Кусочек",
        )

    private lateinit var database: ZenithDatabase
    private lateinit var bookmarkRepositoryImpl: BookmarkRepositoryImpl
    private val authManager = FakeAuthRepository()
    private val googleDriveManager = FakeDriveSyncRepository()

    @Before
    fun setup() {
        database = createInMemoryTestDatabase()
        val bookmarkDao = database.bookmarkDao()

        bookmarkRepositoryImpl =
            BookmarkRepositoryImpl(
                authManager = authManager,
                bookmarkDao = bookmarkDao,
                json = json,
                googleDriveManagerLazy = { googleDriveManager },
                appDispatchers = testAppDispatchers,
            )
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun observeBookmarks_emitsLiveUpdates() =
        runTest {
            bookmarkRepositoryImpl.updateBookmark(canonicalAnime, "planned")

            val latest = bookmarkRepositoryImpl.observeBookmarks().first()
            assertEquals(1, latest.size)
            assertEquals(54856, latest.first().anime.id)
            assertEquals("planned", latest.first().status)

            bookmarkRepositoryImpl.updateBookmark(canonicalAnime, null) // delete
            val afterDelete = bookmarkRepositoryImpl.observeBookmarks().first()
            assertEquals(0, afterDelete.size)
        }

    @Test
    fun getBookmarks_returnsParsedCanonicalHorimiyaBookmarks() =
        runTest {
            bookmarkRepositoryImpl.updateBookmark(canonicalAnime, "planned")

            val result = bookmarkRepositoryImpl.getBookmarks()

            assertEquals(1, result.size)
            val item = result.first()
            assertEquals(54856, item.anime.id)
            assertEquals("Horimiya: Piece", item.anime.name)
            assertEquals("Хоримия: Кусочек", item.anime.russian)
            assertEquals("planned", item.status)
        }

    @Test
    fun getBookmark_singleItemLookup_returnsCorrectBookmark() =
        runTest {
            bookmarkRepositoryImpl.updateBookmark(canonicalAnime, "watching")

            val found = bookmarkRepositoryImpl.getBookmark(canonicalAnime.mediaId)
            assertNotNull(found)
            assertEquals("watching", found?.status)
            assertEquals("Horimiya: Piece", found?.anime?.name)

            val notFound = bookmarkRepositoryImpl.getBookmark(MediaId("99999"))
            assertNull(notFound)
        }

    @Test
    fun updateBookmark_savesSerializedCanonicalHorimiyaToDao() =
        runTest {
            bookmarkRepositoryImpl.updateBookmark(canonicalAnime, "watching")

            val savedBookmarks = bookmarkRepositoryImpl.getBookmarks()
            assertEquals(1, savedBookmarks.size)
            assertEquals(54856, savedBookmarks.first().anime.id)
            assertEquals("watching", savedBookmarks.first().status)
        }

    @Test
    fun updateBookmark_allCanonicalAnime_savesAndRetrievesAccurately() =
        runTest {
            for ((index, anime) in com.pilldev.zenith.domain.model.CanonicalAnimeFixtures.ALL
                .withIndex()) {
                val status = if (index % 2 == 0) "watching" else "completed"
                bookmarkRepositoryImpl.updateBookmark(anime, status)
            }

            val savedBookmarks = bookmarkRepositoryImpl.getBookmarks()
            assertEquals(3, savedBookmarks.size)
            val ids = savedBookmarks.map { it.anime.id }.toSet()
            assertEquals(setOf(54856, 37779, 47917), ids)
        }
}

private fun runTest(block: suspend kotlinx.coroutines.CoroutineScope.() -> Unit) = kotlinx.coroutines.test.runTest { this.block() }
