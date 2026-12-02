package com.pilldev.zenith.data.loader

import arrow.core.Either
import arrow.core.raise.Raise
import arrow.core.raise.either
import arrow.core.raise.ensure
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.provider.model.PluginManifest
import okio.FileSystem
import okio.Path

public object PackageEnvelopeValidator {
    public fun isSafeEntryName(name: String): Boolean =
        name.isNotBlank() &&
            name != "." &&
            name != ".." &&
            '/' !in name &&
            '\\' !in name &&
            '\u0000' !in name

    public fun Raise<DomainError>.ensurePackageFileExists(
        fileSystem: FileSystem,
        zpkPath: Path,
    ) {
        ensure(fileSystem.exists(zpkPath)) {
            DomainError.Storage("Package file not found: $zpkPath")
        }
    }

    public fun Raise<DomainError>.ensurePackageSizeBounds(
        fileSystem: FileSystem,
        zpkPath: Path,
        maxBytes: Long,
    ) {
        val size = fileSystem.metadataOrNull(zpkPath)?.size
        ensure(size == null || size <= maxBytes) {
            DomainError.Storage("Package exceeds the $maxBytes-byte limit")
        }
    }

    public fun Raise<DomainError>.ensureArchiveStructure(
        zipFs: FileSystem,
        rootEntries: List<Path>,
        maxEntries: Int,
    ) {
        ensure(rootEntries.size <= maxEntries) {
            DomainError.Storage("Package contains too many entries")
        }
        val names = rootEntries.map { it.name }
        ensure(names.toSet().size == names.size) {
            DomainError.Storage("Package contains duplicate ZIP entries")
        }
        ensure(rootEntries.none { zipFs.metadataOrNull(it)?.isDirectory == true && it.name != "assets" }) {
            DomainError.Storage("Package entries must be files at the archive root (or inside assets/)")
        }
    }

    public fun Raise<DomainError>.ensureManifestIdValid(manifest: PluginManifest) {
        val id = manifest.id.value
        ensure(id.matches(Regex("[A-Za-z0-9._-]{1,128}")) && id != "." && id != "..") {
            DomainError.Parsing("Invalid provider id in package manifest")
        }
    }

    public fun Raise<DomainError>.ensureSafeEntryName(
        name: String,
        entryRole: String,
    ) {
        ensure(isSafeEntryName(name)) {
            DomainError.Parsing("Invalid $entryRole entry path")
        }
    }

    public fun validateManifest(manifest: PluginManifest): Either<DomainError, PluginManifest> =
        either {
            ensureManifestIdValid(manifest)
            manifest
        }
}
