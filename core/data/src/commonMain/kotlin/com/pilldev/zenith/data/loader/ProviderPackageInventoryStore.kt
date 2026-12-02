package com.pilldev.zenith.data.loader

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.InstalledProviderPackage
import com.pilldev.zenith.domain.repository.AppDispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path

internal class ProviderPackageInventoryStore(
    private val appDispatchers: AppDispatchers,
    private val fileSystem: FileSystem,
    private val packageParser: ZpkPackageParser,
) {
    suspend fun inspect(extensionsDir: Path): Either<DomainError, List<InstalledProviderPackage>> =
        withContext(appDispatchers.io) {
            if (!fileSystem.exists(extensionsDir)) return@withContext emptyList<InstalledProviderPackage>().right()
            val files = try {
                fileSystem.list(extensionsDir)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return@withContext DomainError.Storage("Failed to list installed provider packages", e).left()
            }
            val packages = mutableListOf<InstalledProviderPackage>()
            for (file in files.filter { it.name.endsWith(".zpk", ignoreCase = true) }) {
                val manifest = when (val result = packageParser.inspectManifest(file)) {
                    is Either.Left -> return@withContext result.value.left()
                    is Either.Right -> result.value
                }
                val modifiedAtMillis = fileSystem.metadataOrNull(file)?.lastModifiedAtMillis
                    ?: return@withContext DomainError.Storage("Unable to inspect provider package $file").left()
                packages.add(InstalledProviderPackage(manifest, modifiedAtMillis))
            }
            packages.sortedByDescending { it.modifiedAtMillis }.right()
        }
}
