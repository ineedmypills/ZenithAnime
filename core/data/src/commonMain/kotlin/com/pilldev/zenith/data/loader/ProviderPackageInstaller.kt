package com.pilldev.zenith.data.loader

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.data.isAndroid
import com.pilldev.zenith.data.quickjs.QuickJsProviderClient
import com.pilldev.zenith.data.quickjs.QuickJsRuntimePool
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.ProviderSandboxState
import com.pilldev.zenith.domain.repository.MirrorRepository
import com.pilldev.zenith.domain.repository.ProviderSettingsRepository
import com.pilldev.zenith.provider.StreamExtractorRegistry
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderSdkInfo
import io.ktor.client.HttpClient
import kotlinx.coroutines.CancellationException
import okio.FileSystem
import okio.Path

internal class ProviderPackageInstaller(
    private val platformContext: PlatformContext,
    private val quickJsRuntimePool: QuickJsRuntimePool,
    private val settingsRepository: ProviderSettingsRepository,
    private val mirrorRepository: MirrorRepository? = null,
    private val streamExtractorRegistry: StreamExtractorRegistry? = null,
    private val httpClient: HttpClient,
    private val fileSystem: FileSystem,
    private val packageParser: ZpkPackageParser,
    private val packageFiles: ProviderPackageFiles,
    private val sandboxState: ProviderSandboxState = ProviderSandboxState.AVAILABLE,
    private val customProviderFactory: ((manifest: PluginManifest, jsCode: String) -> ZenithProvider)? = null,
) {
    private val logger = Logger.withTag("ProviderPackageInstaller")

    private fun createProvider(
        manifest: PluginManifest,
        binaryBytes: ByteArray
    ): ZenithProvider {
        val jsCode = binaryBytes.decodeToString()
        val custom = customProviderFactory
        if (custom != null) {
            return custom.invoke(manifest, jsCode)
        }
        val broker = DefaultProviderWorkerBroker(
            manifest = manifest,
            engine = httpClient.engine,
            settingsRepository = settingsRepository,
            mirrorRepository = mirrorRepository,
            streamExtractorRegistry = streamExtractorRegistry,
        )
        return QuickJsProviderClient.create(
            manifest = manifest,
            jsCode = jsCode,
            pool = quickJsRuntimePool,
            broker = broker,
        )
    }

    suspend fun loadInstalled(
        zpkPath: Path,
        extensionsDir: Path,
    ): List<ZenithProvider> {
        if (sandboxState != ProviderSandboxState.AVAILABLE) {
            logger.w { "Provider loading is disabled because isolated execution is unavailable: $zpkPath" }
            return emptyList()
        }
        val parsed = when (val result = packageParser.parse(zpkPath, preferAndroidDex = platformContext.isAndroid)) {
            is Either.Left -> {
                logger.e(result.value.cause) { "Failed to parse installed provider package $zpkPath: ${result.value.message}" }
                return emptyList()
            }
            is Either.Right -> result.value
        }
        if (parsed.manifest.sdkVersion != ProviderSdkInfo.VERSION) {
            logger.w {
                "Skipping provider ${parsed.manifest.id.value}: SDK ${parsed.manifest.sdkVersion} is not supported (${ProviderSdkInfo.VERSION})"
            }
            return emptyList()
        }
        if (!parsed.binaryName.endsWith(".js", ignoreCase = true)) {
            logger.w {
                "Skipping provider ${parsed.manifest.id.value}: unsupported non-JS entrypoint '${parsed.binaryName}'"
            }
            return emptyList()
        }
        val binaryFile = extensionsDir / "${parsed.manifest.id.value}_extracted_${parsed.binaryName}"
        if (!packageFiles.writeBinaryIfDifferent(binaryFile, parsed.binaryBytes)) {
            logger.e { "Failed to write extracted binary for $zpkPath" }
            return emptyList()
        }
        val localIcon = packageFiles.saveIcon(extensionsDir, parsed.manifest.id, parsed.iconBytes)
        packageFiles.saveAssets(extensionsDir, parsed.manifest.id, parsed.packageEntries)
        val manifest = localIcon?.let { parsed.manifest.copy(icon = it) } ?: parsed.manifest
        val provider = try {
            createProvider(manifest, parsed.binaryBytes)
        } catch (e: Throwable) {
            logger.e(e) { "Failed to instantiate provider ${manifest.id.value}: ${e.message}" }
            return emptyList()
        }
        logger.i { "Loaded installed provider ${manifest.id.value}" }
        return listOf(provider)
    }

    fun removePreviousPackages(
        extensionsDir: Path,
        providerId: ProviderId,
        keepPackage: Path?,
    ) {
        val files = runCatching { fileSystem.list(extensionsDir) }.getOrElse { error ->
            logger.e(error) { "Unable to inspect installed packages while replacing ${providerId.value}" }
            return
        }
        for (file in files) {
            if (file == keepPackage || !file.name.endsWith(".zpk", ignoreCase = true)) {
                continue
            }
            when (val parsed = packageParser.inspectManifest(file)) {
                is Either.Left -> logger.w {
                    "Retaining unreadable provider package while replacing ${providerId.value}: $file"
                }
                is Either.Right -> {
                    if (parsed.value.id != providerId) continue
                    val binaryPrefix = file.name.dropLast(".zpk".length) + "_extracted_"
                    files.filter { it.name.startsWith(binaryPrefix) }.forEach { binaryFile ->
                        runCatching { fileSystem.delete(binaryFile) }
                            .onFailure { error -> logger.w(error) { "Unable to remove old provider binary $binaryFile" } }
                            .let { }
                    }
                    runCatching { fileSystem.delete(file) }
                        .onFailure { error -> logger.w(error) { "Unable to remove replaced provider package $file" } }
                        .let { }
                }
            }
        }
    }

    suspend fun install(
        extensionsDir: Path,
        bytes: ByteArray,
        sha256: String,
        expectedProviderId: ProviderId?,
    ): Either<DomainError, ZenithProvider> {
        if (sandboxState != ProviderSandboxState.AVAILABLE) {
            val error = DomainError.Security("Provider installation is disabled until native sandbox execution is available")
            logger.w { error.message }
            return error.left()
        }
        val tempZpk = extensionsDir / "temp_${sha256.take(8)}.zpk"
        try {
            fileSystem.write(tempZpk) { write(bytes) }
        } catch (e: Throwable) {
            logger.e(e) { "Failed to write temporary .zpk file: ${e.message}" }
            return DomainError.Storage("Failed to write temporary .zpk file: ${e.message}", e).left()
        }

        val zpk = when (val pkgResult = packageParser.parse(tempZpk, preferAndroidDex = platformContext.isAndroid)) {
            is Either.Left -> {
                runCatching { fileSystem.delete(tempZpk) }.let { }
                logger.e(pkgResult.value.cause) { "Failed to parse provider package $tempZpk: ${pkgResult.value.message}" }
                return pkgResult.value.left()
            }
            is Either.Right -> pkgResult.value
        }

        if (zpk.manifest.sdkVersion != ProviderSdkInfo.VERSION) {
            runCatching { fileSystem.delete(tempZpk) }.let { }
            val error = DomainError.ProviderSdkIncompatible(
                providerId = zpk.manifest.id.value,
                providerSdkVersion = zpk.manifest.sdkVersion,
                supportedSdkVersion = ProviderSdkInfo.VERSION,
            )
            logger.w { "Provider ${zpk.manifest.id.value} requires SDK ${zpk.manifest.sdkVersion}, but supported is ${ProviderSdkInfo.VERSION}" }
            return error.left()
        }

        if (!zpk.binaryName.endsWith(".js", ignoreCase = true)) {
            runCatching { fileSystem.delete(tempZpk) }.let { }
            val error = DomainError.Security(
                "Unsupported non-JS provider entrypoint '${zpk.binaryName}' for ${zpk.manifest.id.value}",
            )
            logger.w { error.message }
            return error.left()
        }

        if (expectedProviderId != null && zpk.manifest.id != expectedProviderId) {
            runCatching { fileSystem.delete(tempZpk) }.let { }
            val error = DomainError.Security(
                "Provider package ID ${zpk.manifest.id.value} does not match expected ID ${expectedProviderId.value}",
            )
            logger.e { error.message }
            return error.left()
        }

        val finalZpk = extensionsDir / "${zpk.manifest.id.value}_${sha256.take(8)}.zpk"
        val binaryPath = extensionsDir / "${zpk.manifest.id.value}_${sha256.take(8)}_extracted_${zpk.binaryName}"
        if (!packageFiles.writeBinaryIfDifferent(binaryPath, zpk.binaryBytes)) {
            runCatching { fileSystem.delete(tempZpk) }.let { }
            logger.e { "Failed to write extracted binary for provider ${zpk.manifest.id.value}" }
            return DomainError.Storage("Failed to write extracted binary").left()
        }

        val localIcon = packageFiles.saveIcon(extensionsDir, zpk.manifest.id, zpk.iconBytes)
        packageFiles.saveAssets(extensionsDir, zpk.manifest.id, zpk.packageEntries)
        val manifest = localIcon?.let { zpk.manifest.copy(icon = it) } ?: zpk.manifest
        val provider = try {
            createProvider(manifest, zpk.binaryBytes)
        } catch (e: CancellationException) {
            runCatching { fileSystem.delete(binaryPath) }.let { }
            runCatching { fileSystem.delete(tempZpk) }.let { }
            throw e
        } catch (e: Throwable) {
            runCatching { fileSystem.delete(binaryPath) }.let { }
            runCatching { fileSystem.delete(tempZpk) }.let { }
            logger.e(e) { "Failed to load provider package ${manifest.id.value}: ${e.message}" }
            return DomainError.Storage("Failed to load provider package", e).left()
        }

        try {
            fileSystem.atomicMove(tempZpk, finalZpk)
        } catch (e: Throwable) {
            runCatching { fileSystem.delete(binaryPath) }.let { }
            runCatching { fileSystem.delete(tempZpk) }.let { }
            logger.e(e) { "Failed to save provider package ${manifest.id.value}: ${e.message}" }
            return DomainError.Storage("Failed to save provider package", e).left()
        }
        logger.i { "Successfully installed and verified provider ${provider.manifest.name} (${provider.manifest.id.value})" }
        return provider.right()
    }
}
