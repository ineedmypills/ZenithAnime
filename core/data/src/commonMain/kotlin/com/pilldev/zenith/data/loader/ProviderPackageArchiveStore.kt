package com.pilldev.zenith.data.loader

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.data.isAndroid
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.ProviderPackageArchive
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.provider.model.ProviderSdkInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.io.readByteArray
import okio.ByteString.Companion.toByteString
import okio.FileSystem
import okio.Path

private const val MAX_SYNC_PROVIDER_PACKAGE_BYTES = 128L * 1024 * 1024

internal class ProviderPackageArchiveStore(
    private val platformContext: PlatformContext,
    private val appDispatchers: AppDispatchers,
    private val fileSystem: FileSystem,
    private val packageParser: ZpkPackageParser,
) {
    suspend fun export(extensionsDir: Path): Either<DomainError, List<ProviderPackageArchive>> =
        withContext(appDispatchers.io) {
            if (!fileSystem.exists(extensionsDir)) return@withContext emptyList<ProviderPackageArchive>().right()
            val files = try {
                fileSystem.list(extensionsDir)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return@withContext DomainError.Storage("Failed to list installed provider packages", e).left()
            }
            val packages = mutableListOf<ProviderPackageArchive>()
            var totalBytes = 0L
            for (file in files.filter { it.name.endsWith(".zpk", ignoreCase = true) }) {
                val metadata = fileSystem.metadataOrNull(file)
                    ?: return@withContext DomainError.Storage("Unable to inspect provider package $file").left()
                val size = metadata.size
                    ?: return@withContext DomainError.Storage("Unable to determine provider package size: $file").left()
                if (size > MAX_SYNC_PROVIDER_PACKAGE_BYTES - totalBytes) {
                    return@withContext DomainError
                        .Storage(
                            "Installed provider packages exceed the 128 MiB Google Drive backup limit",
                        ).left()
                }
                val parsed = when (val result = packageParser.parse(file, preferAndroidDex = platformContext.isAndroid)) {
                    is Either.Left -> return@withContext result.value.left()
                    is Either.Right -> result.value
                }
                if (parsed.manifest.sdkVersion != ProviderSdkInfo.VERSION) {
                    return@withContext DomainError
                        .ProviderSdkIncompatible(
                            providerId = parsed.manifest.id.value,
                            providerSdkVersion = parsed.manifest.sdkVersion,
                            supportedSdkVersion = ProviderSdkInfo.VERSION,
                        ).left()
                }
                val bytes = try {
                    fileSystem.read(file) { readByteArray() }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    return@withContext DomainError.Storage("Failed to read provider package $file", e).left()
                }
                totalBytes += bytes.size
                packages.add(
                    ProviderPackageArchive(
                        providerId = parsed.manifest.id,
                        sha256 = bytes.toByteString().sha256().hex(),
                        bytes = bytes,
                        modifiedAtMillis = metadata.lastModifiedAtMillis ?: 0L,
                    ),
                )
            }
            packages.right()
        }
}
