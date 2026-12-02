package com.pilldev.zenith.data.sync

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.pilldev.zenith.data.local.BookmarkEntity
import com.pilldev.zenith.data.local.dao.ZenithBookmarkDao
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.data.local.dao.ZenithWatchHistoryDao
import com.pilldev.zenith.data.local.entity.WatchHistoryEntity
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.ProviderPackageArchive
import com.pilldev.zenith.domain.model.SyncAppSettings
import com.pilldev.zenith.domain.model.SyncBookmarkItem
import com.pilldev.zenith.domain.model.SyncExtensionState
import com.pilldev.zenith.domain.model.SyncHistoryItem
import com.pilldev.zenith.domain.model.SyncLibrary
import com.pilldev.zenith.domain.model.SyncProviderPackage
import com.pilldev.zenith.domain.model.ThemeMode
import com.pilldev.zenith.domain.model.ThemeSettingsDelegate
import com.pilldev.zenith.domain.model.ZenithSyncBundle
import com.pilldev.zenith.domain.repository.ExtensionRepoRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderLoader
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.coroutines.flow.first
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.toByteString
import kotlin.time.Clock

private const val MAX_PROVIDER_PACKAGE_SYNC_BYTES = 128L * 1024 * 1024

public class LocalSyncBundleStore(
    private val bookmarkDao: ZenithBookmarkDao,
    private val watchHistoryDao: ZenithWatchHistoryDao,
    private val settingsDao: ZenithSettingsDao,
    private val playerSettingsRepositoryProvider: (() -> PlayerSettingsRepository)? = null,
    private val extensionRepoRepositoryProvider: (() -> ExtensionRepoRepository?)? = null,
    private val themeSettingsDelegateProvider: (() -> ThemeSettingsDelegate?)? = null,
    private val providerLoaderProvider: (() -> ProviderLoader?)? = null,
) {
    public suspend fun buildLocalSyncBundle(): Either<DomainError, ZenithSyncBundle> {
        val dbBookmarks = bookmarkDao.getAllBookmarks().first()
        val syncBookmarks = dbBookmarks.map { entity ->
            SyncBookmarkItem(
                mediaId = entity.mediaId,
                status = entity.status,
                animeJson = entity.animeJson,
                updatedAt = entity.timestamp,
            )
        }

        val dbHistory = watchHistoryDao.getAllWatchHistory().first()
        val syncHistory = dbHistory.map { entity ->
            SyncHistoryItem(
                mediaId = entity.mediaId,
                episodeNumber = entity.episodeNumber,
                position = entity.position,
                duration = entity.duration,
                timestamp = entity.timestamp,
                isCompleted = entity.position >= entity.duration && entity.duration > 0,
            )
        }

        val playerDto = playerSettingsRepositoryProvider?.invoke()?.getSettingsAsDto()
        val extensionRepo = extensionRepoRepositoryProvider?.invoke()
        val repos = extensionRepo?.getAllRepositories() ?: emptyList()
        val activeProviders = playerSettingsRepositoryProvider
            ?.invoke()
            ?.activeStreamingSources
            ?.value
            ?.toList() ?: emptyList()
        val providerSettingsMap = settingsDao.getAllProviderSettings()
        val packageArchives =
            when (val result = providerLoaderProvider?.invoke()?.exportInstalledPackages()) {
                null -> return DomainError.Storage("Provider package backup is unavailable on this platform").left()
                is Either.Left -> return result.value.left()
                is Either.Right -> result.value
            }
        val totalPackageBytes = packageArchives.sumOf { packageArchive ->
            packageArchive.bytes.size.toLong()
        }
        if (totalPackageBytes > MAX_PROVIDER_PACKAGE_SYNC_BYTES) {
            return DomainError.Storage("Installed provider packages exceed the 128 MiB Google Drive backup limit").left()
        }
        val providerPackages = packageArchives.map { it.toSyncPackage() }

        val themeDelegate = themeSettingsDelegateProvider?.invoke()
        val themeModeStr = themeDelegate?.getThemeMode()?.name ?: "ZENITH"
        val isAmoled = themeDelegate?.isAmoledMode() ?: false
        val isBlurEnabled = themeDelegate?.isBlurEnabled() ?: true

        return ZenithSyncBundle(
            version = 1,
            timestamp = Clock.System.now().toEpochMilliseconds(),
            library = SyncLibrary(bookmarks = syncBookmarks),
            history = syncHistory,
            appSettings = SyncAppSettings(
                playerSettings = playerDto,
                themeMode = themeModeStr,
                isAmoled = isAmoled,
                isBlurEnabled = isBlurEnabled,
                updatedAt = playerDto?.updatedAt ?: 0L,
            ),
            extensionRepositories = repos,
            extensionState = SyncExtensionState(
                activeProviders = activeProviders,
                providerSettings = providerSettingsMap,
                providerPackages = providerPackages,
            ),
        ).right()
    }

    public suspend fun applyMergedSyncBundle(bundle: ZenithSyncBundle): Either<DomainError, Unit> {
        val packageBytes = mutableListOf<Pair<SyncProviderPackage, ByteArray>>()
        val providerPackages = bundle.extensionState.providerPackages
        if (providerPackages.map { it.providerId }.toSet().size != providerPackages.size) {
            return DomainError.Parsing("Duplicate provider package IDs in Google Drive backup").left()
        }
        var totalPackageBytes = 0L
        for (providerPackage in providerPackages) {
            val remainingPackageBytes = MAX_PROVIDER_PACKAGE_SYNC_BYTES - totalPackageBytes
            val maxEncodedChars = ((remainingPackageBytes + 2) / 3) * 4
            if (providerPackage.payloadBase64.length.toLong() > maxEncodedChars) {
                return DomainError.Storage("Provider packages in the Google Drive backup exceed the 128 MiB limit").left()
            }
            val bytes = providerPackage.payloadBase64.decodeBase64()?.toByteArray()
                ?: return DomainError.Parsing("Invalid base64 data for provider ${providerPackage.providerId}").left()
            if (totalPackageBytes > MAX_PROVIDER_PACKAGE_SYNC_BYTES - bytes.size) {
                return DomainError.Storage("Provider packages in the Google Drive backup exceed the 128 MiB limit").left()
            }
            totalPackageBytes += bytes.size
            if (!bytes
                    .toByteString()
                    .sha256()
                    .hex()
                    .equals(providerPackage.sha256, ignoreCase = true)
            ) {
                return DomainError.Security("Checksum mismatch for provider ${providerPackage.providerId} in Google Drive backup").left()
            }
            packageBytes.add(providerPackage to bytes)
        }
        val providerLoader = providerLoaderProvider?.invoke()
        if (packageBytes.isNotEmpty() && providerLoader == null) {
            return DomainError.Storage("Provider package restore is unavailable on this platform").left()
        }
        val installedPackagesById =
            if (packageBytes.isEmpty()) {
                emptyMap()
            } else {
                when (val result = providerLoader?.exportInstalledPackages()) {
                    is Either.Left -> return result.value.left()
                    is Either.Right -> result.value.associateBy { it.providerId }
                    null -> return DomainError.Storage("Provider package restore is unavailable on this platform").left()
                }
            }
        for ((providerPackage, bytes) in packageBytes) {
            val expectedId = ProviderId(providerPackage.providerId)
            if (
                installedPackagesById[expectedId]
                    ?.sha256
                    ?.equals(providerPackage.sha256, ignoreCase = true) == true
            ) {
                continue
            }
            when (val result = providerLoader?.installPackageArchive(expectedId, bytes, providerPackage.sha256)) {
                is Either.Left -> return result.value.left()
                is Either.Right -> if (result.value.manifest.id != expectedId) {
                    return DomainError.Security("Restored provider ID does not match ${expectedId.value}").left()
                }
                null -> return DomainError.Storage("Provider package restore is unavailable on this platform").left()
            }
        }

        for (bookmark in bundle.library.bookmarks) {
            bookmarkDao.insertBookmark(
                BookmarkEntity(
                    mediaId = bookmark.mediaId,
                    status = bookmark.status,
                    animeJson = bookmark.animeJson,
                    timestamp = bookmark.updatedAt,
                )
            )
        }

        val historyEntities = bundle.history.map {
            WatchHistoryEntity(
                mediaId = it.mediaId,
                episodeNumber = it.episodeNumber,
                position = it.position,
                duration = it.duration,
                timestamp = it.timestamp,
            )
        }
        watchHistoryDao.insertWatchHistories(historyEntities)

        bundle.appSettings.playerSettings?.let { dto ->
            playerSettingsRepositoryProvider?.invoke()?.updateFromDto(dto)
        }

        themeSettingsDelegateProvider?.invoke()?.let { delegate ->
            val mode = runCatching { ThemeMode.valueOf(bundle.appSettings.themeMode) }.getOrNull()
            if (mode != null) {
                delegate.setThemeMode(mode)
            }
            delegate.setAmoledMode(bundle.appSettings.isAmoled)
            delegate.setBlurEnabled(bundle.appSettings.isBlurEnabled)
        }

        for ((providerId, settingsMap) in bundle.extensionState.providerSettings) {
            for ((key, value) in settingsMap) {
                settingsDao.insertProviderSetting(providerId, key, value)
            }
        }

        val extensionRepo = extensionRepoRepositoryProvider?.invoke()
        if (extensionRepo != null) {
            for (repo in bundle.extensionRepositories) {
                extensionRepo.addRepository(repo)
            }
        }
        return Unit.right()
    }

    private fun ProviderPackageArchive.toSyncPackage(): SyncProviderPackage =
        SyncProviderPackage(
            providerId = providerId.value,
            sha256 = sha256,
            modifiedAtMillis = modifiedAtMillis,
            payloadBase64 = bytes.toByteString().base64(),
        )
}
