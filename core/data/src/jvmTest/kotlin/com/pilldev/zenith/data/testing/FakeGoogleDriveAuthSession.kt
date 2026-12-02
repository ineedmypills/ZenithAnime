package com.pilldev.zenith.data.testing

import com.pilldev.zenith.data.GoogleDriveAuthSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeGoogleDriveAuthSession(
    var validAccessToken: String? = "mock_access_token",
) : GoogleDriveAuthSession {
    override val authState: Flow<Boolean> = MutableStateFlow(validAccessToken != null)

    override suspend fun fetchUserInfo(accessToken: String): Boolean = true

    override suspend fun handleAuthorizationResponse(responseUrl: String): Boolean = true

    override suspend fun getValidAccessToken(): String? = validAccessToken

    override fun getAuthorizationRequestUrl(): String? = null
}
