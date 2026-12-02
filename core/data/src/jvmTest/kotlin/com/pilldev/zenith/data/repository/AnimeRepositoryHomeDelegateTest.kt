package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeProviderRegistry
import com.pilldev.zenith.provider.CatalogMediaDetails
import com.pilldev.zenith.provider.CatalogMediaItem
import com.pilldev.zenith.provider.CatalogProvider
import com.pilldev.zenith.provider.CatalogSearchResult
import com.pilldev.zenith.provider.CatalogSection
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

class AnimeRepositoryHomeDelegateTest {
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
    private lateinit var cacheManager: InMemoryAnimeCache

    @Before
    fun setup() {
        database = createInMemoryTestDatabase()
        animeCacheDao = database.animeCacheDao()
        cacheManager = InMemoryAnimeCache(animeCacheDao, json, testDispatchers)
    }

    @After
    fun teardown() {
        database.close()
    }

    private class FakeHomeCatalog(
        id: String,
        private val trendingItems: MutableList<CatalogMediaItem>,
        private val seasonalItems: MutableList<CatalogMediaItem>,
    ) : CatalogProvider {
        var fetchCount = 0
        override val manifest = PluginManifest(
            id = ProviderId(id),
            name = id,
            version = "1.0",
            capabilities = setOf(ProviderCapability.CATALOG),
        )

        override suspend fun getHomeSections(): ProviderResult<List<CatalogSection>> {
            fetchCount++
            return ProviderResult.Success(
                listOf(
                    CatalogSection(title = "Trending", items = trendingItems.toList()),
                    CatalogSection(title = "Seasonal", items = seasonalItems.toList()),
                ),
            )
        }

        override suspend fun search(
            query: String,
            page: Int,
            pageSize: Int,
            filters: Map<String, String>,
        ): ProviderResult<CatalogSearchResult> = ProviderResult.Success(CatalogSearchResult(emptyList(), false))

        override suspend fun getDetails(mediaRef: MediaRef): ProviderResult<CatalogMediaDetails> = ProviderResult.Failure("not implemented")

        override suspend fun dispose() {}
    }

    @Test
    fun fetchHomeDataDelegate_keysCacheByCatalogProvider_whenSwitchingProviders() =
        runTest {
            val catalogA = FakeHomeCatalog(
                id = "provider_c",
                trendingItems = mutableListOf(CatalogMediaItem(MediaRef(MediaId("1")), title = "ProviderC Title")),
                seasonalItems = mutableListOf(CatalogMediaItem(MediaRef(MediaId("2")), title = "ProviderC Seasonal")),
            )
            val catalogB = FakeHomeCatalog(
                id = "catalog",
                trendingItems = mutableListOf(CatalogMediaItem(MediaRef(MediaId("101")), title = "Catalog Title")),
                seasonalItems = mutableListOf(CatalogMediaItem(MediaRef(MediaId("102")), title = "Catalog Seasonal")),
            )
            val registry = FakeProviderRegistry(listOf(catalogA, catalogB))

            val firstResult = fetchHomeDataDelegate(
                providerRegistry = registry,
                preferredCatalogId = "provider_c",
                cacheManager = cacheManager,
                forceRefresh = false,
            )
            assertEquals("ProviderC Title", firstResult.trending.firstOrNull()?.russian)
            assertEquals(1, catalogA.fetchCount)

            val switchedResult = fetchHomeDataDelegate(
                providerRegistry = registry,
                preferredCatalogId = "catalog",
                cacheManager = cacheManager,
                forceRefresh = false,
            )
            assertEquals("Catalog Title", switchedResult.trending.firstOrNull()?.russian)
            assertEquals(1, catalogB.fetchCount)
        }

    @Test
    fun fetchHomeDataDelegate_forceRefresh_bypassesCache() =
        runTest {
            val trending = mutableListOf(CatalogMediaItem(MediaRef(MediaId("1")), title = "Initial Title"))
            val catalog = FakeHomeCatalog(
                id = "provider_c",
                trendingItems = trending,
                seasonalItems = mutableListOf(),
            )
            val registry = FakeProviderRegistry(listOf(catalog))

            val initial = fetchHomeDataDelegate(registry, "provider_c", cacheManager, forceRefresh = false)
            assertEquals("Initial Title", initial.trending.first().russian)
            assertEquals(1, catalog.fetchCount)

            trending[0] = CatalogMediaItem(MediaRef(MediaId("1")), title = "Refreshed Title")
            val refreshed = fetchHomeDataDelegate(registry, "provider_c", cacheManager, forceRefresh = true)
            assertEquals("Refreshed Title", refreshed.trending.first().russian)
            assertEquals(2, catalog.fetchCount)
        }
}
