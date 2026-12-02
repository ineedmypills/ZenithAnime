package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.repository.AppDispatchers
import io.github.reactivecircus.cache4k.Cache
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

class Cache4kMemoryLeakRemediationTest {
    private val testDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = Dispatchers.Unconfined
            override val io: CoroutineDispatcher = Dispatchers.Unconfined
            override val default: CoroutineDispatcher = Dispatchers.Unconfined
            override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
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
    fun inMemoryAnimeCache_boundsMemoryAndEvictsOldestEntries() =
        runBlocking {
            // Insert 600 items into 500-bounded cache
            for (i in 1..600) {
                cache.preCacheDetails(Anime(id = i, name = "Anime $i", episodes = i))
            }

            val cacheSize = cache.detailCache.asMap().size
            assertTrue(cacheSize <= 500, "Cache size must not exceed 500 ceiling, was $cacheSize")

            // Most recent should be present
            assertNotNull(cache.detailCache.get(600), "Latest element must remain in cache")

            // Clearing invalidates all entries
            cache.clearMemoryCache()
            assertEquals(0, cache.detailCache.asMap().size, "Cache must be empty after clearMemoryCache()")
        }

    @Test
    fun inMemoryAnimeCache_retrievesAndCachesDetails() =
        runBlocking {
            val anime = CanonicalAnimeFixtures.HORIMIYA
            cache.setAnimeDetails(anime)

            val cached = cache.getAnimeDetails(anime.id)
            assertNotNull(cached)
            assertEquals(anime.name, cached.first.name)
            assertEquals(false, cached.second) // Not stale
        }

    @Test
    fun cache4k_concurrentAccessIsThreadSafe() =
        runBlocking {
            val cacheInstance = Cache
                .Builder<Int, String>()
                .maximumCacheSize(100)
                .expireAfterAccess(1.hours)
                .build()

            val jobs = (1..100).map { id ->
                async(Dispatchers.Default) {
                    cacheInstance.put(id, "value-$id")
                    val value = cacheInstance.get(id)
                    assertEquals("value-$id", value)
                }
            }
            jobs.awaitAll()

            assertTrue(cacheInstance.asMap().size <= 100, "Cache size must be <= 100")
        }
}
