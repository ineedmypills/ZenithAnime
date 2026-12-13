package com.pilldev.zenith.data.loader

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.data.filesDir
import com.pilldev.zenith.data.isAndroid
import com.pilldev.zenith.data.quickjs.QuickJsRuntimePool
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.InstalledProviderPackage
import com.pilldev.zenith.domain.model.ProviderPackageArchive
import com.pilldev.zenith.domain.model.ProviderPlatform
import com.pilldev.zenith.domain.model.ProviderSandboxState
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.MirrorRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderLoader
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.domain.repository.ProviderSettingsRepository
import com.pilldev.zenith.provider.StreamExtractorRegistry
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderId
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.utils.io.cancel
import io.ktor.utils.io.readTo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import me.tatarka.inject.annotations.Inject
import okio.ByteString.Companion.toByteString
import okio.FileSystem
import okio.Path

private const val MAX_DOWNLOADED_PACKAGE_BYTES = 256L * 1024 * 1024
private const val DOWNLOAD_BUFFER_BYTES = 64L * 1024

@Inject
public class DefaultProviderLoader(
    private val platformContext: PlatformContext,
    private val quickJsRuntimePool: QuickJsRuntimePool,
    private val providerRegistry: ProviderRegistry,
    private val httpClient: HttpClient,
    private val appDispatchers: AppDispatchers,
    private val settingsRepository: ProviderSettingsRepository,
    private val mirrorRepository: MirrorRepository? = null,
    private val streamExtractorRegistry: StreamExtractorRegistry? = null,
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
    private val zpkPackageParser: ZpkPackageParser = ZpkPackageParser(fileSystem),
    private val playerSettingsRepository: PlayerSettingsRepository? = null,
    private val _sandboxState: ProviderSandboxState = ProviderSandboxState.AVAILABLE,
    private val customProviderFactory: ((PluginManifest, String) -> ZenithProvider)? = null,
) : ProviderLoader {
    override val platform: ProviderPlatform
        get() = if (platformContext.isAndroid) ProviderPlatform.ANDROID else ProviderPlatform.DESKTOP
    override val sandboxState: ProviderSandboxState
        get() = _sandboxState

    private val loaderScope = CoroutineScope(SupervisorJob() + appDispatchers.io)
    private val _installingIds = MutableStateFlow<Set<ProviderId>>(emptySet())
    override val installingIds: StateFlow<Set<ProviderId>> = _installingIds.asStateFlow()

    override fun launchInstall(
        downloadUrl: String,
        sha256: String,
        providerId: ProviderId,
        onResult: ((Either<DomainError, ZenithProvider>) -> Unit)?,
    ) {
        _installingIds.update { it + providerId }
        loaderScope.launch {
            val result = try {
                installFromUrl(downloadUrl, sha256)
            } finally {
                _installingIds.update { it - providerId }
            }
            onResult?.invoke(result)
        }
    }

    private val logger = Logger.withTag("ProviderLoader")
    private val mutex = Mutex()
    private val installedFiles = mutableMapOf<ProviderId, Path>()
    private val packageFiles = ProviderPackageFiles(fileSystem)
    private val packageInstaller = ProviderPackageInstaller(
        platformContext = platformContext,
        quickJsRuntimePool = quickJsRuntimePool,
        settingsRepository = settingsRepository,
        mirrorRepository = mirrorRepository,
        streamExtractorRegistry = streamExtractorRegistry,
        httpClient = httpClient,
        fileSystem = fileSystem,
        packageParser = zpkPackageParser,
        packageFiles = packageFiles,
        sandboxState = _sandboxState,
        customProviderFactory = customProviderFactory,
    )
    private val packageArchiveStore = ProviderPackageArchiveStore(
        platformContext = platformContext,
        appDispatchers = appDispatchers,
        fileSystem = fileSystem,
        packageParser = zpkPackageParser,
    )
    private val packageInventoryStore = ProviderPackageInventoryStore(
        appDispatchers = appDispatchers,
        fileSystem = fileSystem,
        packageParser = zpkPackageParser,
    )

    private val extensionsDir: Path
        get() = platformContext.filesDir / "extensions"

    override suspend fun loadInstalled(): List<ZenithProvider> =
        withContext(appDispatchers.io) {
            if (sandboxState != ProviderSandboxState.AVAILABLE) {
                logger.w { "Provider loading disabled because isolated execution is unavailable" }
                return@withContext emptyList()
            }
            mutex.withLock {
                val dir = extensionsDir
                if (!fileSystem.exists(dir)) {
                    fileSystem.createDirectories(dir)
                    return@withContext emptyList()
                }

                val files = runCatching { fileSystem.list(dir) }.getOrDefault(emptyList())
                val zpkFiles = files
                    .filter { it.name.endsWith(".zpk", ignoreCase = true) }
                    .sortedBy { fileSystem.metadataOrNull(it)?.lastModifiedAtMillis ?: 0L }
                logger.i { "Scanning $dir for installed providers: found ${zpkFiles.size} .zpk packages" }
                val legacyFiles = files.filter { path ->
                    val name = path.name.lowercase()
                    (name.endsWith(".jar") || name.endsWith(".apk") || name.endsWith(".dex")) &&
                        !name.contains("_extracted_")
                }
                if (legacyFiles.isNotEmpty()) {
                    logger.w { "Ignoring unsigned legacy provider binaries: ${legacyFiles.joinToString()}" }
                }

                val allLoaded = linkedMapOf<ProviderId, ZenithProvider>()
                for (file in zpkFiles) {
                    logger.d { "Loading providers from file: $file" }
                    val providers = packageInstaller.loadInstalled(file, extensionsDir)
                    for (provider in providers) {
                        installedFiles[provider.manifest.id] = file
                        (providerRegistry as? com.pilldev.zenith.data.repository.DefaultProviderRegistry)
                            ?.registerAssetsDir(provider.manifest.id, extensionsDir / "${provider.manifest.id.value}_assets")
                        allLoaded[provider.manifest.id] = provider
                        ProviderAutoActivator.activate(provider, playerSettingsRepository)
                        logger.i { "Loaded dynamic provider: ${provider.manifest.id} (${provider.manifest.name})" }
                    }
                }
                providerRegistry.registerAll(allLoaded.values.toList())
                for ((id, _) in allLoaded) {
                    installedFiles[id]?.let { installedFile ->
                        packageInstaller.removePreviousPackages(extensionsDir, id, installedFile)
                    }
                }
                allLoaded.values.toList()
            }
        }

    override suspend fun exportInstalledPackages(): Either<DomainError, List<ProviderPackageArchive>> =
        mutex.withLock {
            packageArchiveStore.export(extensionsDir)
        }

    override suspend fun inspectInstalledPackages(): Either<DomainError, List<InstalledProviderPackage>> = mutex.withLock { packageInventoryStore.inspect(extensionsDir) }

    override suspend fun installPackageArchive(
        expectedProviderId: ProviderId,
        bytes: ByteArray,
        sha256: String,
    ): Either<DomainError, ZenithProvider> {
        if (sha256.isBlank()) {
            return DomainError.Security("Provider package checksum is required for cloud restore").left()
        }
        return installPackageBytes(bytes, sha256, expectedProviderId)
    }

    override suspend fun installFromUrl(
        downloadUrl: String,
        sha256: String,
    ): Either<DomainError, ZenithProvider> =
        withContext(appDispatchers.io) {
            if (sandboxState != ProviderSandboxState.AVAILABLE) {
                logger.w { "Cannot install provider from $downloadUrl: sandbox unavailable ($sandboxState)" }
                return@withContext sandboxUnavailableError().left()
            }
            val packageUrl = downloadUrl.substringBefore('?').substringBefore('#')
            if (!packageUrl.endsWith(".zpk", ignoreCase = true)) {
                logger.w { "Provider download rejected for $downloadUrl: only .zpk packages are supported" }
                return@withContext DomainError.Security("Only .zpk provider packages can be installed").left()
            }
            val dir = extensionsDir
            if (!fileSystem.exists(dir)) {
                fileSystem.createDirectories(dir)
            }

            logger.d { "Downloading provider from: $downloadUrl" }
            val bytes = try {
                val response = httpClient.get(downloadUrl)
                if (response.status.value !in 200..299) {
                    logger.w { "Provider download failed with HTTP ${response.status.value} from $downloadUrl" }
                    return@withContext DomainError
                        .Network(
                            "Provider download failed with HTTP ${response.status.value}",
                            httpCode = response.status.value,
                        ).left()
                }
                val contentLength = response.headers[HttpHeaders.ContentLength]?.toLongOrNull()
                if (contentLength != null && contentLength > MAX_DOWNLOADED_PACKAGE_BYTES) {
                    logger.w { "Provider package from $downloadUrl exceeds size limit: $contentLength > $MAX_DOWNLOADED_PACKAGE_BYTES" }
                    response.bodyAsChannel().cancel()
                    return@withContext DomainError.Storage("Provider package exceeds the download size limit").left()
                }
                val channel = response.bodyAsChannel()
                val output = Buffer()
                var receivedBytes = 0L
                try {
                    while (!channel.isClosedForRead) {
                        val remainingBytes = MAX_DOWNLOADED_PACKAGE_BYTES - receivedBytes + 1
                        val toRead = minOf(DOWNLOAD_BUFFER_BYTES, remainingBytes)
                        val readCount = channel.readTo(output, toRead)
                        if (readCount <= 0L) break
                        receivedBytes += readCount
                        if (receivedBytes > MAX_DOWNLOADED_PACKAGE_BYTES) {
                            channel.cancel()
                            return@withContext DomainError.Storage("Provider package exceeds the download size limit").left()
                        }
                    }
                } catch (e: CancellationException) {
                    channel.cancel(e)
                    throw e
                } catch (e: Throwable) {
                    channel.cancel(e)
                    throw e
                }
                output.readByteArray()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                logger.e(e) { "Failed to download provider from: $downloadUrl" }
                return@withContext DomainError.Network("Failed to download provider from $downloadUrl: ${e.message}", e).left()
            }

            installPackageBytes(bytes, sha256, expectedProviderId = null)
        }

    private suspend fun installPackageBytes(
        bytes: ByteArray,
        expectedSha256: String,
        expectedProviderId: ProviderId?,
    ): Either<DomainError, ZenithProvider> =
        withContext(appDispatchers.io) {
            if (sandboxState != ProviderSandboxState.AVAILABLE) {
                return@withContext sandboxUnavailableError().left()
            }
            if (bytes.size > MAX_DOWNLOADED_PACKAGE_BYTES) {
                return@withContext DomainError.Storage("Provider package exceeds the download size limit").left()
            }
            val computedSha256 = bytes.toByteString().sha256().hex()
            if (expectedSha256.isNotBlank() && !computedSha256.equals(expectedSha256, ignoreCase = true)) {
                val errorMsg = "SHA-256 checksum mismatch: expected $expectedSha256, got $computedSha256"
                logger.e { errorMsg }
                return@withContext DomainError.Storage(errorMsg).left()
            }
            val finalSha256 = expectedSha256.ifBlank { computedSha256 }
            val dir = extensionsDir
            if (!fileSystem.exists(dir)) {
                try {
                    fileSystem.createDirectories(dir)
                } catch (e: Throwable) {
                    return@withContext DomainError.Storage("Failed to create provider extensions directory", e).left()
                }
            }
            val installResult = mutex.withLock {
                val result = packageInstaller.install(dir, bytes, finalSha256, expectedProviderId)
                if (result is Either.Left) {
                    logger.e(result.value.cause) { "Failed to install provider package: ${result.value.message}" }
                    return@withLock result
                }
                val provider = (result as Either.Right).value
                val installedFile =
                    dir / "${provider.manifest.id.value}_${finalSha256.take(8)}.zpk"
                try {
                    providerRegistry.registerAll(listOf(provider))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    logger.e(e) { "Failed to register installed provider ${provider.manifest.id.value}" }
                    runCatching { fileSystem.delete(installedFile) }.let { }
                    val binaryFile = dir / "${provider.manifest.id.value}_${finalSha256.take(8)}_extracted_"
                    fileSystem.list(dir).filter { it.name.startsWith(binaryFile.name) }.forEach {
                        runCatching { fileSystem.delete(it) }.let { }
                    }
                    return@withLock DomainError.Storage("Failed to register installed provider", e).left()
                }
                installedFiles[provider.manifest.id] =
                    installedFile
                packageInstaller.removePreviousPackages(extensionsDir, provider.manifest.id, installedFile)
                provider.right()
            }
            if (installResult is Either.Left) return@withContext installResult
            val provider = (installResult as Either.Right).value
            ProviderAutoActivator.activate(provider, playerSettingsRepository)
            logger.i { "Successfully installed and registered .zpk provider: ${provider.manifest.id}" }
            provider.right()
        }

    private fun sandboxUnavailableError(): DomainError.Security = DomainError.Security("Provider installation is disabled until native sandbox execution is available")

    override suspend fun uninstall(id: ProviderId): Either<DomainError, Unit> =
        withContext(appDispatchers.io) {
            mutex.withLock {
                providerRegistry.unregister(id)
                installedFiles.remove(id)
                packageInstaller.removePreviousPackages(extensionsDir, id, keepPackage = null)
                listOf("${id.value}_icon.png", "${id.value}_icon.svg").forEach { iconName ->
                    val iconFile = extensionsDir / iconName
                    runCatching { fileSystem.delete(iconFile) }
                        .onFailure { error -> logger.w(error) { "Unable to remove provider icon $iconFile" } }
                }
                Unit.right()
            }
        }
}
