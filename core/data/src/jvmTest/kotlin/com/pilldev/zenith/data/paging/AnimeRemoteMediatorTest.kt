package com.pilldev.zenith.data.paging

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import com.pilldev.zenith.data.local.AnimeCacheEntity
import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.safeSearchMediaIds
import com.pilldev.zenith.domain.testing.FakeCatalogProvider
import com.pilldev.zenith.provider.BaseZenithProvider
import com.pilldev.zenith.provider.CatalogMediaDetails
import com.pilldev.zenith.provider.CatalogMediaItem
import com.pilldev.zenith.provider.CatalogProvider
import com.pilldev.zenith.provider.CatalogSearchResult
import com.pilldev.zenith.provider.CatalogSection
import com.pilldev.zenith.provider.context.ProviderContext
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderTestResult
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalPagingApi::class)
class AnimeRemoteMediatorTest {
    private lateinit var database: ZenithDatabase
    private lateinit var fakeCatalog: FakeCatalogProvider
    private val json = Json { ignoreUnknownKeys = true }

    @Before
    fun setup() {
        database = createInMemoryTestDatabase()
        fakeCatalog = FakeCatalogProvider(id = "test_catalog", name = "Test Catalog")
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun load_refreshSuccess_populatesAnimeCacheAndFtsIndex() =
        runTest {
            val item = CatalogMediaItem(
                mediaRef = MediaRef(MediaId("54856")),
                title = "Horimiya: Piece",
                originalTitle = "Хоримия: Кусочек",
                posterUrl = "https://example.com/poster.jpg",
            )
            fakeCatalog.searchResults.add(item)

            val mediator = AnimeRemoteMediator(
                query = "Horimiya",
                categoryType = "search",
                catalogProvider = fakeCatalog,
                animeCacheDao = database.animeCacheDao(),
                animeFtsDao = database.animeFtsDao(),
                json = json,
            )

            val pagingState = PagingState<Int, AnimeCacheEntity>(
                pages = emptyList(),
                anchorPosition = null,
                config = PagingConfig(pageSize = 20),
                leadingPlaceholderCount = 0,
            )

            val result = mediator.load(LoadType.REFRESH, pagingState)
            assertIs<RemoteMediator.MediatorResult.Success>(result)
            assertTrue(result.endOfPaginationReached)

            // Verify cache populated
            val cached = database.animeCacheDao().getSearchCache("Horimiya")
            assertEquals(1, cached.size)
            assertEquals("54856", cached[0].mediaId)

            // Verify FTS table populated and searchable
            val ftsMatches = database.animeFtsDao().safeSearchMediaIds("Horimiya")
            assertEquals(listOf("54856"), ftsMatches)
        }

    @Test
    fun load_prepend_immediatelyReturnsSuccessWithEndOfPaginationReached() =
        runTest {
            val mediator = AnimeRemoteMediator(
                query = "",
                categoryType = "popular",
                catalogProvider = fakeCatalog,
                animeCacheDao = database.animeCacheDao(),
                animeFtsDao = database.animeFtsDao(),
                json = json,
            )

            val pagingState = PagingState<Int, AnimeCacheEntity>(
                pages = emptyList(),
                anchorPosition = null,
                config = PagingConfig(pageSize = 20),
                leadingPlaceholderCount = 0,
            )

            val result = mediator.load(LoadType.PREPEND, pagingState)
            assertIs<RemoteMediator.MediatorResult.Success>(result)
            assertTrue(result.endOfPaginationReached)
        }

    @Test
    fun load_append_calculatesNextPageAndPaginates() =
        runTest {
            val page1Item = AnimeCacheEntity("1", "{}", "popular", "", 1000L)
            val pagingState = PagingState(
                pages = listOf(
                    PagingSource.LoadResult.Page(
                        data = listOf(page1Item),
                        prevKey = null,
                        nextKey = 2,
                    ),
                ),
                anchorPosition = 0,
                config = PagingConfig(pageSize = 1),
                leadingPlaceholderCount = 0,
            )

            val item2 = CatalogMediaItem(
                mediaRef = MediaRef(MediaId("2")),
                title = "Bocchi the Rock!",
                originalTitle = "Одинокий рокер!",
            )
            fakeCatalog.searchResults.add(item2)

            val mediator = AnimeRemoteMediator(
                query = "",
                categoryType = "popular",
                catalogProvider = fakeCatalog,
                animeCacheDao = database.animeCacheDao(),
                animeFtsDao = database.animeFtsDao(),
                json = json,
            )

            val result = mediator.load(LoadType.APPEND, pagingState)
            assertIs<RemoteMediator.MediatorResult.Success>(result)
            assertTrue(result.endOfPaginationReached)

            val ftsMatches = database.animeFtsDao().safeSearchMediaIds("Bocchi")
            assertEquals(listOf("2"), ftsMatches)
        }

    @Test
    fun load_providerError_returnsMediatorResultError() =
        runTest {
            val failingCatalog = object : BaseZenithProvider(), CatalogProvider {
                override val manifest = PluginManifest(
                    id = ProviderId("failing"),
                    name = "Failing Catalog",
                    version = "1.0.0",
                    capabilities = setOf(ProviderCapability.CATALOG),
                )

                override suspend fun test(context: ProviderContext): ProviderTestResult = ProviderTestResult.Success(message = "ok", latencyMs = 1L)

                override suspend fun search(
                    query: String,
                    page: Int,
                    pageSize: Int,
                    filters: Map<String, String>,
                ): ProviderResult<CatalogSearchResult> = ProviderResult.Failure("Network timeout")

                override suspend fun getDetails(mediaRef: MediaRef): ProviderResult<CatalogMediaDetails> = ProviderResult.Failure("Network timeout")

                override suspend fun getHomeSections(): ProviderResult<List<CatalogSection>> = ProviderResult.Failure("Network timeout")

                override suspend fun getRelated(mediaRef: MediaRef): ProviderResult<List<CatalogMediaItem>> = ProviderResult.Failure("Network timeout")
            }

            val mediator = AnimeRemoteMediator(
                query = "failing",
                categoryType = "search",
                catalogProvider = failingCatalog,
                animeCacheDao = database.animeCacheDao(),
                animeFtsDao = database.animeFtsDao(),
                json = json,
            )

            val pagingState = PagingState<Int, AnimeCacheEntity>(
                pages = emptyList(),
                anchorPosition = null,
                config = PagingConfig(pageSize = 20),
                leadingPlaceholderCount = 0,
            )

            val result = mediator.load(LoadType.REFRESH, pagingState)
            assertIs<RemoteMediator.MediatorResult.Error>(result)
        }
}
