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
import com.pilldev.zenith.provider.MediaSourceProvider
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderEpisode
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderMediaStream
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderVideoSource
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
import kotlin.test.assertTrue

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AnimeRepositorySourcesCacheTest {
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
        tempFile = File.createTempFile("sources_cache_prefs", ".json")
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

    private class FakeMediaProvider(
        private val id: String,
        private val translationName: String,
    ) : MediaSourceProvider {
        var getSourcesCalls = 0

        override val manifest = PluginManifest(
            id = ProviderId(id),
            name = id,
            version = "1.0.0",
            capabilities = setOf(ProviderCapability.MEDIA_SOURCE),
        )

        override suspend fun getSources(mediaRef: MediaRef): ProviderResult<List<ProviderVideoSource>> {
            getSourcesCalls++
            return ProviderResult.Success(
                listOf(
                    ProviderVideoSource(
                        name = translationName,
                        translationName = translationName,
                        episodes = listOf(ProviderEpisode(number = 1, url = "https://$id.test/ep1.m3u8", providerId = ProviderId(id))),
                    ),
                ),
            )
        }

        override suspend fun resolveStream(episode: ProviderEpisode): ProviderResult<List<ProviderMediaStream>> = ProviderResult.Success(emptyList())

        override suspend fun dispose() = Unit
    }

    @Test
    fun `getSources invalidates cache when active streaming providers change`() =
        runTest(testDispatcher) {
            val alpha = FakeMediaProvider("provider_alpha", "Alpha Dub")
            val beta = FakeMediaProvider("provider_beta", "Beta Dub")
            val registry = FakeProviderRegistry(listOf(alpha, beta))
            val sourceResolver = AnimeSourceResolver(playerSettingsManager, registry)
            val repository = AnimeRepository(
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
                posterResolver =
                    AnimePosterResolver(
                        providerRegistry = registry,
                        playerSettingsManager = playerSettingsManager,
                        animeCacheDao = database.animeCacheDao(),
                        appDispatchers = testDispatchers,
                    ),
            )

            playerSettingsManager.setActiveStreamingSources(setOf("provider_alpha", "provider_beta"))
            advanceUntilIdle()

            val first = repository.getSources(54856, "Horimiya", null)
            assertEquals(setOf("provider_alpha", "provider_beta"), first.sources.map { it.providerId.value }.toSet())
            assertEquals(1, alpha.getSourcesCalls)
            assertEquals(1, beta.getSourcesCalls)

            val cached = repository.getSources(54856, "Horimiya", null)
            assertEquals(2, cached.sources.size)
            assertEquals(1, alpha.getSourcesCalls)
            assertEquals(1, beta.getSourcesCalls)

            playerSettingsManager.setActiveStreamingSources(setOf("provider_beta"))
            advanceUntilIdle()

            val afterDisable = repository.getSources(54856, "Horimiya", null)
            assertEquals(listOf("provider_beta"), afterDisable.sources.map { it.providerId.value })
            assertEquals(1, alpha.getSourcesCalls)
            assertEquals(2, beta.getSourcesCalls)

            playerSettingsManager.setActiveStreamingSources(emptySet())
            advanceUntilIdle()

            val emptyResult = repository.getSources(54856, "Horimiya", null)
            assertTrue(emptyResult.sources.isEmpty())
        }
}
