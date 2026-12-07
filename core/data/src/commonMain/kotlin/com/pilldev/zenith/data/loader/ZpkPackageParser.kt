package com.pilldev.zenith.data.loader

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import arrow.core.raise.ensureNotNull
import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.provider.model.PACKAGE_FORMAT
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ZpkPackageEnvelope
import kotlinx.serialization.json.Json
import okio.Buffer
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.openZip
import okio.use

private const val MAX_PACKAGE_BYTES = ZpkPackageEnvelope.MAX_TOTAL_UNCOMPRESSED_BYTES
private const val MAX_MANIFEST_BYTES = ZpkPackageEnvelope.MAX_MANIFEST_BYTES
private const val MAX_EXECUTABLE_BYTES = ZpkPackageEnvelope.MAX_ENTRYPOINT_BYTES
private const val MAX_SETTINGS_BYTES = ZpkPackageEnvelope.MAX_SETTINGS_BYTES
private const val MAX_ICON_BYTES = ZpkPackageEnvelope.MAX_ICON_BYTES
private const val MAX_RESOURCE_BYTES = ZpkPackageEnvelope.MAX_RESOURCE_BYTES
private const val MAX_PACKAGE_ENTRIES = ZpkPackageEnvelope.MAX_ENTRY_COUNT

public data class ZpkPackage(
    val manifest: PluginManifest,
    val rawSettingsJson: String?,
    val iconBytes: ByteArray?,
    val binaryName: String,
    val binaryBytes: ByteArray,
    val manifestBytes: ByteArray,
    val executableArtifacts: Map<String, ByteArray>,
    val packageEntries: Map<String, ByteArray>,
)

public class ZpkPackageParser(
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    },
) {
    private val logger = Logger.withTag("ZpkPackageParser")

    internal fun inspectManifest(zpkPath: Path): Either<DomainError, PluginManifest> =
        either {
            with(PackageEnvelopeValidator) {
                ensurePackageFileExists(fileSystem, zpkPath)
                ensurePackageSizeBounds(fileSystem, zpkPath, MAX_PACKAGE_BYTES)
            }
            val zipFs = try {
                fileSystem.openZip(zpkPath)
            } catch (e: Exception) {
                logger.e(e) { "Failed to inspect provider archive $zpkPath" }
                raise(DomainError.Storage("Corrupted zip package $zpkPath: ${e.message}", e))
            }

            val rootEntries = zipFs.list("/".toPath())
            with(PackageEnvelopeValidator) {
                ensureArchiveStructure(zipFs, rootEntries, MAX_PACKAGE_ENTRIES)
            }
            val manifestPath = "/manifest.json".toPath()
            ensure(zipFs.exists(manifestPath)) {
                DomainError.Storage("Invalid package: missing manifest.json in $zpkPath")
            }
            val manifestBytes = try {
                readEntry(zipFs, manifestPath, MAX_MANIFEST_BYTES)
            } catch (e: Exception) {
                raise(DomainError.Storage("Corrupted zip package $zpkPath: ${e.message}", e))
            }
            ensureNotNull(manifestBytes) {
                DomainError.Storage("Package manifest is missing")
            }
            val manifest = try {
                json.decodeFromString(PluginManifest.serializer(), manifestBytes.decodeToString())
            } catch (e: Throwable) {
                logger.e(e) { "Failed to inspect manifest.json" }
                raise(DomainError.Parsing("Failed to parse manifest.json: ${e.message}", e))
            }
            with(PackageEnvelopeValidator) {
                ensureManifestIdValid(manifest)
            }
            manifest
        }

    public fun parse(
        zpkPath: Path,
        preferAndroidDex: Boolean = false,
    ): Either<DomainError, ZpkPackage> =
        either {
            with(PackageEnvelopeValidator) {
                ensurePackageFileExists(fileSystem, zpkPath)
                ensurePackageSizeBounds(fileSystem, zpkPath, MAX_PACKAGE_BYTES)
            }

            val zipFs = try {
                fileSystem.openZip(zpkPath)
            } catch (e: Exception) {
                logger.e(e) { "Failed to read zip archive from $zpkPath" }
                raise(DomainError.Storage("Corrupted zip package $zpkPath: ${e.message}", e))
            }

            val rootEntries = zipFs.list("/".toPath())
            with(PackageEnvelopeValidator) {
                ensureArchiveStructure(zipFs, rootEntries, MAX_PACKAGE_ENTRIES)
            }
            val manifestPath = "/manifest.json".toPath()
            ensure(zipFs.exists(manifestPath)) {
                DomainError.Storage("Invalid package: missing manifest.json in $zpkPath")
            }

            val manifestBytes = try {
                readEntry(zipFs, manifestPath, MAX_MANIFEST_BYTES)
            } catch (e: Exception) {
                raise(DomainError.Storage("Corrupted zip package $zpkPath: ${e.message}", e))
            }
            ensureNotNull(manifestBytes) {
                DomainError.Storage("Package manifest is missing")
            }
            val manifestContent = manifestBytes.decodeToString()
            val manifest = try {
                json.decodeFromString(PluginManifest.serializer(), manifestContent)
            } catch (e: Throwable) {
                logger.e(e) { "Failed to parse manifest.json" }
                raise(DomainError.Parsing("Failed to parse manifest.json: ${e.message}", e))
            }
            with(PackageEnvelopeValidator) {
                ensureManifestIdValid(manifest)
            }

            val settingsName = manifest.settings ?: "settings.json"
            val jvmName = manifest.entry.jvm.ifBlank { "provider.jar" }
            val androidName = manifest.entry.android.ifBlank { "provider.dex" }
            val jsEntrypoint = manifest.entrypoint.ifBlank { manifest.entry.js.ifBlank { "index.js" } }
            val iconName = manifest.icon ?: "icon.png"

            with(PackageEnvelopeValidator) {
                ensureSafeEntryName(settingsName, "settings")
                ensureSafeEntryName(jsEntrypoint, "provider executable")
                ensureSafeEntryName(jvmName, "provider executable")
                ensureSafeEntryName(androidName, "provider executable")
                ensureSafeEntryName(iconName, "icon")
            }

            val packageEntries = mutableMapOf<String, ByteArray>()
            var totalPackageEntryBytes = 0L
            for (path in rootEntries.filter { it.name != "manifest.json" && zipFs.metadataOrNull(it)?.isDirectory != true }) {
                with(PackageEnvelopeValidator) {
                    ensureSafeEntryName(path.name, "package")
                }
                val lowerName = path.name.lowercase()
                val maxBytes = when {
                    lowerName.endsWith(".jar") || lowerName.endsWith(".dex") || lowerName.endsWith(".apk") || lowerName.endsWith(".js") ->
                        MAX_EXECUTABLE_BYTES
                    path.name == settingsName -> MAX_SETTINGS_BYTES
                    path.name == iconName -> MAX_ICON_BYTES
                    else -> MAX_RESOURCE_BYTES
                }
                val bytes = try {
                    readEntry(zipFs, path, maxBytes)
                } catch (e: Exception) {
                    raise(DomainError.Storage("Corrupted zip package $zpkPath: ${e.message}", e))
                }
                ensureNotNull(bytes) {
                    DomainError.Storage("Package entry ${path.name} is missing")
                }
                totalPackageEntryBytes += bytes.size.toLong()
                ensure(totalPackageEntryBytes <= MAX_PACKAGE_BYTES) {
                    DomainError.Storage("Package contents exceed the uncompressed size limit")
                }
                packageEntries[path.name] = bytes
            }

            val assetsRoot = "/assets".toPath()
            if (zipFs.exists(assetsRoot) && zipFs.metadataOrNull(assetsRoot)?.isDirectory == true) {
                val assetFiles = zipFs.list(assetsRoot).filter { zipFs.metadataOrNull(it)?.isDirectory != true }
                ensure(packageEntries.size + assetFiles.size + 1 <= MAX_PACKAGE_ENTRIES) {
                    DomainError.Storage("Package contains too many entries")
                }
                for (assetPath in assetFiles) {
                    val relName = "assets/${assetPath.name}"
                    with(PackageEnvelopeValidator) {
                        ensureSafeEntryName(assetPath.name, "asset")
                    }
                    val lower = assetPath.name.lowercase()
                    ensure(lower.endsWith(".svg") || lower.endsWith(".png")) {
                        DomainError.Parsing("Unsupported asset format: $relName")
                    }
                    val bytes = try {
                        readEntry(zipFs, assetPath, MAX_RESOURCE_BYTES)
                    } catch (e: Exception) {
                        raise(DomainError.Storage("Corrupted zip asset $relName: ${e.message}", e))
                    }
                    ensureNotNull(bytes) {
                        DomainError.Storage("Package asset $relName is missing")
                    }
                    totalPackageEntryBytes += bytes.size.toLong()
                    ensure(totalPackageEntryBytes <= MAX_PACKAGE_BYTES) {
                        DomainError.Storage("Package contents exceed the uncompressed size limit")
                    }
                    packageEntries[relName] = bytes
                }
            }
            if (manifest.packageFormat == PACKAGE_FORMAT) {
                val allEntrySizes = buildMap {
                    put("manifest.json", manifestBytes.size.toLong())
                    packageEntries.forEach { (name, bytes) -> put(name, bytes.size.toLong()) }
                }
                val envelopeResult = ZpkPackageEnvelope.validateEnvelope(manifest, allEntrySizes)
                if (envelopeResult is ZpkPackageEnvelope.ValidationResult.Invalid) {
                    raise(
                        DomainError.Security(
                            "Invalid portable package envelope for ${manifest.id.value}: ${envelopeResult.errors.joinToString("; ")}",
                        ),
                    )
                }
            }

            val executableArtifacts = packageEntries.filterKeys { name ->
                name.lowercase().let {
                    it.endsWith(".jar") || it.endsWith(".dex") || it.endsWith(".apk") || it.endsWith(".js")
                }
            }
            val rawSettingsJson = packageEntries[settingsName]?.decodeToString()
            val iconBytes = packageEntries[iconName]
            val packageManifest = try {
                ProviderPackageSettingsSchema.apply(manifest, rawSettingsJson)
            } catch (error: Exception) {
                logger.e(error) { "Failed to parse provider settings schema" }
                raise(DomainError.Parsing("Failed to parse provider settings schema: ${error.message}", error))
            }

            val targetBinaryName = when {
                executableArtifacts.containsKey(jsEntrypoint) -> jsEntrypoint
                executableArtifacts.containsKey("index.js") -> "index.js"
                preferAndroidDex && executableArtifacts.containsKey(androidName) -> androidName
                executableArtifacts.containsKey(jvmName) -> jvmName
                executableArtifacts.containsKey(androidName) -> androidName
                else -> jsEntrypoint
            }
            val binaryBytes = ensureNotNull(executableArtifacts[targetBinaryName]) {
                DomainError.Storage("Package missing required binary ($targetBinaryName) for ${manifest.id.value}")
            }

            ZpkPackage(
                manifest = packageManifest,
                rawSettingsJson = rawSettingsJson,
                iconBytes = iconBytes,
                binaryName = targetBinaryName,
                binaryBytes = binaryBytes,
                manifestBytes = manifestBytes,
                executableArtifacts = executableArtifacts,
                packageEntries = packageEntries,
            )
        }

    private fun readEntry(
        zipFs: FileSystem,
        path: Path,
        maxBytes: Long,
    ): ByteArray? {
        if (!zipFs.exists(path)) return null
        return zipFs.source(path).use { source ->
            val buffer = Buffer()
            while (true) {
                val bytesRead = source.read(buffer, maxBytes - buffer.size + 1)
                if (bytesRead == -1L) break
                if (buffer.size > maxBytes) {
                    throw IllegalArgumentException("Package entry ${path.name} exceeds the $maxBytes-byte limit")
                }
            }
            buffer.readByteArray()
        }
    }

    private fun isSafeEntryName(name: String): Boolean = PackageEnvelopeValidator.isSafeEntryName(name)
}
