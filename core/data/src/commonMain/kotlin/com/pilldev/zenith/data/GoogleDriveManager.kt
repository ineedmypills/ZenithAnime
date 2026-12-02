package com.pilldev.zenith.data

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.local.dao.ZenithBookmarkDao
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.data.local.dao.ZenithWatchHistoryDao
import com.pilldev.zenith.data.local.entity.WatchHistoryEntity
import com.pilldev.zenith.data.sync.DefaultSyncBundleCodec
import com.pilldev.zenith.data.sync.GoogleDriveAppDataClient
import com.pilldev.zenith.data.sync.SyncBundleMerger
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.SettingsDto
import com.pilldev.zenith.domain.model.ZenithSyncBundle
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.DriveSyncRepository
import com.pilldev.zenith.domain.repository.ExtensionRepoRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderLoader
import io.ktor.client.HttpClient
import io.ktor.client.request.head
import io.ktor.http.fromHttpToGmtDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import me.tatarka.inject.annotations.Inject
import kotlin.time.Clock

@AppScope
open class GoogleDriveManager
    @Inject
    constructor(
        private val authSession: GoogleDriveAuthSession,
        private val authManager: AuthManager,
        private val bookmarkDao: ZenithBookmarkDao,
        private val watchHistoryDao: ZenithWatchHistoryDao,
        private val settingsDao: ZenithSettingsDao,
        private val httpClient: HttpClient,
        private val json: Json,
        private val appDispatchers: AppDispatchers,
        private val driveClient: GoogleDriveAppDataClient = GoogleDriveAppDataClient(httpClient, json),
        private val bundleCodec: com.pilldev.zenith.domain.model.SyncBundleCodec = DefaultSyncBundleCodec(json),
        private var extensionRepoRepository: ExtensionRepoRepository? = null,
        private var themeSettingsDelegate: com.pilldev.zenith.domain.model.ThemeSettingsDelegate? = null,
    ) : DriveSyncRepository {
        private val logger = Logger.withTag("GoogleDriveManager")

        public companion object {
            public const val BUNDLE_FILE_NAME: String = "zenith_backup.bundle.gz"
        }

        override suspend fun fetchUserInfo(accessToken: String): Boolean = authSession.fetchUserInfo(accessToken)

        override fun getAuthorizationRequestUrl(): String? = authSession.getAuthorizationRequestUrl()

        override suspend fun handleAuthorizationResponse(responseUrl: String): Boolean = authSession.handleAuthorizationResponse(responseUrl)

        override suspend fun getValidAccessToken(): String? = authSession.getValidAccessToken()

        private var playerSettingsRepositoryProvider: (() -> PlayerSettingsRepository)? = null
        private var extensionRepoRepositoryProvider: (() -> ExtensionRepoRepository?)? = null
        private var themeSettingsDelegateProvider: (() -> com.pilldev.zenith.domain.model.ThemeSettingsDelegate?)? = null
        private var providerLoaderProvider: (() -> ProviderLoader?)? = null

        public fun setPlayerSettingsRepository(provider: () -> PlayerSettingsRepository) {
            playerSettingsRepositoryProvider = provider
        }

        public fun setThemeSettingsDelegate(provider: () -> com.pilldev.zenith.domain.model.ThemeSettingsDelegate) {
            themeSettingsDelegateProvider = provider
        }

        public fun setExtensionRepoRepository(provider: () -> ExtensionRepoRepository) {
            extensionRepoRepositoryProvider = provider
        }

        public fun setProviderLoader(provider: () -> ProviderLoader) {
            providerLoaderProvider = provider
        }

        private val localSyncBundleStore: com.pilldev.zenith.data.sync.LocalSyncBundleStore
            get() = com.pilldev.zenith.data.sync.LocalSyncBundleStore(
                bookmarkDao = bookmarkDao,
                watchHistoryDao = watchHistoryDao,
                settingsDao = settingsDao,
                playerSettingsRepositoryProvider = playerSettingsRepositoryProvider,
                extensionRepoRepositoryProvider = extensionRepoRepositoryProvider ?: { extensionRepoRepository },
                themeSettingsDelegateProvider = themeSettingsDelegateProvider ?: { themeSettingsDelegate },
                providerLoaderProvider = providerLoaderProvider,
            )

        override suspend fun getLastSyncTime(): Long = authManager.getLastSyncTime()

        override suspend fun checkTimeSync(): Boolean {
            return withContext(appDispatchers.io) {
                try {
                    withTimeoutOrNull(3000L) {
                        val response = httpClient.head("https://www.google.com")
                        val dateHeader = response.headers["Date"] ?: return@withTimeoutOrNull true
                        val serverTime = try {
                            dateHeader.fromHttpToGmtDate().timestamp
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            return@withTimeoutOrNull true
                        }
                        val localTime = Clock.System.now().toEpochMilliseconds()
                        val diff = if (serverTime > localTime) serverTime - localTime else localTime - serverTime
                        diff <= 5 * 60 * 1000L
                    } ?: true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    true
                }
            }
        }

        override suspend fun getRemoteBundle(): ZenithSyncBundle? {
            if (!authManager.isGoogleLoggedIn()) return null
            val token = getValidAccessToken() ?: return null
            val fileId = driveClient.findFileId(token, BUNDLE_FILE_NAME) ?: return null
            val bytes = driveClient.readFileBytes(token, fileId) ?: return null
            return when (val decoded = bundleCodec.decode(bytes)) {
                is arrow.core.Either.Right -> decoded.value
                is arrow.core.Either.Left -> null
            }
        }

        override suspend fun uploadBundle(bundle: ZenithSyncBundle): Boolean {
            if (!authManager.isGoogleLoggedIn()) return false
            val token = getValidAccessToken() ?: return false
            val compressedBytes = bundleCodec.encode(bundle)
            val fileId = driveClient.findFileId(token, BUNDLE_FILE_NAME)
            val success = if (fileId == null) {
                driveClient.createFile(token, BUNDLE_FILE_NAME, compressedBytes, "application/gzip")
            } else {
                driveClient.updateFile(token, fileId, compressedBytes, "application/gzip")
            }
            if (success) {
                authManager.saveLastSyncTime(Clock.System.now().toEpochMilliseconds())
            }
            return success
        }

        override suspend fun syncBundle(): Either<DomainError, Unit> {
            if (!authManager.isGoogleLoggedIn()) {
                return DomainError.Auth("Google Drive account is not connected").left()
            }
            if (!checkTimeSync()) {
                return DomainError.Network("System clock is not synchronized").left()
            }
            val token = getValidAccessToken() ?: return DomainError.Auth("Google Drive access token is unavailable").left()
            return try {
                val localBundle = when (val result = buildLocalSyncBundle()) {
                    is Either.Left -> return result.value.left()
                    is Either.Right -> result.value
                }
                val fileId = driveClient.findFileId(token, BUNDLE_FILE_NAME)

                if (fileId == null) {
                    val encoded = bundleCodec.encode(localBundle)
                    val created = driveClient.createFile(token, BUNDLE_FILE_NAME, encoded, "application/gzip")
                    if (created) {
                        authManager.saveLastSyncTime(Clock.System.now().toEpochMilliseconds())
                        Unit.right()
                    } else {
                        DomainError.Network("Failed to create Google Drive sync bundle").left()
                    }
                } else {
                    val remoteBytes = driveClient.readFileBytes(token, fileId)
                        ?: return DomainError.Network("Failed to download the Google Drive sync bundle").left()
                    val remoteBundle = when (val result = bundleCodec.decode(remoteBytes)) {
                        is Either.Left -> return result.value.left()
                        is Either.Right -> result.value
                    }
                    val mergedBundle = SyncBundleMerger.merge(localBundle, remoteBundle)
                    when (val result = applyMergedSyncBundle(mergedBundle)) {
                        is Either.Left -> return result.value.left()
                        is Either.Right -> Unit
                    }

                    val encodedMerged = bundleCodec.encode(mergedBundle)
                    val updated = driveClient.updateFile(token, fileId, encodedMerged, "application/gzip")
                    if (updated) {
                        authManager.saveLastSyncTime(Clock.System.now().toEpochMilliseconds())
                        Unit.right()
                    } else {
                        DomainError.Network("Failed to update Google Drive sync bundle").left()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.e(e) { "GoogleDriveManager: syncBundle failed" }
                DomainError.Unknown("Google Drive sync failed: ${e.message}", e).left()
            }
        }

        override suspend fun getRemoteSettings(): SettingsDto? {
            val remoteBundle = getRemoteBundle()
            if (remoteBundle?.appSettings?.playerSettings != null) {
                return remoteBundle.appSettings.playerSettings
            }
            if (!authManager.isGoogleLoggedIn()) return null
            val token = getValidAccessToken() ?: return null
            return getRemoteSettingsFromDrive(token)
        }

        private suspend fun getRemoteSettingsFromDrive(token: String): SettingsDto? {
            return try {
                val fileId = driveClient.findFileId(token, "settings.json") ?: return null
                val textBytes = driveClient.readFileBytes(token, fileId) ?: return null
                json.decodeFromString<SettingsDto>(textBytes.decodeToString())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.e(e) { "GoogleDriveManager: Fetch remote settings failed" }
                null
            }
        }

        private suspend fun uploadSettingsToDrive(
            token: String,
            localDto: SettingsDto
        ): Boolean =
            try {
                val content = json.encodeToString(localDto)
                val fileId = driveClient.findFileId(token, "settings.json")
                if (fileId == null) {
                    driveClient.createFileText(token, "settings.json", content)
                } else {
                    driveClient.updateFileText(token, fileId, content)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.e(e) { "GoogleDriveManager: Upload settings failed" }
                false
            }

        override suspend fun uploadSettings(settings: SettingsDto): Boolean {
            if (!authManager.isGoogleLoggedIn()) return false
            val token = getValidAccessToken() ?: return false
            val success = uploadSettingsToDrive(token, settings)
            if (success) {
                authManager.saveLastSyncTime(Clock.System.now().toEpochMilliseconds())
            }
            return success
        }

        override suspend fun syncSettings(): Boolean {
            if (!authManager.isGoogleLoggedIn() || !checkTimeSync()) return false
            val token = getValidAccessToken() ?: return false
            val remoteSettings = getRemoteSettingsFromDrive(token)
            val localSettings = playerSettingsRepositoryProvider?.invoke()?.getSettingsAsDto()

            if (remoteSettings != null && localSettings != null) {
                val mergedHistory = SyncBundleMerger.mergeWatchHistory(localSettings.watchHistory, remoteSettings.watchHistory)
                if (localSettings.updatedAt > remoteSettings.updatedAt) {
                    val winner = localSettings.copy(watchHistory = mergedHistory)
                    uploadSettingsToDrive(token, winner)
                    saveSyncedWatchHistory(mergedHistory)
                } else {
                    val winner = remoteSettings.copy(watchHistory = mergedHistory)
                    playerSettingsRepositoryProvider?.invoke()?.updateFromDto(winner)
                    if (mergedHistory != remoteSettings.watchHistory) {
                        uploadSettingsToDrive(token, winner)
                    }
                }
            } else if (remoteSettings != null) {
                playerSettingsRepositoryProvider?.invoke()?.updateFromDto(remoteSettings)
            } else if (localSettings != null) {
                uploadSettingsToDrive(token, localSettings)
            }
            authManager.saveLastSyncTime(Clock.System.now().toEpochMilliseconds())
            return true
        }

        private suspend fun saveSyncedWatchHistory(merged: List<com.pilldev.zenith.domain.model.WatchHistoryDto>) {
            if (merged.isEmpty()) return
            watchHistoryDao.insertWatchHistories(
                merged.map {
                    WatchHistoryEntity(
                        mediaId = it.animeId.toString(),
                        episodeNumber = it.episodeNumber,
                        position = it.position,
                        duration = it.duration,
                        timestamp = it.timestamp,
                    )
                }
            )
        }

        override suspend fun syncBookmarks(): Boolean = syncBundle().fold({ false }, { true })

        private suspend fun buildLocalSyncBundle(): Either<DomainError, ZenithSyncBundle> = localSyncBundleStore.buildLocalSyncBundle()

        private suspend fun applyMergedSyncBundle(bundle: ZenithSyncBundle): Either<DomainError, Unit> = localSyncBundleStore.applyMergedSyncBundle(bundle)
    }
