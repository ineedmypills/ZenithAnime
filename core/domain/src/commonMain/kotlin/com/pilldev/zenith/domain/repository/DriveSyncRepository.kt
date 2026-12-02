package com.pilldev.zenith.domain.repository

import arrow.core.Either
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.SettingsDto
import com.pilldev.zenith.domain.model.ZenithSyncBundle

public interface DriveSyncRepository {
    public suspend fun fetchUserInfo(accessToken: String): Boolean

    public fun getAuthorizationRequestUrl(): String?

    public suspend fun handleAuthorizationResponse(responseUrl: String): Boolean

    public suspend fun getValidAccessToken(): String?

    public suspend fun checkTimeSync(): Boolean

    public suspend fun syncBookmarks(): Boolean

    public suspend fun getRemoteSettings(): SettingsDto?

    public suspend fun uploadSettings(settings: SettingsDto): Boolean

    public suspend fun syncSettings(): Boolean

    public suspend fun getLastSyncTime(): Long

    public suspend fun getRemoteBundle(): ZenithSyncBundle?

    public suspend fun uploadBundle(bundle: ZenithSyncBundle): Boolean

    public suspend fun syncBundle(): Either<DomainError, Unit>
}
