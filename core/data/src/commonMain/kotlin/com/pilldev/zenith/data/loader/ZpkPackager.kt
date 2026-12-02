package com.pilldev.zenith.data.loader

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.provider.model.PluginManifest
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path

public class ZpkPackager(
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
    private val json: Json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    },
) {
    private val logger = Logger.withTag("ZpkPackager")

    public fun pack(
        manifest: PluginManifest,
        jarBytes: ByteArray? = null,
        dexBytes: ByteArray? = null,
        jsBytes: ByteArray? = null,
        settingsJson: String? = null,
        iconBytes: ByteArray? = null,
    ): Either<DomainError, ByteArray> =
        try {
            if (jarBytes == null && dexBytes == null && jsBytes == null) {
                return DomainError.Security("Cannot package a provider without an executable artifact").left()
            }
            val entryNames = mutableSetOf("manifest.json")

            fun validateEntryName(name: String) {
                if (name.isBlank() || name == "." || name == ".." || '/' in name || '\\' in name || '\u0000' in name) {
                    throw IllegalArgumentException("Package entries must be safe root-level file names: $name")
                }
                if (!entryNames.add(name)) throw IllegalArgumentException("Duplicate package entry: $name")
            }

            val jarName = manifest.entry.jvm.ifBlank { "provider.jar" }
            val dexName = manifest.entry.android.ifBlank { "provider.dex" }
            val jsName = manifest.entrypoint.ifBlank { manifest.entry.js.ifBlank { "index.js" } }
            if (jarBytes != null) validateEntryName(jarName)
            if (dexBytes != null) validateEntryName(dexName)
            if (jsBytes != null) validateEntryName(jsName)
            val settingsName = manifest.settings?.ifBlank { null } ?: "settings.json"
            val iconName = manifest.icon?.ifBlank { null } ?: "icon.png"
            if (settingsJson != null) validateEntryName(settingsName)
            if (iconBytes != null) validateEntryName(iconName)

            val writer = ZipArchiveWriter()

            val manifestContent = json.encodeToString(PluginManifest.serializer(), manifest)
            val manifestBytes = manifestContent.encodeToByteArray()
            writer.putEntry("manifest.json", manifestBytes)

            if (jarBytes != null) {
                writer.putEntry(jarName, jarBytes)
            }

            if (dexBytes != null) {
                writer.putEntry(dexName, dexBytes)
            }

            if (jsBytes != null) {
                writer.putEntry(jsName, jsBytes)
            }

            if (settingsJson != null) {
                writer.putEntry(settingsName, settingsJson.encodeToByteArray())
            }

            if (iconBytes != null) {
                writer.putEntry(iconName, iconBytes)
            }

            val packageBytes = writer.toByteArray()
            logger.d { "Successfully packed .zpk for plugin ${manifest.id.value} (${packageBytes.size} bytes)" }
            packageBytes.right()
        } catch (e: Throwable) {
            logger.e(e) { "Failed to assemble .zpk package: ${e.message}" }
            DomainError.Storage("Failed to assemble .zpk: ${e.message}", e).left()
        }

    public fun packToFile(
        outputPath: Path,
        manifest: PluginManifest,
        jarPath: Path? = null,
        dexPath: Path? = null,
        jsPath: Path? = null,
        settingsPath: Path? = null,
        iconPath: Path? = null,
    ): Either<DomainError, Path> =
        try {
            val jarBytes = jarPath?.let { if (fileSystem.exists(it)) fileSystem.read(it) { readByteArray() } else null }
            val dexBytes = dexPath?.let { if (fileSystem.exists(it)) fileSystem.read(it) { readByteArray() } else null }
            val jsBytes = jsPath?.let { if (fileSystem.exists(it)) fileSystem.read(it) { readByteArray() } else null }
            val settingsJson = settingsPath?.let { if (fileSystem.exists(it)) fileSystem.read(it) { readUtf8() } else null }
            val iconBytes = iconPath?.let { if (fileSystem.exists(it)) fileSystem.read(it) { readByteArray() } else null }

            val packedResult = pack(
                manifest = manifest,
                jarBytes = jarBytes,
                dexBytes = dexBytes,
                jsBytes = jsBytes,
                settingsJson = settingsJson,
                iconBytes = iconBytes,
            )

            when (packedResult) {
                is Either.Left -> packedResult.value.left()
                is Either.Right -> {
                    val parent = outputPath.parent
                    if (parent != null && !fileSystem.exists(parent)) {
                        fileSystem.createDirectories(parent)
                    }
                    fileSystem.write(outputPath) {
                        write(packedResult.value)
                    }
                    outputPath.right()
                }
            }
        } catch (e: Throwable) {
            logger.e(e) { "Failed to write .zpk file to $outputPath: ${e.message}" }
            DomainError.Storage("Failed to write .zpk file: ${e.message}", e).left()
        }
}
