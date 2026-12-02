package com.pilldev.zenith.data

import kotlinx.coroutines.flow.Flow

public interface GoogleDriveAuthSession {
    public val authState: Flow<Boolean>

    public suspend fun fetchUserInfo(accessToken: String): Boolean

    public suspend fun handleAuthorizationResponse(responseUrl: String): Boolean

    public suspend fun getValidAccessToken(): String?

    public fun getAuthorizationRequestUrl(): String?
}
