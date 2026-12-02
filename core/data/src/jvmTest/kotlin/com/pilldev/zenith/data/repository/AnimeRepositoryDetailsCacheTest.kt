package com.pilldev.zenith.data.repository

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.okio.OkioStorage
import com.pilldev.zenith.data.AuthManager
import com.pilldev.zenith.data.GoogleDriveManager
import com.pilldev.zenith.data.PlayerSettingsManager
import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.preferences.AppPreferencesSerializer
import com.pilldev.zenith.data.testing.FakeGoogleDriveAuthSession
import com.pilldev.zenith.data.torrent.TorrentSearcher
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeProviderRegistry
import com.pilldev.zenith.domain.testing.FakeThemeSettingsDelegate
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
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AnimeRepositoryDetailsCacheTest {
    private val testDispatcher = StandardTestDispatcher()
    private val testDispatchers =
        object : AppDispatchers {
            override val main = testDispatcher
            override val io = testDispatcher
            override val default = testDispatcher
            override val unconfined = testDispatcher
        }

    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    private lateinit var tempFile: File
    private lateinit var database: ZenithDatabase
    private lateinit var appScope: CoroutineScope
    private lateinit var playerSettingsManager: PlayerSettingsManager
    private lateinit var cacheManager: InMemoryAnimeCache

    @Before
    fun setup() {
        tempFile = File.createTempFile("details_cache_prefs", ".json")
        database = createInMemoryTestDatabase()
        appScope = CoroutineScope(SupervisorJob() + testDispatcher)
        val dataStore = DataStoreFactory.create(
            storage = OkioStorage(
                fileSystem = FileSystem.SYSTEM,
                serializer = AppPreferencesSerializer,
                producePath = { tempFile.toOkioPath() },
            ),
            scope = appScope,
        )
        val driveManager = GoogleDriveManager(
            authSession = FakeGoogleDriveAuthSession(),
            authManager = AuthManager(database.settingsDao()),
            bookmarkDao = database.bookmarkDao(),
            watchHistoryDao = database.watchHistoryDao(),
            settingsDao = database.settingsDao(),
            httpClient = HttpClient(MockEngine { respond("") }),
            json = json,
            appDispatchers = testDispatchers,
        )
        playerSettingsManager = PlayerSettingsManager(
            dataStore = dataStore,
            watchHistoryDao = database.watchHistoryDao(),
            themeSettingsDelegateLazy = { FakeThemeSettingsDelegate() },
            googleDriveManagerLazy = { driveManager },
            applicationScope = appScope,
            appDispatchers = testDispatchers,
        )
        cacheManager = InMemoryAnimeCache(database.animeCacheDao(), json, testDispatchers)
    }

    @After
    fun teardown() {
        appScope.cancel()
        database.close()
        tempFile.delete()
    }

    private class FakeCatalog(
        private val id: String,
        private val detailsTitle: String,
        private val detailsDescription: String,
        private val relatedTitle: String,
    ) : CatalogProvider {
        var getDetailsCalls = 0
        var getRelatedCalls = 0

        override val manifest = PluginManifest(
            id = ProviderId(id),
            name = id,
            version = "1.0",
            capabilities = setOf(ProviderCapability.CATALOG),
        )

        override suspend fun search(
            query: String,
            page: Int,
            pageSize: Int,
            filters: Map<String, String>,
        ): ProviderResult<CatalogSearchResult> =
            ProviderResult.Success(
                CatalogSearchResult(
                    items = listOf(
                        CatalogMediaItem(
                            mediaRef = MediaRef(
                                id = MediaId("9542"),
                                externalIds = mapOf(ProviderId("zenith:source") to id),
                                title = detailsTitle,
                            ),
                            title = detailsTitle,
                            posterUrl = "https://$id.example.com/poster.jpg",
                        ),
                    ),
                    hasNextPage = false,
                ),
            )

        override suspend fun getDetails(mediaRef: MediaRef): ProviderResult<CatalogMediaDetails> {
            getDetailsCalls++
            return ProviderResult.Success(
                CatalogMediaDetails(
                    mediaRef = MediaRef(
                        id = mediaRef.id,
                        externalIds = mapOf(ProviderId("zenith:source") to id),
                        title = detailsTitle,
                    ),
                    title = detailsTitle,
                    description = detailsDescription,
                    genres = listOf("Adventure"),
                    posterUrl = "https://$id.example.com/poster.jpg",
                ),
            )
        }

        override suspend fun getRelated(mediaRef: MediaRef): ProviderResult<List<CatalogMediaItem>> {
            getRelatedCalls++
            return ProviderResult.Success(
                listOf(
                    CatalogMediaItem(
                        mediaRef = MediaRef(
                            id = MediaId("999"),
                            externalIds = mapOf(ProviderId("zenith:source") to id),
                            title = relatedTitle,
                        ),
                        title = relatedTitle,
                    ),
                ),
            )
        }

        override suspend fun getHomeSections(): ProviderResult<List<CatalogSection>> = ProviderResult.Success(emptyList())

        override suspend fun dispose() {}
    }

    private fun createRepo(registry: FakeProviderRegistry): AnimeRepository {
        val posterResolver = AnimePosterResolver(
            providerRegistry = registry,
            playerSettingsManager = playerSettingsManager,
            animeCacheDao = database.animeCacheDao(),
            appDispatchers = testDispatchers,
        )
        val sourceResolver = AnimeSourceResolver(
            playerSettingsManager = playerSettingsManager,
            providerRegistry = registry,
        )
        return AnimeRepository(
            sourceResolver = sourceResolver,
            providerRegistry = registry,
            playerSettingsManager = playerSettingsManager,
            bookmarkDao = database.bookmarkDao(),
            animeCacheDao = database.animeCacheDao(),
            animeFtsDao = database.animeFtsDao(),
            json = json,
            applicationScope = appScope,
            torrentSearcher = TorrentSearcher(playerSettingsManager, registry),
            appDispatchers = testDispatchers,
            cacheManager = cacheManager,
            posterResolver = posterResolver,
        )
    }

    @Test
    fun getAnimeDetails_afterSearchPreCache_fetchesFullDescriptionAndGenres() =
        runTest(testDispatcher) {
            val catalog = FakeCatalog(
                id = "catalog",
                detailsTitle = "Naruto",
                detailsDescription = "Full Naruto synopsis",
                relatedTitle = "Naruto Shippuden",
            )
            val registry = FakeProviderRegistry(listOf(catalog))
            playerSettingsManager.setMetadataProvider("catalog")
            advanceUntilIdle()
            val repo = createRepo(registry)

            // Search pre-caches summary item (description=null, genres=null)
            val searchResults = repo.searchAnimes("Naruto")
            assertEquals(1, searchResults.size)

            val details = repo.getAnimeDetails(9542)
            assertEquals(1, catalog.getDetailsCalls)
            assertEquals("Full Naruto synopsis", details.description)
            assertEquals(listOf("Adventure"), details.genres?.map { it.name })
        }

    @Test
    fun getAnimeDetails_andRelated_doNotCollideAcrossCatalogProviders() =
        runTest(testDispatcher) {
            val catalogA = FakeCatalog(
                id = "provider_c",
                detailsTitle = "Frieren",
                detailsDescription = "Frieren synopsis",
                relatedTitle = "Frieren OVA",
            )
            val catalogB = FakeCatalog(
                id = "altcatalog",
                detailsTitle = "Puttsun Make Love",
                detailsDescription = "Unrelated synopsis",
                relatedTitle = "Unrelated Related",
            )
            val registry = FakeProviderRegistry(listOf(catalogA, catalogB))
            val repo = createRepo(registry)

            playerSettingsManager.setMetadataProvider("provider_c")
            advanceUntilIdle()
            val detailsA = repo.getAnimeDetails(9542)
            val relatedA = repo.getRelatedAnimes(9542)
            assertEquals("Frieren", detailsA.russian)
            assertEquals("Frieren OVA", relatedA.firstOrNull()?.anime?.russian)

            playerSettingsManager.setMetadataProvider("altcatalog")
            advanceUntilIdle()
            val detailsB = repo.getAnimeDetails(9542)
            val relatedB = repo.getRelatedAnimes(9542)
            assertEquals("Puttsun Make Love", detailsB.russian)
            assertEquals("Unrelated Related", relatedB.firstOrNull()?.anime?.russian)
        }
}
