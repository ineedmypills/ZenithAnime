package com.pilldev.zenith.data.loader

import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.data.quickjs.DefaultQuickJsRuntimePool
import com.pilldev.zenith.data.quickjs.QuickJsPoolConfig
import com.pilldev.zenith.data.repository.DefaultProviderRegistry
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.ProviderSandboxState
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.domain.testing.FakeProviderSettingsRepository
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderSdkInfo
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.ByteString.Companion.toByteString
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DefaultProviderLoaderTest {
    private val testDispatcher = StandardTestDispatcher()
    private val testDispatchers = object : AppDispatchers {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
        override val unconfined: CoroutineDispatcher = testDispatcher
    }
    private lateinit var tempDir: File
    private lateinit var fakeContext: PlatformContext
    private lateinit var providerRegistry: DefaultProviderRegistry
    private lateinit var settingsRepository: FakeProviderSettingsRepository
    private lateinit var quickJsPool: DefaultQuickJsRuntimePool

    private class DummyProvider(
        id: String = "dynamic_test",
        name: String = "Dynamic Test",
        hosts: List<String> = emptyList(),
        caps: Set<ProviderCapability> = setOf(ProviderCapability.MEDIA_SOURCE),
    ) : ZenithProvider {
        override val manifest: PluginManifest = PluginManifest(
            id = ProviderId(id),
            name = name,
            version = "1.0.0",
            capabilities = caps,
            hosts = hosts,
        )

        override suspend fun dispose() {}
    }

    @Before
    fun setup() {
        tempDir = Files.createTempDirectory("zenith_loader_test").toFile()
        fakeContext = object : PlatformContext() {}
        System.setProperty("user.home", tempDir.absolutePath)
        providerRegistry = DefaultProviderRegistry()
        settingsRepository = FakeProviderSettingsRepository()
        quickJsPool = DefaultQuickJsRuntimePool(
            appDispatchers = testDispatchers,
            config = QuickJsPoolConfig(reapIntervalMillis = 0L),
        )
    }

    @After
    fun tearDown() {
        quickJsPool.close()
        tempDir.deleteRecursively()
    }

    private fun createLoader(
        httpClient: HttpClient = HttpClient(MockEngine { respond("") }),
        providerRegistry: DefaultProviderRegistry = this.providerRegistry,
        providerToReturn: ZenithProvider? = null,
        sandboxState: ProviderSandboxState = ProviderSandboxState.AVAILABLE,
        playerSettings: FakePlayerSettingsRepository? = null,
        customFactory: ((PluginManifest, String) -> ZenithProvider)? = null,
    ): DefaultProviderLoader {
        val factory = customFactory ?: { manifest, _ ->
            providerToReturn ?: DummyProvider(manifest.id.value, manifest.name, manifest.hosts, manifest.capabilities)
        }
        return DefaultProviderLoader(
            platformContext = fakeContext,
            quickJsRuntimePool = quickJsPool,
            providerRegistry = providerRegistry,
            httpClient = httpClient,
            appDispatchers = testDispatchers,
            settingsRepository = settingsRepository,
            playerSettingsRepository = playerSettings,
            _sandboxState = sandboxState,
            customProviderFactory = factory,
        )
    }

    @Test
    fun loadInstalledIgnoresUnsignedLegacyProviderBinaries() =
        runTest(testDispatcher) {
            val extensionsDir = File(tempDir, ".zenith/extensions")
            extensionsDir.mkdirs()
            val jarFile = File(extensionsDir, "sample.jar")
            jarFile.writeBytes(byteArrayOf(1, 2, 3))

            val dummy = DummyProvider("sample_plugin", "Sample Plugin")
            val httpClient = HttpClient(MockEngine { respond("") })

            val loader = createLoader(
                httpClient = httpClient,
                providerToReturn = dummy,
            )

            val loaded = loader.loadInstalled()
            assertTrue(loaded.isEmpty())
            assertEquals(null, providerRegistry.getProvider(ProviderId("sample_plugin")))
        }

    @Test
    fun installFromUrlRejectsUnsignedJar() =
        runTest(testDispatcher) {
            val testContent = "dummy_jar_content".toByteArray()
            val sha256 = testContent.toByteString().sha256().hex()

            val mockEngine = MockEngine { request ->
                if (request.url.toString() == "https://example.com/plugin.jar") {
                    respond(testContent, HttpStatusCode.OK)
                } else {
                    respond("", HttpStatusCode.NotFound)
                }
            }
            val httpClient = HttpClient(mockEngine)
            val dummy = DummyProvider("remote_plugin", "Remote Plugin")

            val loader = createLoader(
                httpClient = httpClient,
                providerToReturn = dummy,
            )

            val result = loader.installFromUrl(
                downloadUrl = "https://example.com/plugin.jar",
                sha256 = sha256,
            )

            assertTrue(result.isLeft())
            assertIs<DomainError.Security>(result.leftOrNull())
            assertEquals(null, providerRegistry.getProvider(ProviderId("remote_plugin")))
        }

    @Test
    fun providerPackagesAreNotDownloadedOrLoadedWithoutSandbox() =
        runTest(testDispatcher) {
            var requestCount = 0
            val httpClient = HttpClient(
                MockEngine {
                    requestCount++
                    respond("", HttpStatusCode.OK)
                },
            )
            val loader = createLoader(
                httpClient = httpClient,
                providerToReturn = DummyProvider("blocked_provider"),
                sandboxState = ProviderSandboxState.UNAVAILABLE,
            )

            val installResult = loader.installFromUrl(
                downloadUrl = "https://example.com/provider.zpk",
                sha256 = "",
            )
            val extensionsDir = File(tempDir, ".zenith/extensions")
            extensionsDir.mkdirs()
            File(extensionsDir, "previously_installed.zpk").writeBytes(byteArrayOf(1, 2, 3))
            val loaded = loader.loadInstalled()

            assertIs<DomainError.Security>(installResult.leftOrNull())
            assertTrue(loaded.isEmpty())
            assertEquals(0, requestCount)
            assertEquals(null, providerRegistry.getProvider(ProviderId("blocked_provider")))
        }

    @Test
    fun installedPackagesRemainInspectableWithoutExecutingWhenSandboxIsUnavailable() =
        runTest(testDispatcher) {
            val extensionsDir = File(tempDir, ".zenith/extensions")
            extensionsDir.mkdirs()
            val manifest = PluginManifest(
                id = ProviderId("blocked_inventory_provider"),
                name = "Blocked Inventory Provider",
                version = "0.1.0",
                sdkVersion = ProviderSdkInfo.VERSION,
                capabilities = setOf(ProviderCapability.MEDIA_SOURCE),
            )
            val packageBytes = ZpkPackager()
                .pack(manifest = manifest, jsBytes = "console.log(1)".encodeToByteArray())
                .getOrNull() ?: error("Package creation failed")
            File(extensionsDir, "blocked_inventory_provider.zpk").writeBytes(packageBytes)
            val loader = createLoader(
                providerToReturn = DummyProvider("blocked_inventory_provider"),
                sandboxState = ProviderSandboxState.UNAVAILABLE,
            )

            val inspected = loader.inspectInstalledPackages()
            val loaded = loader.loadInstalled()

            assertTrue(inspected.isRight())
            assertEquals(manifest, inspected.getOrNull()?.single()?.manifest)
            assertTrue(loaded.isEmpty())
            assertEquals(null, providerRegistry.getProvider(manifest.id))
            assertTrue(loader.uninstall(manifest.id).isRight())
            assertFalse(File(extensionsDir, "blocked_inventory_provider.zpk").exists())
        }

    @Test
    fun installFromUrlFailsOnChecksumMismatch() =
        runTest(testDispatcher) {
            val testContent = "corrupt_data".toByteArray()
            val invalidSha256 = "0000000000000000000000000000000000000000000000000000000000000000"

            val mockEngine = MockEngine { respond(testContent, HttpStatusCode.OK) }
            val httpClient = HttpClient(mockEngine)

            val loader = createLoader(
                httpClient = httpClient,
                providerToReturn = DummyProvider(),
            )

            val result = loader.installFromUrl(
                downloadUrl = "https://example.com/plugin.zpk",
                sha256 = invalidSha256,
            )

            assertTrue(result.isLeft())
            val error = result.leftOrNull()
            assertIs<DomainError.Storage>(error)
            assertTrue(error.message.contains("SHA-256 checksum mismatch"))
        }

    @Test
    fun installUnsignedZpkLoadsAndPersistsProviderPackage() =
        runTest(testDispatcher) {
            val jsBytes = "console.log(1)".encodeToByteArray()
            val zpkBytes = ZpkPackager()
                .pack(
                    manifest = PluginManifest(
                        id = ProviderId("unsigned_plugin"),
                        name = "Unsigned Plugin",
                        version = "1.0.0",
                        hosts = listOf("signed.example.com"),
                    ),
                    jsBytes = jsBytes,
                ).getOrNull() ?: error("Package creation failed")

            val mockEngine = MockEngine {
                respond(zpkBytes, HttpStatusCode.OK)
            }
            val dummy = DummyProvider("unsigned_plugin", "Unsigned Plugin", listOf("signed.example.com"))
            val loader = createLoader(
                httpClient = HttpClient(mockEngine),
                providerToReturn = dummy,
            )

            val result = loader.installFromUrl(
                downloadUrl = "https://example.com/plugin.zpk",
                sha256 = "",
            )
            assertTrue(result.isRight())
            assertEquals(ProviderId("unsigned_plugin"), result.getOrNull()?.manifest?.id)
            assertTrue(File(tempDir, ".zenith/extensions").listFiles().orEmpty().any { it.extension == "zpk" })
        }

    @Test
    fun reinstallingProviderReplacesOldPackageAndLoadsOnlyOneAfterRestart() =
        runTest(testDispatcher) {
            fun packageBytes(
                version: String,
                binary: String,
            ): ByteArray =
                ZpkPackager()
                    .pack(
                        manifest = PluginManifest(
                            id = ProviderId("reinstall_provider"),
                            name = "Reinstall Provider",
                            version = version,
                            sdkVersion = ProviderSdkInfo.VERSION,
                        ),
                        jsBytes = binary.encodeToByteArray(),
                    ).getOrNull() ?: error("Package creation failed")

            var responseBytes = packageBytes("1.0.0", "old binary")
            val httpClient = HttpClient(MockEngine { respond(responseBytes, HttpStatusCode.OK) })
            val dummy = DummyProvider("reinstall_provider")
            val loader = createLoader(
                httpClient = httpClient,
                providerToReturn = dummy,
            )

            assertTrue(loader.installFromUrl("https://example.com/provider.zpk", "").isRight())
            responseBytes = packageBytes("1.1.0", "new binary")
            assertTrue(loader.installFromUrl("https://example.com/provider.zpk", "").isRight())

            val extensionsDir = File(tempDir, ".zenith/extensions")
            assertEquals(1, extensionsDir.listFiles().orEmpty().count { it.extension == "zpk" })
            assertEquals(1, providerRegistry.providers.value.count { it.manifest.id == ProviderId("reinstall_provider") })

            val restartedRegistry = DefaultProviderRegistry()
            val restartedLoader = createLoader(
                providerRegistry = restartedRegistry,
                providerToReturn = DummyProvider("reinstall_provider"),
            )

            val loaded = restartedLoader.loadInstalled()
            assertEquals(1, loaded.size)
            assertEquals(ProviderId("reinstall_provider"), loaded.single().manifest.id)
        }

    @Test
    fun loadInstalledKeepsNewestDuplicatePackageForProviderId() =
        runTest(testDispatcher) {
            val extensionsDir = File(tempDir, ".zenith/extensions")
            extensionsDir.mkdirs()

            fun packageBytes(version: String): ByteArray =
                ZpkPackager()
                    .pack(
                        manifest = PluginManifest(
                            id = ProviderId("duplicate_provider"),
                            name = "Duplicate Provider",
                            version = version,
                            sdkVersion = ProviderSdkInfo.VERSION,
                        ),
                        jsBytes = version.encodeToByteArray(),
                    ).getOrNull() ?: error("Package creation failed")

            val olderPackage = File(extensionsDir, "duplicate_provider_older.zpk")
            val newerPackage = File(extensionsDir, "duplicate_provider_newer.zpk")
            olderPackage.writeBytes(packageBytes("1.0.0"))
            newerPackage.writeBytes(packageBytes("1.1.0"))
            olderPackage.setLastModified(1_000L)
            newerPackage.setLastModified(2_000L)

            val loadedManifests = mutableListOf<PluginManifest>()
            val loader = createLoader(
                customFactory = { manifest, _ ->
                    loadedManifests.add(manifest)
                    DummyProvider("duplicate_provider")
                },
            )

            val loaded = loader.loadInstalled()

            assertEquals(1, loaded.size)
            assertEquals(ProviderId("duplicate_provider"), loaded.single().manifest.id)
            assertEquals(2, loadedManifests.size)
            assertEquals("1.1.0", loadedManifests.last().version)
            assertEquals(
                listOf("duplicate_provider_newer.zpk"),
                extensionsDir
                    .listFiles()
                    .orEmpty()
                    .filter { it.extension == "zpk" }
                    .map { it.name },
            )
        }

    @Test
    fun incompatibleSdkPackagesAreRejectedBeforeClassLoading() =
        runTest(testDispatcher) {
            val packageBytes = ZpkPackager()
                .pack(
                    manifest = PluginManifest(
                        id = ProviderId("future_sdk_provider"),
                        name = "Future SDK Provider",
                        version = "1.0.0",
                        sdkVersion = "999.0",
                    ),
                    jsBytes = "provider binary".encodeToByteArray(),
                ).getOrNull() ?: error("Package creation failed")
            val loadedManifests = mutableListOf<PluginManifest>()
            val loader = createLoader(
                httpClient = HttpClient(MockEngine { respond(packageBytes, HttpStatusCode.OK) }),
                customFactory = { manifest, _ ->
                    loadedManifests.add(manifest)
                    DummyProvider("future_sdk_provider")
                },
            )

            val installResult = loader.installFromUrl(
                downloadUrl = "https://example.com/future-sdk.zpk",
                sha256 = packageBytes.toByteString().sha256().hex(),
            )
            val incompatibility = installResult.leftOrNull()
            assertIs<DomainError.ProviderSdkIncompatible>(incompatibility)
            assertEquals("999.0", incompatibility.providerSdkVersion)
            assertEquals(ProviderSdkInfo.VERSION, incompatibility.supportedSdkVersion)
            assertTrue(loadedManifests.isEmpty())

            val extensionsDir = File(tempDir, ".zenith/extensions")
            extensionsDir.mkdirs()
            File(extensionsDir, "future_sdk_provider.zpk").writeBytes(packageBytes)
            assertTrue(loader.loadInstalled().isEmpty())
            assertTrue(loadedManifests.isEmpty())
        }

    @Test
    fun exportInstalledPackagesPreservesArchiveBytesChecksumAndModificationTime() =
        runTest(testDispatcher) {
            val extensionsDir = File(tempDir, ".zenith/extensions")
            extensionsDir.mkdirs()
            val packageBytes = ZpkPackager()
                .pack(
                    manifest = PluginManifest(
                        id = ProviderId("backup_provider"),
                        name = "Backup Provider",
                        version = "1.0.0",
                        sdkVersion = ProviderSdkInfo.VERSION,
                    ),
                    jsBytes = "provider binary".encodeToByteArray(),
                ).getOrNull() ?: error("Package creation failed")
            val modifiedAtMillis = 1_700_000_000_000L
            val packageFile = File(extensionsDir, "backup_provider.zpk")
            packageFile.writeBytes(packageBytes)
            assertTrue(packageFile.setLastModified(modifiedAtMillis))

            val loader = createLoader()

            val result = loader.exportInstalledPackages()
            assertTrue(result.isRight())
            val archive = result.getOrNull()?.singleOrNull() ?: error("Expected one exported package")
            assertEquals(ProviderId("backup_provider"), archive.providerId)
            assertEquals(packageBytes.toByteString().sha256().hex(), archive.sha256)
            assertContentEquals(packageBytes, archive.bytes)
            assertEquals(modifiedAtMillis, archive.modifiedAtMillis)
        }

    @Test
    fun exportInstalledPackagesFailsWhenArchiveLimitIsExceeded() =
        runTest(testDispatcher) {
            val extensionsDir = File(tempDir, ".zenith/extensions")
            extensionsDir.mkdirs()
            val oversizedPackage = File(extensionsDir, "oversized.zpk")
            assertTrue(oversizedPackage.createNewFile())
            java.io.RandomAccessFile(oversizedPackage, "rw").use {
                it.setLength(128L * 1024 * 1024 + 1)
            }

            val loader = createLoader()

            val error = loader.exportInstalledPackages().leftOrNull()
            assertIs<DomainError.Storage>(error)
            assertTrue(error.message.contains("128 MiB Google Drive backup limit"))
        }

    @Test
    fun loadInstalledHandlesReadOnlyExtractedBinaryAndAutoActivates() =
        runTest(testDispatcher) {
            val extensionsDir = File(tempDir, ".zenith/extensions")
            extensionsDir.mkdirs()

            val jsBytes = byteArrayOf(10, 20, 30)
            val manifest = PluginManifest(
                id = ProviderId("my_catalog"),
                name = "My Catalog",
                version = "1.0.0",
                capabilities = setOf(ProviderCapability.CATALOG),
                hosts = listOf("catalog.example.com"),
            )
            val packageBytes = ZpkPackager()
                .pack(
                    manifest = manifest,
                    jsBytes = jsBytes,
                ).getOrNull() ?: error("Package creation failed")
            val zpkFile = File(extensionsDir, "my_catalog.zpk")
            zpkFile.writeBytes(packageBytes)

            val extractedBinary = File(extensionsDir, "my_catalog_extracted_index.js")
            extractedBinary.writeBytes(byteArrayOf(30, 20, 10))
            extractedBinary.setReadOnly()

            val dummyCatalog = DummyProvider("my_catalog", "My Catalog", caps = setOf(ProviderCapability.CATALOG))
            val fakeSettings = FakePlayerSettingsRepository()

            val loader = createLoader(
                providerToReturn = dummyCatalog,
                playerSettings = fakeSettings,
            )

            val loaded = loader.loadInstalled()
            assertEquals(1, loaded.size)
            assertEquals(ProviderId("my_catalog"), loaded.first().manifest.id)
            assertEquals("my_catalog", fakeSettings.metadataProvider.value)
            assertContentEquals(jsBytes, extractedBinary.readBytes())
        }
}
