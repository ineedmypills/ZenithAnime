package com.pilldev.zenith.data

import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import me.tatarka.inject.annotations.Inject

@AppScope
open class AuthManager
    @Inject
    constructor(
        private val settingsDao: ZenithSettingsDao,
    ) : AuthRepository {
        private companion object {
            private const val GOOGLE_ACCESS_TOKEN = "google_access_token"
            private const val GOOGLE_REFRESH_TOKEN = "google_refresh_token"
            private const val GOOGLE_NAME = "google_name"
            private const val GOOGLE_AVATAR = "google_avatar"
            private const val IS_GOOGLE_PROMPT_FINISHED = "is_google_prompt_finished"
            private const val GOOGLE_TOKEN_EXPIRATION = "google_token_expiration"
            private const val GOOGLE_LAST_SYNC_TIME = "google_last_sync_time"
        }

        override suspend fun saveGoogleTokens(
            accessToken: String?,
            refreshToken: String?,
        ) {
            if (accessToken != null) {
                settingsDao.putString(
                    GOOGLE_ACCESS_TOKEN,
                    accessToken,
                )
            } else {
                settingsDao.remove(GOOGLE_ACCESS_TOKEN)
            }
            if (refreshToken != null) {
                settingsDao.putString(
                    GOOGLE_REFRESH_TOKEN,
                    refreshToken,
                )
            } else {
                settingsDao.remove(GOOGLE_REFRESH_TOKEN)
            }
        }

        override suspend fun getGoogleAccessToken(): String? = settingsDao.getString(GOOGLE_ACCESS_TOKEN).ifEmpty { null }

        override suspend fun getGoogleRefreshToken(): String? = settingsDao.getString(GOOGLE_REFRESH_TOKEN).ifEmpty { null }

        override suspend fun setGooglePromptFinished(finished: Boolean) {
            settingsDao.putBoolean(IS_GOOGLE_PROMPT_FINISHED, finished)
        }

        override suspend fun isGooglePromptFinished(): Boolean = settingsDao.getBoolean(IS_GOOGLE_PROMPT_FINISHED, false)

        override fun isGooglePromptFinishedFlow(): Flow<Boolean> = settingsDao.observeAllSettings().map { it[IS_GOOGLE_PROMPT_FINISHED]?.toBooleanStrictOrNull() ?: false }

        override suspend fun saveGoogleName(name: String) {
            settingsDao.putString(GOOGLE_NAME, name)
        }

        override suspend fun getGoogleName(): String? = settingsDao.getString(GOOGLE_NAME).ifEmpty { null }

        override suspend fun saveGoogleAvatar(avatar: String) {
            settingsDao.putString(GOOGLE_AVATAR, avatar)
        }

        override suspend fun getGoogleAvatar(): String? = settingsDao.getString(GOOGLE_AVATAR).ifEmpty { null }

        override suspend fun logoutGoogle() {
            settingsDao.remove(GOOGLE_ACCESS_TOKEN)
            settingsDao.remove(GOOGLE_REFRESH_TOKEN)
            settingsDao.remove(GOOGLE_NAME)
            settingsDao.remove(GOOGLE_AVATAR)
            settingsDao.remove(GOOGLE_TOKEN_EXPIRATION)
            settingsDao.remove(GOOGLE_LAST_SYNC_TIME)
        }

        override suspend fun isGoogleLoggedIn(): Boolean {
            val accessToken = getGoogleAccessToken()
            val refreshToken = getGoogleRefreshToken()
            return !accessToken.isNullOrBlank() || !refreshToken.isNullOrBlank()
        }

        override suspend fun saveLastVoiceover(
            animeId: Int,
            voiceoverName: String,
        ) {
            settingsDao.putString("${animeId}_voiceover", voiceoverName)
            settingsDao.putString("global_voiceover", voiceoverName)
        }

        override suspend fun getLastVoiceover(animeId: Int): String? {
            val specific = settingsDao.getString("${animeId}_voiceover")
            if (specific.isNotEmpty()) return specific
            return settingsDao.getString("global_voiceover").ifEmpty { null }
        }

        override suspend fun saveLastPlayer(
            animeId: Int,
            playerName: String,
        ) {
            settingsDao.putString("${animeId}_player", playerName)
        }

        override suspend fun getLastPlayer(animeId: Int): String? = settingsDao.getString("${animeId}_player").ifEmpty { null }

        override suspend fun saveGoogleTokenExpiration(expiresAtTimestamp: Long) {
            settingsDao.putString(GOOGLE_TOKEN_EXPIRATION, expiresAtTimestamp.toString())
        }

        override suspend fun getGoogleTokenExpiration(): Long = settingsDao.getString(GOOGLE_TOKEN_EXPIRATION, "0").toLongOrNull() ?: 0L

        override suspend fun saveLastSyncTime(timestamp: Long) {
            settingsDao.putString(GOOGLE_LAST_SYNC_TIME, timestamp.toString())
        }

        override suspend fun getLastSyncTime(): Long = settingsDao.getString(GOOGLE_LAST_SYNC_TIME, "0").toLongOrNull() ?: 0L
    }
