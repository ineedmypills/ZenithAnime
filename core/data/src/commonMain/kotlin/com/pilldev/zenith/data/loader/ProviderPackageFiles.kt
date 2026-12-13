package com.pilldev.zenith.data.loader

import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.io.readByteArray
import okio.ByteString.Companion.toByteString
import okio.FileSystem
import okio.Path

internal class ProviderPackageFiles(
    private val fileSystem: FileSystem,
) {
    fun writeBinaryIfDifferent(
        path: Path,
        bytes: ByteArray,
    ): Boolean {
        val expectedDigest = bytes.toByteString().sha256()
        if (fileSystem.exists(path)) {
            val existingDigest = runCatching {
                fileSystem.read(path) { readByteArray().toByteString().sha256() }
            }.getOrNull()
            if (existingDigest == expectedDigest) return true
        }
        val parent = path.parent ?: return false
        val temporaryPath = parent / ".${path.name}.${expectedDigest.hex()}.tmp"
        val wasWritten = runCatching {
            fileSystem.write(temporaryPath) { write(bytes) }
            fileSystem.atomicMove(temporaryPath, path)
        }.isSuccess
        if (!wasWritten) {
            runCatching { fileSystem.delete(temporaryPath) }.let { }
        }
        return wasWritten
    }

    fun saveIcon(
        extensionsDir: Path,
        id: ProviderId,
        iconBytes: ByteArray?,
    ): String? {
        if (iconBytes == null) return null
        val isSvg = isSvgBytes(iconBytes)
        val ext = if (isSvg) "svg" else "png"
        val staleExt = if (isSvg) "png" else "svg"
        val iconFile = extensionsDir / "${id.value}_icon.$ext"
        val staleFile = extensionsDir / "${id.value}_icon.$staleExt"
        runCatching { fileSystem.delete(staleFile) }.let { }
        return runCatching {
            fileSystem.write(iconFile) { write(iconBytes) }
            iconFile.toString()
        }.getOrNull()
    }

    private fun isSvgBytes(bytes: ByteArray): Boolean {
        val prefix = bytes.decodeToString(0, minOf(bytes.size, 256)).trimStart('\uFEFF', ' ', '\n', '\r', '\t')
        return prefix.startsWith("<svg", ignoreCase = true) ||
            (prefix.startsWith("<?xml", ignoreCase = true) && prefix.contains("<svg", ignoreCase = true))
    }

    fun saveAssets(
        extensionsDir: Path,
        id: ProviderId,
        packageEntries: Map<String, ByteArray>,
    ): Path? {
        val assetEntries = packageEntries.filterKeys { it.startsWith("assets/") }
        if (assetEntries.isEmpty()) return null
        val assetsDir = extensionsDir / "${id.value}_assets"
        runCatching { fileSystem.createDirectories(assetsDir) }.let { }
        for ((relPath, bytes) in assetEntries) {
            val fileName = relPath.removePrefix("assets/")
            if (fileName.isBlank() || '/' in fileName || '\\' in fileName || ".." in fileName) continue
            writeBinaryIfDifferent(assetsDir / fileName, bytes)
        }
        return assetsDir
    }
}
