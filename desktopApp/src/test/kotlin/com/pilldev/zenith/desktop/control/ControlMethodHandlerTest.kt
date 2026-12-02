package com.pilldev.zenith.desktop.control

import androidx.compose.ui.awt.ComposeWindow
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.pilldev.zenith.data.repository.DefaultProviderRegistry
import com.pilldev.zenith.desktop.configureDesktopSystemProperties
import com.pilldev.zenith.domain.model.ArtifactDescriptor
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.InstalledProviderPackage
import com.pilldev.zenith.domain.model.ProviderCatalogEntry
import com.pilldev.zenith.domain.model.ProviderCatalogIndex
import com.pilldev.zenith.domain.model.ProviderPackageArchive
import com.pilldev.zenith.domain.model.ProviderPlatform
import com.pilldev.zenith.domain.model.ProviderSandboxState
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.ExtensionRepoRepository
import com.pilldev.zenith.domain.repository.ProviderCatalogRepository
import com.pilldev.zenith.domain.repository.ProviderLoader
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.awt.GraphicsEnvironment
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
public class ControlMethodHandlerTest {
    private class FakeAppDispatchers(
        dispatcher: CoroutineDispatcher = UnconfinedTestDispatcher(),
    ) : AppDispatchers {
        override val main: CoroutineDispatcher = dispatcher
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
        override val unconfined: CoroutineDispatcher = dispatcher
    }

    private class FakeProviderLoader : ProviderLoader {
        override val platform: ProviderPlatform = ProviderPlatform.DESKTOP
        override val sandboxState: ProviderSandboxState = ProviderSandboxState.AVAILABLE
        override val installingIds: StateFlow<Set<ProviderId>> = MutableStateFlow(emptySet())

        override suspend fun loadInstalled(): List<ZenithProvider> = emptyList()

        override suspend fun inspectInstalledPackages(): Either<DomainError, List<InstalledProviderPackage>> = emptyList<InstalledProviderPackage>().right()

        override suspend fun exportInstalledPackages(): Either<DomainError, List<ProviderPackageArchive>> = emptyList<ProviderPackageArchive>().right()

        override suspend fun installPackageArchive(
            expectedProviderId: ProviderId,
            bytes: ByteArray,
            sha256: String,
        ): Either<DomainError, ZenithProvider> = DomainError.NotFound("Not implemented").left()

        override suspend fun installFromUrl(
            downloadUrl: String,
            sha256: String,
        ): Either<DomainError, ZenithProvider> = DomainError.NotFound("Not implemented").left()

        override fun launchInstall(
            downloadUrl: String,
            sha256: String,
            providerId: ProviderId,
            onResult: ((Either<DomainError, ZenithProvider>) -> Unit)?,
        ) = Unit

        override suspend fun uninstall(id: ProviderId): Either<DomainError, Unit> = Unit.right()
    }

    private class FakeExtensionRepoRepository(
        initialRepos: List<String> = emptyList(),
    ) : ExtensionRepoRepository {
        private val _repositories = MutableStateFlow(initialRepos)
        override val repositories: StateFlow<List<String>> = _repositories.asStateFlow()

        override suspend fun addRepository(url: String): Boolean {
            val trimmed = url.trim()
            if (trimmed.isEmpty() || trimmed in _repositories.value) return false
            _repositories.value = _repositories.value + trimmed
            return true
        }

        override suspend fun removeRepository(url: String): Boolean {
            val trimmed = url.trim()
            if (trimmed !in _repositories.value) return false
            _repositories.value = _repositories.value.filterNot { it == trimmed }
            return true
        }

        override suspend fun getAllRepositories(): List<String> = _repositories.value
    }

    private class FakeProviderCatalogRepository(
        private val catalogs: Map<String, Either<DomainError, ProviderCatalogIndex>>,
    ) : ProviderCatalogRepository {
        override suspend fun fetchCatalog(indexUrl: String): Either<DomainError, ProviderCatalogIndex> {
            val missing = DomainError.Network("Unknown catalog URL: $indexUrl").left()
            return catalogs[indexUrl] ?: missing
        }
    }

    private fun createHandler(
        repoRepository: ExtensionRepoRepository = FakeExtensionRepoRepository(),
        catalogRepository: ProviderCatalogRepository = FakeProviderCatalogRepository(emptyMap()),
        getWindow: () -> ComposeWindow? = { null },
    ): ControlMethodHandler {
        val registry = DefaultProviderRegistry()
        val providerManager = ControlProviderManager(
            providerRegistry = registry,
            providerLoader = FakeProviderLoader(),
            extensionRepoRepository = repoRepository,
            providerCatalogRepository = catalogRepository,
        )
        return ControlMethodHandler(
            providerRegistry = registry,
            providerManager = providerManager,
            dispatchers = FakeAppDispatchers(),
            getThemeModeName = { "ZENITH" },
            getRootComponent = { null },
            getWindow = getWindow,
        )
    }

    @Test
    public fun testRepoAddAndRepoListDispatch() =
        runTest {
            val repoRepository = FakeExtensionRepoRepository()
            val handler = createHandler(repoRepository = repoRepository)
            val repoUrl = "https://example.com/providers/index.json"

            val addResponse = handler.handle(
                ControlRequest(
                    id = 1L,
                    method = "repo.add",
                    params = buildJsonObject { put("url", JsonPrimitive(repoUrl)) },
                ),
            )
            assertNull(addResponse.error)
            val addData = addResponse.result
                ?.jsonObject
                ?.get("data")
                ?.jsonObject
            assertNotNull(addData)
            assertEquals(true, addData["success"]?.jsonPrimitive?.booleanOrNull)
            assertEquals(repoUrl, addData["url"]?.jsonPrimitive?.content)

            val duplicateResponse = handler.handle(
                ControlRequest(
                    id = 2L,
                    method = "repo.add",
                    params = buildJsonObject { put("url", JsonPrimitive(repoUrl)) },
                ),
            )
            assertNull(duplicateResponse.error)
            val duplicateData = duplicateResponse.result
                ?.jsonObject
                ?.get("data")
                ?.jsonObject
            assertEquals(false, duplicateData?.get("success")?.jsonPrimitive?.booleanOrNull)

            val listResponse = handler.handle(ControlRequest(id = 3L, method = "repo.list"))
            assertNull(listResponse.error)
            val listData = listResponse.result
                ?.jsonObject
                ?.get("data")
                ?.jsonObject
            assertEquals(1, listData?.get("count")?.jsonPrimitive?.intOrNull)
            assertEquals(
                repoUrl,
                listData
                    ?.get("repositories")
                    ?.jsonArray
                    ?.firstOrNull()
                    ?.jsonPrimitive
                    ?.content
            )
        }

    @Test
    public fun testRepoFetchReturnsCatalogProvidersAndErrorStates() =
        runTest {
            val repoUrl = "https://example.com/providers/index.json"
            val failedUrl = "https://example.com/broken/index.json"
            val catalog = ProviderCatalogIndex(
                name = "Community Index",
                description = "Test catalog",
                providers = listOf(
                    ProviderCatalogEntry(
                        id = ProviderId("sample_catalog"),
                        name = "Sample Catalog",
                        version = "1.2.3",
                        capabilities = setOf(ProviderCapability.CATALOG),
                        description = "Provides anime metadata",
                        desktopArtifact = ArtifactDescriptor(
                            url = "https://example.com/providers/sample.zpk",
                            sha256 = "abc123",
                        ),
                    ),
                ),
            )
            val handler = createHandler(
                catalogRepository = FakeProviderCatalogRepository(
                    mapOf(
                        repoUrl to catalog.right(),
                        failedUrl to DomainError.Network("HTTP 503").left(),
                    ),
                ),
            )

            val okResponse = handler.handle(
                ControlRequest(
                    id = 10L,
                    method = "repo.fetch",
                    params = buildJsonObject { put("url", JsonPrimitive(repoUrl)) },
                ),
            )
            assertNull(okResponse.error)
            val okData = okResponse.result
                ?.jsonObject
                ?.get("data")
                ?.jsonObject
            assertNotNull(okData)
            assertEquals("ok", okData["status"]?.jsonPrimitive?.content)
            assertEquals("Community Index", okData["name"]?.jsonPrimitive?.content)
            assertEquals(1, okData["providersCount"]?.jsonPrimitive?.intOrNull)
            val providers = okData["providers"]?.jsonArray
            assertNotNull(providers)
            assertEquals(1, providers.size)
            val entry = providers.first().jsonObject
            assertEquals("sample_catalog", entry["id"]?.jsonPrimitive?.content)
            assertEquals("https://example.com/providers/sample.zpk", entry["artifactUrl"]?.jsonPrimitive?.content)
            assertEquals("abc123", entry["sha256"]?.jsonPrimitive?.content)

            val errResponse = handler.handle(
                ControlRequest(
                    id = 11L,
                    method = "repo.fetch",
                    params = buildJsonObject { put("url", JsonPrimitive(failedUrl)) },
                ),
            )
            assertNull(errResponse.error)
            val errData = errResponse.result
                ?.jsonObject
                ?.get("data")
                ?.jsonObject
            assertEquals("error", errData?.get("status")?.jsonPrimitive?.content)
            assertEquals("HTTP 503", errData?.get("error")?.jsonPrimitive?.content)

            val missingParamResponse = handler.handle(
                ControlRequest(
                    id = 12L,
                    method = "repo.fetch",
                    params = buildJsonObject { put("url", JsonPrimitive(42)) },
                ),
            )
            assertNotNull(missingParamResponse.error)
            assertTrue(missingParamResponse.error.contains("Missing 'url'"))
        }

    @Test
    public fun testWindowResizeValidationAndUnattachedWindow() =
        runTest {
            val handler = createHandler()

            val missingWidth = handler.handle(
                ControlRequest(
                    id = 20L,
                    method = "window.resize",
                    params = buildJsonObject { put("height", JsonPrimitive(900)) },
                ),
            )
            assertNotNull(missingWidth.error)
            assertTrue(missingWidth.error.contains("width"))

            val stringWidth = handler.handle(
                ControlRequest(
                    id = 21L,
                    method = "window.resize",
                    params = buildJsonObject {
                        put("width", JsonPrimitive("720"))
                        put("height", JsonPrimitive(900))
                    },
                ),
            )
            assertNotNull(stringWidth.error)
            assertTrue(stringWidth.error.contains("width"))

            val tooSmall = handler.handle(
                ControlRequest(
                    id = 22L,
                    method = "window.resize",
                    params = buildJsonObject {
                        put("width", JsonPrimitive(319))
                        put("height", JsonPrimitive(900))
                    },
                ),
            )
            assertNotNull(tooSmall.error)
            assertTrue(tooSmall.error.contains("320..3840"))

            val tooLarge = handler.handle(
                ControlRequest(
                    id = 23L,
                    method = "window.resize",
                    params = buildJsonObject {
                        put("width", JsonPrimitive(720))
                        put("height", JsonPrimitive(3841))
                    },
                ),
            )
            assertNotNull(tooLarge.error)
            assertTrue(tooLarge.error.contains("320..3840"))

            val noWindow = handler.handle(
                ControlRequest(
                    id = 24L,
                    method = "window.resize",
                    params = buildJsonObject {
                        put("width", JsonPrimitive(720))
                        put("height", JsonPrimitive(900))
                    },
                ),
            )
            assertNotNull(noWindow.error)
            assertTrue(noWindow.error.contains("ComposeWindow is not attached"))
        }

    @Test
    public fun testWindowResizeUpdatesAttachedComposeWindowBounds() =
        runTest {
            if (GraphicsEnvironment.isHeadless()) return@runTest

            var window: ComposeWindow? = null
            SwingUtilities.invokeAndWait {
                window = ComposeWindow().apply {
                    setSize(1280, 820)
                }
            }
            try {
                val handler = createHandler(getWindow = { window })
                val resizeResponse = handler.handle(
                    ControlRequest(
                        id = 30L,
                        method = "window.resize",
                        params = buildJsonObject {
                            put("width", JsonPrimitive(720))
                            put("height", JsonPrimitive(900))
                        },
                    ),
                )
                assertNull(resizeResponse.error)
                val data = resizeResponse.result
                    ?.jsonObject
                    ?.get("data")
                    ?.jsonObject
                assertNotNull(data)
                assertEquals(true, data["resized"]?.jsonPrimitive?.booleanOrNull)
                assertEquals(720, data["windowWidth"]?.jsonPrimitive?.intOrNull)
                assertEquals(900, data["windowHeight"]?.jsonPrimitive?.intOrNull)

                val bounds = data["windowBounds"]?.jsonObject
                assertNotNull(bounds)
                assertEquals(720, bounds["width"]?.jsonPrimitive?.intOrNull)
                assertEquals(900, bounds["height"]?.jsonPrimitive?.intOrNull)
                assertEquals(720, window?.width)
                assertEquals(900, window?.height)
            } finally {
                val created = window
                if (created != null) {
                    SwingUtilities.invokeAndWait { created.dispose() }
                }
            }
        }

    @Test
    public fun testConfigureDesktopSystemPropertiesSetsSlf4jAndLowPerfDefaults() {
        val keys = listOf(
            "compose.interop.blending",
            "slf4j.provider",
            "slf4j.internal.verbosity",
            "skiko.renderApi",
            "zenith.lowPerf",
        )
        val saved = keys.associateWith { System.getProperty(it) }
        try {
            keys.forEach { System.clearProperty(it) }
            configureDesktopSystemProperties(arrayOf("--low-perf"))

            assertEquals("true", System.getProperty("compose.interop.blending"))
            assertEquals("org.slf4j.helpers.NOP_FallbackServiceProvider", System.getProperty("slf4j.provider"))
            assertEquals("ERROR", System.getProperty("slf4j.internal.verbosity"))
            assertEquals("true", System.getProperty("zenith.lowPerf"))

            System.setProperty("slf4j.provider", "custom.Provider")
            System.clearProperty("zenith.lowPerf")
            configureDesktopSystemProperties(emptyArray())
            assertEquals("custom.Provider", System.getProperty("slf4j.provider"))
            assertFalse(System.getProperty("zenith.lowPerf").equals("true", ignoreCase = true))
        } finally {
            saved.forEach { (key, value) ->
                if (value == null) {
                    System.clearProperty(key)
                } else {
                    System.setProperty(key, value)
                }
            }
        }
    }
}
