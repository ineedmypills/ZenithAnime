package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.AnimeFtsEntity
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithAnimeFtsDao
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.provider.CatalogMediaDetails
import com.pilldev.zenith.provider.CatalogMediaItem
import com.pilldev.zenith.provider.CatalogProvider
import com.pilldev.zenith.provider.CatalogSearchResult
import com.pilldev.zenith.provider.CatalogSection
import com.pilldev.zenith.provider.context.ProviderContext
import com.pilldev.zenith.provider.model.CatalogContentPolicy
import com.pilldev.zenith.provider.model.CatalogFilter
import com.pilldev.zenith.provider.model.CatalogRatingTier
import com.pilldev.zenith.provider.model.FilterGroup
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderTestResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AnimeRepositoryFilterAndPolicyTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val dispatchers = object : AppDispatchers {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
        override val unconfined: CoroutineDispatcher = testDispatcher
    }

    @Test
    fun searchAnimesDelegateForwardsFiltersToCatalogProvider() =
        runTest(testDispatcher) {
            val db = createInMemoryTestDatabase()
            try {
                var capturedFilters: Map<String, String>? = null
                val fakeCatalog = object : CatalogProvider {
                    override val manifest = PluginManifest(
                        id = ProviderId("shikimori"),
                        name = "Shikimori",
                        version = "1.0.0",
                        capabilities = setOf(ProviderCapability.CATALOG),
                    )

                    override suspend fun initialize(context: ProviderContext) = Unit
                    override suspend fun dispose() = Unit
                    override suspend fun test(context: ProviderContext) = ProviderTestResult.Success("ok")

                    override suspend fun search(
                        query: String,
                        page: Int,
                        pageSize: Int,
                        filters: Map<String, String>,
                    ): ProviderResult<CatalogSearchResult> {
                        capturedFilters = filters
                        return ProviderResult.Success(
                            CatalogSearchResult(
                                items = listOf(
                                    CatalogMediaItem(
                                        mediaRef = MediaRef(MediaId("shikimori:1"), title = "Bebop"),
                                        title = "Cowboy Bebop",
                                    ),
                                ),
                            ),
                        )
                    }

                    override suspend fun getDetails(mediaRef: MediaRef): ProviderResult<CatalogMediaDetails> =
                        ProviderResult.Failure("unused")

                    override suspend fun getHomeSections(): ProviderResult<List<CatalogSection>> =
                        ProviderResult.Success(emptyList())

                    override suspend fun getFilters(): ProviderResult<List<FilterGroup>> =
                        ProviderResult.Success(
                            listOf(
                                FilterGroup(
                                    name = "Catalog",
                                    isAvailable = true,
                                    filters = listOf(
                                        CatalogFilter.Select(
                                            id = "order",
                                            name = "Sort",
                                            options = listOf("popularity"),
                                            optionLabels = mapOf("popularity" to "Popularity"),
                                        ),
                                    ),
                                ),
                            ),
                        )

                    override suspend fun getContentPolicy(): ProviderResult<CatalogContentPolicy> =
                        ProviderResult.Success(
                            CatalogContentPolicy(
                                supportsAgeRating = true,
                                ratingTiers = listOf(
                                    CatalogRatingTier("r_plus", "R+", allowsAdultToggle = true),
                                ),
                                supportsAdultToggle = true,
                            ),
                        )
                }

                val results = searchAnimesDelegate(
                    catalogs = listOf(fakeCatalog),
                    activeCatalogId = "shikimori",
                    cacheManager = InMemoryAnimeCache(db.animeCacheDao(), Json { ignoreUnknownKeys = true }, dispatchers),
                    animeFtsDao = FakeFtsDao(),
                    applicationScope = this,
                    appDispatchers = dispatchers,
                    query = "Bebop",
                    limit = 20,
                    page = 1,
                    filters = mapOf(
                        "order" to "popularity",
                        "maxRating" to "r_plus",
                        "allowAdult" to "false",
                        "censored" to "true",
                    ),
                )

                assertEquals(1, results.size)
                assertEquals("r_plus", capturedFilters?.get("maxRating"))
                assertEquals("false", capturedFilters?.get("allowAdult"))
                assertEquals("true", capturedFilters?.get("censored"))

                val policy = (fakeCatalog.getContentPolicy() as ProviderResult.Success).data
                assertTrue(policy.supportsAgeRating)
                assertTrue(policy.supportsAdultToggle)
            } finally {
                db.close()
            }
        }

    private class FakeFtsDao : ZenithAnimeFtsDao {
        override suspend fun insert(entity: AnimeFtsEntity) = Unit
        override suspend fun insertAll(entities: List<AnimeFtsEntity>) = Unit
        override suspend fun search(query: String): List<AnimeFtsEntity> = emptyList()
        override suspend fun searchMediaIds(query: String): List<String> = emptyList()
        override suspend fun deleteByMediaId(mediaId: String) = Unit
        override suspend fun clear() = Unit
    }
}
