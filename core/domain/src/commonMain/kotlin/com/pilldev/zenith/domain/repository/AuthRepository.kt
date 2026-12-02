package com.pilldev.zenith.domain.repository

import kotlinx.coroutines.flow.Flow

public interface AuthRepository {
    public suspend fun saveGoogleTokens(
        accessToken: String?,
        refreshToken: String?,
    )

    public suspend fun getGoogleAccessToken(): String?

    public suspend fun getGoogleRefreshToken(): String?

    public suspend fun setGooglePromptFinished(finished: Boolean)

    public suspend fun isGooglePromptFinished(): Boolean

    public fun isGooglePromptFinishedFlow(): Flow<Boolean>

    public suspend fun saveGoogleName(name: String)

    public suspend fun getGoogleName(): String?

    public suspend fun saveGoogleAvatar(avatar: String)

    public suspend fun getGoogleAvatar(): String?

    public suspend fun logoutGoogle()

    public suspend fun isGoogleLoggedIn(): Boolean

    public suspend fun saveLastVoiceover(
        animeId: Int,
        voiceoverName: String,
    )

    public suspend fun getLastVoiceover(animeId: Int): String?

    public suspend fun saveLastPlayer(
        animeId: Int,
        playerName: String,
    )

    public suspend fun getLastPlayer(animeId: Int): String?

    public suspend fun saveGoogleTokenExpiration(expiresAtTimestamp: Long)

    public suspend fun getGoogleTokenExpiration(): Long

    public suspend fun saveLastSyncTime(timestamp: Long)

    public suspend fun getLastSyncTime(): Long
}
