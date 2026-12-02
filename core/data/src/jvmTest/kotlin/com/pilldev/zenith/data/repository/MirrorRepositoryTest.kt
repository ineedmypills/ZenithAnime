package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderMirrorSpec
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MirrorRepositoryTest {
    private val testDispatcher = StandardTestDispatcher()
    private val testDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private lateinit var database: ZenithDatabase
    private lateinit var dao: ZenithSettingsDao

    private val testMirrors = listOf(
        ProviderMirrorSpec("https://mirror-offline.example.org/", "mirror-offline.example.org"),
        ProviderMirrorSpec("https://example.com/", "example.com"),
    )
    private val fakeProvider = object : ZenithProvider {
        override val manifest: PluginManifest = PluginManifest(
            id = ProviderId("ProviderE"),
            name = "ProviderE",
            version = "1.0.0",
            capabilities = setOf(ProviderCapability.MEDIA_SOURCE),
            mirrors = testMirrors,
        )

        override suspend fun dispose() {}
    }
    private val registry = DefaultProviderRegistry(listOf(fakeProvider))

    @Before
    fun setup() {
        database = createInMemoryTestDatabase()
        dao = database.settingsDao()
    }

    @org.junit.After
    fun teardown() {
        database.close()
    }

    private fun createRepository(
        mockEngine: MockEngine,
        scope: CoroutineScope
    ): MirrorRepositoryImpl {
        val client = HttpClient(mockEngine)
        return MirrorRepositoryImpl(
            httpClient = client,
            settingsDao = dao,
            appDispatchers = testDispatchers,
            applicationScope = scope,
            providerRegistry = registry,
        )
    }

    @Test
    fun isAutoMirror_defaultsToTrue_andUpdatesStateFlow() =
        runTest(testDispatcher) {
            val mockEngine = MockEngine { respond("OK", HttpStatusCode.OK) }
            val repository = createRepository(mockEngine, this)

            assertTrue(repository.isAutoMirror("ProviderE").value)

            repository.setAutoMirror("ProviderE", false)
            assertFalse(repository.isAutoMirror("ProviderE").value)

            repository.setAutoMirror("ProviderE", true)
            assertTrue(repository.isAutoMirror("ProviderE").value)
        }

    @Test
    fun manualMirror_persistsAndOverridesEffectiveMirrorWhenAutoDisabled() =
        runTest(testDispatcher) {
            val mockEngine = MockEngine { respond("OK", HttpStatusCode.OK) }
            val repository = createRepository(mockEngine, this)

            repository.setAutoMirror("ProviderE", false)
            repository.setManualMirror("ProviderE", "https://example.com/")

            assertEquals("https://example.com/", repository.getManualMirror("ProviderE").value)
            assertEquals("https://example.com/", repository.getEffectiveMirror("ProviderE"))

            repository.setManualMirror("ProviderE", null)
            assertEquals(null, repository.getManualMirror("ProviderE").value)
        }

    @Test
    fun mirrorPreferences_useProviderNeutralKeysWithoutLegacyProviderAliases() =
        runTest(testDispatcher) {
            val repository = createRepository(MockEngine { respond("OK", HttpStatusCode.OK) }, this)

            repository.setManualMirror("community.provider", "https://mirror.example/")
            repository.setAutoMirror("community.provider", false)

            assertEquals("https://mirror.example/", dao.getString("mirror_manual_community.provider"))
            assertFalse(dao.getBoolean("mirror_auto_community.provider", default = true))
            assertEquals("", dao.getString("providerA_base_url", default = ""))
            assertEquals("", dao.getString("trackerB_base_url", default = ""))
        }

    @Test
    fun probeMirrors_evaluatesMirrorsAndSortsOnlineFirst() =
        runTest(testDispatcher) {
            val mockEngine = MockEngine { request ->
                if (request.url.toString().contains("example.com")) {
                    respond("OK", HttpStatusCode.OK)
                } else {
                    respond("Error", HttpStatusCode.InternalServerError)
                }
            }
            val repository = createRepository(mockEngine, this)

            val results = repository.probeMirrors("ProviderE", forceRefresh = true)
            assertEquals(2, results.size)

            val first = results.first()
            assertTrue(first.isOnline)
            assertTrue(first.url.contains("example.com"))

            val second = results.last()
            assertFalse(second.isOnline)
            assertTrue(second.url.contains("mirror-offline.example.org"))
        }

    @Test
    fun getEffectiveMirror_inAutoMode_picksFastestOnlineMirror() =
        runTest(testDispatcher) {
            val mockEngine = MockEngine { request ->
                if (request.url.toString().contains("example.com")) {
                    respond("OK", HttpStatusCode.OK)
                } else {
                    respond("Dead", HttpStatusCode.ServiceUnavailable)
                }
            }
            val repository = createRepository(mockEngine, this)

            val effective = repository.getEffectiveMirror("ProviderE")
            assertEquals("https://example.com/", effective)
        }

    @Test
    fun probeMirrors_respectsCacheTTL() =
        runTest(testDispatcher) {
            var callCount = 0
            val mockEngine = MockEngine {
                callCount++
                respond("OK", HttpStatusCode.OK)
            }
            val repository = createRepository(mockEngine, this)

            repository.probeMirrors("ProviderE", forceRefresh = false)
            val initialCalls = callCount
            assertTrue(initialCalls > 0)

            // Second probe without forceRefresh should return cached results without additional network calls
            val cached = repository.probeMirrors("ProviderE", forceRefresh = false)
            assertNotNull(cached)
            assertEquals(initialCalls, callCount)
        }
}
