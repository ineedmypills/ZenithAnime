package com.pilldev.zenith.domain.testing

import arrow.core.Either
import arrow.core.right
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.SettingsDto
import com.pilldev.zenith.domain.model.ZenithSyncBundle
import com.pilldev.zenith.domain.repository.DriveSyncRepository

public class FakeDriveSyncRepository : DriveSyncRepository {
    public var userInfoSuccess: Boolean = true
    public var authResponseSuccess: Boolean = true
    public var validAccessToken: String? = "mock_token"
    public var timeSyncResult: Boolean = true
    public var syncBookmarksResult: Boolean = true
    public var remoteSettings: SettingsDto? = null
    public var uploadSettingsResult: Boolean = true
    public var syncSettingsResult: Boolean = true
    public var lastSyncTime: Long = 0L
    public var remoteBundle: ZenithSyncBundle? = null
    public var uploadBundleResult: Boolean = true
    public var syncBundleResult: Either<DomainError, Unit> = Unit.right()

    override suspend fun fetchUserInfo(accessToken: String): Boolean = userInfoSuccess

    override fun getAuthorizationRequestUrl(): String? = null

    override suspend fun handleAuthorizationResponse(responseUrl: String): Boolean = authResponseSuccess

    override suspend fun getValidAccessToken(): String? = validAccessToken

    override suspend fun checkTimeSync(): Boolean = timeSyncResult

    override suspend fun syncBookmarks(): Boolean = syncBookmarksResult

    override suspend fun getRemoteSettings(): SettingsDto? = remoteSettings

    override suspend fun uploadSettings(settings: SettingsDto): Boolean {
        remoteSettings = settings
        return uploadSettingsResult
    }

    override suspend fun syncSettings(): Boolean = syncSettingsResult

    override suspend fun getLastSyncTime(): Long = lastSyncTime

    override suspend fun getRemoteBundle(): ZenithSyncBundle? = remoteBundle

    override suspend fun uploadBundle(bundle: ZenithSyncBundle): Boolean {
        remoteBundle = bundle
        return uploadBundleResult
    }

    override suspend fun syncBundle(): Either<DomainError, Unit> = syncBundleResult
}
