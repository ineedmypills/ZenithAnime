package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

public class FakeAuthRepository : AuthRepository {
    public var googleAccessToken: String? = null
    public var googleRefreshToken: String? = null
    public var googlePromptFinished: Boolean = false
    public val isGooglePromptFinishedFlow: MutableStateFlow<Boolean> = MutableStateFlow(false)
    public var googleName: String? = null
    public var googleAvatar: String? = null
    public var googleTokenExpiration: Long = 0L
    public var lastSyncTime: Long = 0L

    public val lastVoiceovers: MutableMap<Int, String> = mutableMapOf()
    public val lastPlayers: MutableMap<Int, String> = mutableMapOf()

    override suspend fun saveGoogleTokens(
        accessToken: String?,
        refreshToken: String?
    ) {
        googleAccessToken = accessToken
        googleRefreshToken = refreshToken
    }

    override suspend fun getGoogleAccessToken(): String? = googleAccessToken

    override suspend fun getGoogleRefreshToken(): String? = googleRefreshToken

    override suspend fun setGooglePromptFinished(finished: Boolean) {
        googlePromptFinished = finished
        isGooglePromptFinishedFlow.value = finished
    }

    override suspend fun isGooglePromptFinished(): Boolean = googlePromptFinished

    override fun isGooglePromptFinishedFlow(): Flow<Boolean> = isGooglePromptFinishedFlow

    override suspend fun saveGoogleName(name: String) {
        googleName = name
    }

    override suspend fun getGoogleName(): String? = googleName

    override suspend fun saveGoogleAvatar(avatar: String) {
        googleAvatar = avatar
    }

    override suspend fun getGoogleAvatar(): String? = googleAvatar

    override suspend fun logoutGoogle() {
        googleAccessToken = null
        googleRefreshToken = null
        googleName = null
        googleAvatar = null
    }

    override suspend fun isGoogleLoggedIn(): Boolean = googleAccessToken != null

    override suspend fun saveLastVoiceover(
        animeId: Int,
        voiceoverName: String
    ) {
        lastVoiceovers[animeId] = voiceoverName
    }

    override suspend fun getLastVoiceover(animeId: Int): String? = lastVoiceovers[animeId]

    override suspend fun saveLastPlayer(
        animeId: Int,
        playerName: String
    ) {
        lastPlayers[animeId] = playerName
    }

    override suspend fun getLastPlayer(animeId: Int): String? = lastPlayers[animeId]

    override suspend fun saveGoogleTokenExpiration(expiresAtTimestamp: Long) {
        googleTokenExpiration = expiresAtTimestamp
    }

    override suspend fun getGoogleTokenExpiration(): Long = googleTokenExpiration

    override suspend fun saveLastSyncTime(timestamp: Long) {
        lastSyncTime = timestamp
    }

    override suspend fun getLastSyncTime(): Long = lastSyncTime
}
