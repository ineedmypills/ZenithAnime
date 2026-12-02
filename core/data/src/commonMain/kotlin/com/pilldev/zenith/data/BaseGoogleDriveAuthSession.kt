package com.pilldev.zenith.data

import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.repository.AppDispatchers
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Parameters
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlin.time.Clock

public abstract class BaseGoogleDriveAuthSession(
    protected val httpClient: HttpClient,
    protected val authManager: AuthManager,
    protected val appDispatchers: AppDispatchers,
) : GoogleDriveAuthSession {
    protected val _authState: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val authState: Flow<Boolean> = _authState.asStateFlow()

    protected abstract val clientId: String
    protected open val clientSecret: String? get() = null
    protected abstract val redirectUri: String

    protected open fun consumeCodeVerifier(): String? = null

    override suspend fun fetchUserInfo(accessToken: String): Boolean =
        withContext(appDispatchers.io) {
            try {
                val response: GoogleUserInfoResponse =
                    httpClient
                        .get("https://www.googleapis.com/oauth2/v3/userinfo") {
                            header("Authorization", "Bearer $accessToken")
                        }.body()

                val name = response.name ?: response.given_name ?: response.email ?: "Google User"
                authManager.saveGoogleName(name)
                response.picture?.let { authManager.saveGoogleAvatar(it) }
                _authState.value = true
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.withTag("GoogleDriveAuth").e(e) { "Failed to fetch user info" }
                false
            }
        }

    override suspend fun handleAuthorizationResponse(responseUrl: String): Boolean =
        withContext(appDispatchers.io) {
            val input = responseUrl.trim()
            if (input.isBlank()) return@withContext false

            val code =
                if (input.contains("code=")) {
                    input.substringAfter("code=").substringBefore("&")
                } else {
                    input
                }

            if (code.startsWith("ya29.")) {
                authManager.saveGoogleTokens(accessToken = code, refreshToken = null)
                return@withContext fetchUserInfo(code)
            }

            try {
                val effectiveClientId = clientId
                val effectiveClientSecret = clientSecret
                val verifier = consumeCodeVerifier()

                val httpResponse =
                    httpClient.submitForm(
                        url = "https://oauth2.googleapis.com/token",
                        formParameters =
                            Parameters.build {
                                append("code", code)
                                append("client_id", effectiveClientId)
                                effectiveClientSecret?.let { append("client_secret", it) }
                                verifier?.let { append("code_verifier", it) }
                                append("grant_type", "authorization_code")
                                append("redirect_uri", redirectUri)
                            },
                    )

                if (!httpResponse.status.isSuccess()) {
                    val bodyText = httpResponse.bodyAsText()
                    Logger.withTag("GoogleDriveAuth").e {
                        "Token exchange failed: status=${httpResponse.status}, body=$bodyText"
                    }
                    _authState.value = false
                    return@withContext false
                }

                val response: GoogleTokenResponse = httpResponse.body()
                val now = Clock.System.now().toEpochMilliseconds()
                val expiresAt = now + (response.expires_in * 1000L)
                val existingRefreshToken = authManager.getGoogleRefreshToken()
                val refreshTokenToSave = response.refresh_token ?: existingRefreshToken

                authManager.saveGoogleTokens(
                    accessToken = response.access_token,
                    refreshToken = refreshTokenToSave,
                )
                authManager.saveGoogleTokenExpiration(expiresAt)
                fetchUserInfo(response.access_token)
                _authState.value = true
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.withTag("GoogleDriveAuth").e(e) { "Failed to exchange code for token" }
                _authState.value = false
                false
            }
        }

    override suspend fun getValidAccessToken(): String? =
        withContext(appDispatchers.io) {
            val currentToken = authManager.getGoogleAccessToken()
            val expiration = authManager.getGoogleTokenExpiration()
            val now = Clock.System.now().toEpochMilliseconds()

            if (!currentToken.isNullOrBlank() && (expiration == 0L || expiration - now > 60_000L)) {
                return@withContext currentToken
            }

            val refreshToken = authManager.getGoogleRefreshToken()
            if (refreshToken.isNullOrBlank()) {
                return@withContext currentToken
            }

            try {
                val effectiveClientId = clientId
                val effectiveClientSecret = clientSecret

                val httpResponse =
                    httpClient.submitForm(
                        url = "https://oauth2.googleapis.com/token",
                        formParameters =
                            Parameters.build {
                                append("client_id", effectiveClientId)
                                effectiveClientSecret?.let { append("client_secret", it) }
                                append("grant_type", "refresh_token")
                                append("refresh_token", refreshToken)
                            },
                    )

                if (!httpResponse.status.isSuccess()) {
                    val bodyText = httpResponse.bodyAsText()
                    Logger.withTag("GoogleDriveAuth").e {
                        "Token refresh failed: status=${httpResponse.status}, body=$bodyText"
                    }
                    return@withContext currentToken
                }

                val response: GoogleTokenResponse = httpResponse.body()
                val newExpiresAt = Clock.System.now().toEpochMilliseconds() + (response.expires_in * 1000L)
                val newRefreshToken = response.refresh_token ?: refreshToken

                authManager.saveGoogleTokens(
                    accessToken = response.access_token,
                    refreshToken = newRefreshToken,
                )
                authManager.saveGoogleTokenExpiration(newExpiresAt)
                _authState.value = true
                response.access_token
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.withTag("GoogleDriveAuth").e(e) { "Failed to refresh token" }
                currentToken
            }
        }
}
