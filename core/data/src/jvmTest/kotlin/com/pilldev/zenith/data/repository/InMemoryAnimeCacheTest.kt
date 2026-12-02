package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.AnimeCacheEntity
import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.repository.AppDispatchers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InMemoryAnimeCacheTest {
    private val testDispatchers =
        object : AppDispatchers {
            override val main = Dispatchers.Unconfined
            override val io = Dispatchers.Unconfined
            override val default = Dispatchers.Unconfined
            override val unconfined = Dispatchers.Unconfined
        }

    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    private lateinit var database: ZenithDatabase
    private lateinit var animeCacheDao: ZenithAnimeCacheDao
    private lateinit var cache: InMemoryAnimeCache

    @Before
    fun setup() {
        database = createInMemoryTestDatabase()
        animeCacheDao = database.animeCacheDao()
        cache = InMemoryAnimeCache(animeCacheDao, json, testDispatchers)
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun getAnimeDetails_whenNotCached_returnsNull() =
        runTest {
            val result = cache.getAnimeDetails(CanonicalAnimeFixtures.HORIMIYA.id)
            assertNull(result)
        }

    @Test
    fun setAnimeDetails_persistsToMemoryAndDatabase() =
        runTest {
            val anime = CanonicalAnimeFixtures.HORIMIYA
            cache.setAnimeDetails(anime)

            // Verify in memory
            val memResult = cache.getAnimeDetails(anime.id)
            assertNotNull(memResult)
            assertEquals(anime.id, memResult.first.id)
            assertFalse(memResult.second) // isStale = false

            // Clear RAM cache and verify restored from SQLite
            cache.clearMemoryCache()
            val dbResult = cache.getAnimeDetails(anime.id)
            assertNotNull(dbResult)
            assertEquals(anime.id, dbResult.first.id)
            assertFalse(dbResult.second)
        }

    @Test
    fun getAnimeDetails_whenExpired_marksAsStale() =
        runTest {
            val anime = CanonicalAnimeFixtures.HORIMIYA
            // Insert expired entry into SQLite (timestamp 1000L)
            animeCacheDao.insertAnimeCache(
                listOf(
                    AnimeCacheEntity(
                        mediaId = anime.mediaId.value,
                        json = json.encodeToString(Anime.serializer(), anime),
                        type = "details",
                        timestamp = 1000L,
                    ),
                ),
            )

            val result = cache.getAnimeDetails(anime.id, maxAgeMillis = 24 * 3600 * 1000L)
            assertNotNull(result)
            assertEquals(anime.id, result.first.id)
            assertTrue(result.second) // isStale = true
        }

    @Test
    fun getCache_withTtl_respectsMinTimestamp() =
        runTest {
            val list = listOf(CanonicalAnimeFixtures.HORIMIYA, CanonicalAnimeFixtures.NEVERLAND)
            cache.setCache("trending", list)

            val fresh = cache.getCache("trending", maxAgeMillis = 6 * 3600 * 1000L)
            assertNotNull(fresh)
            assertEquals(2, fresh.size)

            // When maxAgeMillis = 0 (immediately expired), should return null
            val expired = cache.getCache("trending", maxAgeMillis = -1L)
            assertNull(expired)
        }

    @Test
    fun getSearchCache_withTtl_filtersExpiredEntries() =
        runTest {
            val query = "horimiya"
            cache.setSearchCache(query, listOf(CanonicalAnimeFixtures.HORIMIYA))

            val fresh = cache.getSearchCache(query, maxAgeMillis = 12 * 3600 * 1000L)
            assertNotNull(fresh)
            assertEquals(1, fresh.size)

            val expired = cache.getSearchCache(query, maxAgeMillis = -1L)
            assertNull(expired)
        }
}
