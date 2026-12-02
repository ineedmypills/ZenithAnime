package com.pilldev.zenith.data.local

import com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao
import com.pilldev.zenith.data.local.dao.ZenithAnimeFtsDao
import com.pilldev.zenith.data.local.dao.ZenithBookmarkDao
import com.pilldev.zenith.data.local.dao.ZenithDownloadDao
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.data.local.dao.ZenithWatchHistoryDao
import com.pilldev.zenith.data.local.dao.safeSearchMediaIds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class RoomDatabaseTest {
    private lateinit var database: ZenithDatabase
    private lateinit var bookmarkDao: ZenithBookmarkDao
    private lateinit var watchHistoryDao: ZenithWatchHistoryDao
    private lateinit var downloadDao: ZenithDownloadDao
    private lateinit var animeCacheDao: ZenithAnimeCacheDao
    private lateinit var settingsDao: ZenithSettingsDao
    private lateinit var ftsDao: ZenithAnimeFtsDao

    @Before
    fun setup() {
        database = createInMemoryTestDatabase()
        bookmarkDao = database.bookmarkDao()
        watchHistoryDao = database.watchHistoryDao()
        downloadDao = database.downloadDao()
        animeCacheDao = database.animeCacheDao()
        settingsDao = database.settingsDao()
        ftsDao = database.animeFtsDao()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun bookmark_insertAndRetrieve_returnsCorrectData() =
        runTest {
            val mediaId = "54856"
            val jsonPayload = """{"id":54856,"name":"Horimiya: Piece","russian":"Хоримия: Кусочек"}"""
            val timestamp = 1700000000L

            bookmarkDao.insertBookmark(
                BookmarkEntity(
                    mediaId = mediaId,
                    status = "watching",
                    animeJson = jsonPayload,
                    timestamp = timestamp,
                ),
            )

            val bookmark = bookmarkDao.getBookmarkById(mediaId)
            assertNotNull(bookmark)
            assertEquals(mediaId, bookmark?.mediaId)
            assertEquals("watching", bookmark?.status)
            assertEquals(jsonPayload, bookmark?.animeJson)

            val allBookmarks = bookmarkDao.getAllBookmarks().first()
            assertEquals(1, allBookmarks.size)
        }

    @Test
    fun bookmark_delete_removesItemFromDatabase() =
        runTest {
            val mediaId = "54856"

            bookmarkDao.insertBookmark(
                BookmarkEntity(
                    mediaId = mediaId,
                    status = "completed",
                    animeJson = "{}",
                    timestamp = 1000L,
                ),
            )
            bookmarkDao.deleteBookmark(mediaId)

            val bookmark = bookmarkDao.getBookmarkById(mediaId)
            assertNull(bookmark)
        }

    @Test
    fun watchHistory_insertAndGetLastWatchedEpisode_returnsLatestEpisode() =
        runTest {
            val mediaId = "54856"

            watchHistoryDao.insertWatchHistory(
                WatchHistoryEntity(
                    mediaId = mediaId,
                    episodeNumber = 1,
                    position = 120000L,
                    duration = 1440000L,
                    timestamp = 1000L,
                ),
            )

            watchHistoryDao.insertWatchHistory(
                WatchHistoryEntity(
                    mediaId = mediaId,
                    episodeNumber = 2,
                    position = 60000L,
                    duration = 1440000L,
                    timestamp = 2000L,
                ),
            )

            val lastEp = watchHistoryDao.getLastWatchedEpisode(mediaId)
            assertEquals(2, lastEp)

            val historyEp1 = watchHistoryDao.getWatchHistory(mediaId, 1)
            assertNotNull(historyEp1)
            assertEquals(120000L, historyEp1?.position)
        }

    @Test
    fun cache_insertAndClear_wipesAllCacheEntries() =
        runTest {
            animeCacheDao.insertAnimeCache(
                listOf(
                    AnimeCacheEntity(
                        mediaId = "54856",
                        json = """[{"id":54856}]""",
                        type = "trending",
                        query = "",
                        timestamp = 1000L,
                    ),
                ),
            )

            val cacheBefore = animeCacheDao.getAnimeCacheByType("trending")
            assertEquals(1, cacheBefore.size)

            animeCacheDao.clearAllCache()

            val cacheAfter = animeCacheDao.getAnimeCacheByType("trending")
            assertEquals(0, cacheAfter.size)
        }

    @Test
    fun download_updateProgressAndStatus_modifiesFields() =
        runTest {
            val mediaId = "54856"
            val ep = 1

            downloadDao.insertDownload(
                DownloadEntity(
                    mediaId = mediaId,
                    episodeNumber = ep,
                    animeName = "Horimiya: Piece",
                    russianName = "Хоримия: Кусочек",
                    voiceoverName = "Crunchyroll",
                    sourceType = "HLS",
                    videoUrl = "https://example.com/stream.m3u8",
                    localPath = null,
                    status = "PENDING",
                    progress = 0.0f,
                    downloadedBytes = 0L,
                    totalBytes = 100000L,
                    speedBytesPerSecond = 0L,
                    etaSeconds = 0L,
                    errorMessage = null,
                    timestamp = 1000L,
                    resumeData = null,
                ),
            )

            downloadDao.updateDownloadProgress(
                progress = 50.0f,
                downloadedBytes = 50000L,
                totalBytes = 100000L,
                speedBytesPerSecond = 10000L,
                etaSeconds = 5L,
                status = "DOWNLOADING",
                mediaId = mediaId,
                episodeNumber = ep,
            )

            val downloadItem = downloadDao.getDownload(mediaId, ep)
            assertNotNull(downloadItem)
            assertEquals(50.0f, downloadItem?.progress)
            assertEquals("DOWNLOADING", downloadItem?.status)

            downloadDao.updateDownloadStatus(
                status = "COMPLETED",
                localPath = "/sdcard/Downloads/ep1.mp4",
                errorMessage = null,
                mediaId = mediaId,
                episodeNumber = ep,
            )

            val completedItem = downloadDao.getDownload(mediaId, ep)
            assertEquals("COMPLETED", completedItem?.status)
            assertEquals("/sdcard/Downloads/ep1.mp4", completedItem?.localPath)
        }

    @Test
    fun allCanonicalAnime_insertBookmarksAndPosters_persistsCorrectly() =
        runTest {
            val canonicalList = listOf(
                Triple("54856", "Horimiya: Piece", "Хоримия: Кусочек"),
                Triple("37779", "Yakusoku no Neverland", "Обещанный Неверленд"),
                Triple("47917", "Bocchi the Rock!", "Одинокий рокер!"),
            )

            for ((id, nameEn, nameRu) in canonicalList) {
                val json = """{"id":$id,"name":"$nameEn","russian":"$nameRu"}"""
                bookmarkDao.insertBookmark(
                    BookmarkEntity(
                        mediaId = id,
                        status = "watching",
                        animeJson = json,
                        timestamp = 1000L,
                    ),
                )

                animeCacheDao.insertPosterCache(
                    PosterCacheEntity(
                        mediaId = id,
                        url = "https://example.com/system/animes/original/$id.jpg",
                        provider = "Catalog",
                        timestamp = 1000L,
                    ),
                )
            }

            val allBookmarks = bookmarkDao.getAllBookmarks().first()
            assertEquals(3, allBookmarks.size)
            val allPosters = animeCacheDao.getAllPosters()
            assertEquals(3, allPosters.size)
        }

    @Test
    fun providerSetting_insertAndRetrieve_persistsCorrectly() =
        runTest {
            settingsDao.insertProviderSetting("provider_a", "api_token", "secret123")

            val setting = settingsDao.getProviderSetting("provider_a", "api_token")
            assertNotNull(setting)
            assertEquals("secret123", setting)

            val providerSettings = settingsDao.getAllProviderSettings("provider_a")
            assertEquals(1, providerSettings.size)
        }

    @Test
    fun mediaExternalId_insertAndRetrieve_resolvesCorrectly() =
        runTest {
            settingsDao.insertExternalId("catalog:54856", "provider_a", "serial-12345")

            val externalId = settingsDao.getExternalId("catalog:54856", "provider_a")
            assertEquals("serial-12345", externalId)

            val mediaId = settingsDao.getMediaIdByExternalId("provider_a", "serial-12345")
            assertEquals("catalog:54856", mediaId)
        }

    @Test
    fun fts_fullTextSearch_matchesMultilingualTitlesAndSynopses() =
        runTest {
            ftsDao.insertAll(
                listOf(
                    AnimeFtsEntity(
                        rowId = 1,
                        mediaId = "54856",
                        russian = "Хоримия: Кусочек",
                        english = "Horimiya: Piece",
                        romaji = "Horimiya: Piece",
                        synonyms = "Hori-san to Miyamura-kun",
                        synopsis = "Romantic high school comedy about Hori and Miyamura.",
                    ),
                    AnimeFtsEntity(
                        rowId = 2,
                        mediaId = "47917",
                        russian = "Одинокий рокер!",
                        english = "Bocchi the Rock!",
                        romaji = "Bocchi the Rock!",
                        synonyms = "Kessoku Band",
                        synopsis = "Hitori Gotou is a lonely high school girl who loves guitar.",
                    ),
                ),
            )

            val russianMatches = ftsDao.searchMediaIds("Хоримия*")
            assertEquals(listOf("54856"), russianMatches)

            val englishMatches = ftsDao.searchMediaIds("Bocchi*")
            assertEquals(listOf("47917"), englishMatches)

            val synopsisMatches = ftsDao.searchMediaIds("guitar*")
            assertEquals(listOf("47917"), synopsisMatches)

            val synonymMatches = ftsDao.searchMediaIds("Kessoku*")
            assertEquals(listOf("47917"), synonymMatches)
        }

    @Test
    fun fts_hostileAndSpecialCharacterInputs_neverCrashAndMatchCorrectly() =
        runTest {
            ftsDao.insertAll(
                listOf(
                    AnimeFtsEntity(
                        rowId = 1,
                        mediaId = "54856",
                        russian = "Хоримия: Кусочек",
                        english = "Horimiya: Piece",
                        romaji = "Horimiya: Piece",
                        synonyms = "Hori-san to Miyamura-kun",
                        synopsis = "Romantic high school comedy about Hori and Miyamura.",
                    ),
                    AnimeFtsEntity(
                        rowId = 2,
                        mediaId = "47917",
                        russian = "Одинокий рокер!",
                        english = "Bocchi the Rock!",
                        romaji = "Bocchi the Rock!",
                        synonyms = "Kessoku Band",
                        synopsis = "Hitori Gotou is a lonely high school girl who loves guitar.",
                    ),
                ),
            )

            // Special syntax characters and malformed queries that crash raw MATCH expressions
            assertEquals(emptyList<String>(), ftsDao.safeSearchMediaIds("\""))
            assertEquals(emptyList<String>(), ftsDao.safeSearchMediaIds("*"))
            assertEquals(emptyList<String>(), ftsDao.safeSearchMediaIds("***"))
            assertEquals(emptyList<String>(), ftsDao.safeSearchMediaIds("---"))
            assertEquals(emptyList<String>(), ftsDao.safeSearchMediaIds(":::"))
            assertEquals(emptyList<String>(), ftsDao.safeSearchMediaIds("   "))

            // Complex and hostile queries must safely match without exceptions
            assertEquals(listOf("54856"), ftsDao.safeSearchMediaIds("Хоримия: Кусочек"))
            assertEquals(listOf("47917"), ftsDao.safeSearchMediaIds("Bocchi AND"))
            assertEquals(listOf("47917"), ftsDao.safeSearchMediaIds("\"Bocchi\""))
            assertEquals(listOf("47917"), ftsDao.safeSearchMediaIds("guitar (rock)"))
            assertEquals(listOf("47917"), ftsDao.safeSearchMediaIds("NOT Bocchi"))
            assertEquals(emptyList<String>(), ftsDao.safeSearchMediaIds("nonexistent_anime_xyz_123"))
        }
}
