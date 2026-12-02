package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.PosterCacheEntity
import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AnimePosterResolverTest {
    private val testAppDispatchers =
        object : AppDispatchers {
            override val main = Dispatchers.Unconfined
            override val io = Dispatchers.Unconfined
            override val default = Dispatchers.Unconfined
            override val unconfined = Dispatchers.Unconfined
        }

    private val canonicalAnime = CanonicalAnimeFixtures.HORIMIYA
    private val neverlandAnime = CanonicalAnimeFixtures.NEVERLAND
    private val bocchiAnime = CanonicalAnimeFixtures.BOCCHI

    private lateinit var database: ZenithDatabase
    private lateinit var animeCacheDao: ZenithAnimeCacheDao
    private lateinit var posterResolver: AnimePosterResolver
    private val playerSettingsRepository = FakePlayerSettingsRepository()

    @Before
    fun setup() {
        database = createInMemoryTestDatabase()
        animeCacheDao = database.animeCacheDao()

        val providerRegistry = DefaultProviderRegistry(emptyList())

        posterResolver =
            AnimePosterResolver(
                playerSettingsManager = playerSettingsRepository,
                animeCacheDao = animeCacheDao,
                appDispatchers = testAppDispatchers,
                providerRegistry = providerRegistry,
            )
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun resolvePosterChain_withCatalogInChain_returnsCatalogPoster() =
        runTest {
            for (anime in CanonicalAnimeFixtures.ALL) {
                val result =
                    posterResolver.resolvePosterChain(
                        anime = anime,
                        chain = listOf("Catalog"),
                    )

                assertEquals(anime.displayPoster, result)
            }
        }

    @Test
    fun resolvePosterChain_whenCachedInDatabase_returnsCachedPoster() =
        runTest {
            animeCacheDao.insertPosterCache(
                PosterCacheEntity(
                    mediaId = canonicalAnime.mediaId.value,
                    url = "https://example.com/posters/horimiya.jpg",
                    provider = "ProviderC",
                    timestamp = kotlin.time.Clock.System
                        .now()
                        .toEpochMilliseconds(),
                ),
            )

            val result =
                posterResolver.resolvePosterChain(
                    anime = canonicalAnime,
                    chain = listOf("ProviderC", "Catalog"),
                )

            assertEquals("https://example.com/posters/horimiya.jpg", result)
        }

    @Test
    fun resolvePosterChain_whenCachedInDatabaseIsExpired_fallsBackToNextInChain() =
        runTest {
            animeCacheDao.insertPosterCache(
                PosterCacheEntity(
                    mediaId = canonicalAnime.mediaId.value,
                    url = "https://example.com/posters/horimiya_old.jpg",
                    provider = "ProviderD",
                    timestamp = 1000L, // expired (older than 7 days)
                ),
            )

            val result =
                posterResolver.resolvePosterChain(
                    anime = canonicalAnime,
                    chain = listOf("ProviderD", "Catalog"),
                )

            assertEquals(canonicalAnime.displayPoster, result)
        }

    @Test
    fun resolvePosterChain_whenCatalogDisabledAndNetworkFails_returnsNull() =
        runTest {
            val result =
                posterResolver.resolvePosterChain(
                    anime = canonicalAnime,
                    chain = listOf("ProviderC", "ProviderD"),
                )

            assertNull(result)
        }

    @Test
    fun resolvePosterChain_withEmptyChain_returnsNull() =
        runTest {
            val result =
                posterResolver.resolvePosterChain(
                    anime = canonicalAnime,
                    chain = emptyList(),
                )

            assertNull(result)
        }
}
