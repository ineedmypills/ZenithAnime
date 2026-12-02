package com.pilldev.zenith.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pilldev.zenith.data.local.MediaExternalIdEntity
import com.pilldev.zenith.data.local.ProviderSettingEntity
import com.pilldev.zenith.data.local.SettingsEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

@Dao
abstract class ZenithSettingsDao {
    @Query("SELECT settingValue FROM settingsEntity WHERE `key` = :key LIMIT 1")
    abstract suspend fun getSettingValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertSetting(setting: SettingsEntity)

    @Query("DELETE FROM settingsEntity WHERE `key` = :key")
    abstract suspend fun deleteSetting(key: String)

    @Query("SELECT * FROM settingsEntity")
    abstract suspend fun getAllSettings(): List<SettingsEntity>

    @Query("SELECT * FROM settingsEntity")
    abstract fun observeAllSettingsFlow(): Flow<List<SettingsEntity>>

    @Query("SELECT settingValue FROM settingsEntity WHERE `key` = :key LIMIT 1")
    abstract fun observeSetting(key: String): Flow<String?>

    // Provider settings
    @Query("SELECT value FROM provider_setting WHERE providerId = :providerId AND `key` = :key LIMIT 1")
    abstract suspend fun getProviderSetting(
        providerId: String,
        key: String
    ): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertProviderSetting(setting: ProviderSettingEntity)

    suspend fun insertProviderSetting(
        providerId: String,
        key: String,
        value: String
    ) {
        insertProviderSetting(ProviderSettingEntity(providerId, key, value))
    }

    @Query("SELECT * FROM provider_setting WHERE providerId = :providerId")
    abstract suspend fun getAllProviderSettings(providerId: String): List<ProviderSettingEntity>

    @Query("SELECT * FROM provider_setting")
    abstract fun observeAllProviderSettings(): Flow<List<ProviderSettingEntity>>

    @Query("SELECT * FROM provider_setting")
    abstract suspend fun getAllProviderSettingsEntities(): List<ProviderSettingEntity>

    open suspend fun getAllProviderSettings(): Map<String, Map<String, String>> =
        getAllProviderSettingsEntities()
            .groupBy { it.providerId }
            .mapValues { (_, settings) -> settings.associate { it.key to it.value } }

    @Query("SELECT value FROM provider_setting WHERE providerId = :providerId AND `key` = :key LIMIT 1")
    abstract fun observeProviderSetting(
        providerId: String,
        key: String
    ): Flow<String?>

    @Query("DELETE FROM provider_setting WHERE providerId = :providerId AND `key` = :key")
    abstract suspend fun deleteProviderSetting(
        providerId: String,
        key: String
    )

    @Query("DELETE FROM provider_setting WHERE providerId = :providerId")
    abstract suspend fun deleteAllProviderSettings(providerId: String)

    // Media external id
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertExternalId(externalId: MediaExternalIdEntity)

    suspend fun insertExternalId(
        mediaId: String,
        providerId: String,
        externalId: String
    ) {
        insertExternalId(MediaExternalIdEntity(mediaId, providerId, externalId))
    }

    @Query("SELECT externalId FROM media_external_id WHERE mediaId = :mediaId AND providerId = :providerId LIMIT 1")
    abstract suspend fun getExternalId(
        mediaId: String,
        providerId: String
    ): String?

    @Query("SELECT * FROM media_external_id WHERE mediaId = :mediaId")
    abstract suspend fun getExternalIdsForMedia(mediaId: String): List<MediaExternalIdEntity>

    @Query("SELECT mediaId FROM media_external_id WHERE providerId = :providerId AND externalId = :externalId LIMIT 1")
    abstract suspend fun getMediaIdByExternalId(
        providerId: String,
        externalId: String
    ): String?

    @Query("DELETE FROM media_external_id WHERE mediaId = :mediaId")
    abstract suspend fun deleteExternalIdsForMedia(mediaId: String)

    // Synchronous helper wrappers using runBlocking for backward-compatibility with constructors
    open fun getString(
        key: String,
        default: String = ""
    ): String = runBlocking { getSettingValue(key) } ?: default

    open fun getBoolean(
        key: String,
        default: Boolean = false
    ): Boolean {
        val valStr = runBlocking { getSettingValue(key) } ?: return default
        return valStr.toBooleanStrictOrNull() ?: default
    }

    open fun getInt(
        key: String,
        default: Int = 0
    ): Int {
        val valStr = runBlocking { getSettingValue(key) } ?: return default
        return valStr.toIntOrNull() ?: default
    }

    open fun getLong(
        key: String,
        default: Long = 0L
    ): Long {
        val valStr = runBlocking { getSettingValue(key) } ?: return default
        return valStr.toLongOrNull() ?: default
    }

    open fun getFloat(
        key: String,
        default: Float = 0f
    ): Float {
        val valStr = runBlocking { getSettingValue(key) } ?: return default
        return valStr.toFloatOrNull() ?: default
    }

    open fun putString(
        key: String,
        value: String
    ) {
        runBlocking { insertSetting(SettingsEntity(key, value)) }
    }

    open fun putBoolean(
        key: String,
        value: Boolean
    ) {
        runBlocking { insertSetting(SettingsEntity(key, value.toString())) }
    }

    open fun putInt(
        key: String,
        value: Int
    ) {
        runBlocking { insertSetting(SettingsEntity(key, value.toString())) }
    }

    open fun putLong(
        key: String,
        value: Long
    ) {
        runBlocking { insertSetting(SettingsEntity(key, value.toString())) }
    }

    open fun putFloat(
        key: String,
        value: Float
    ) {
        runBlocking { insertSetting(SettingsEntity(key, value.toString())) }
    }

    open fun remove(key: String) {
        runBlocking { deleteSetting(key) }
    }

    open fun getAllSettingsList(): List<SettingsEntity> = runBlocking { getAllSettings() }

    open fun observeAllSettings(): Flow<Map<String, String>> = observeAllSettingsFlow().map { list -> list.associate { it.key to it.settingValue } }

    open fun isFeedbackDisabled(): Boolean = getBoolean(KEY_FEEDBACK_DISABLED, false)

    open fun setFeedbackDisabled(disabled: Boolean = true) = putBoolean(KEY_FEEDBACK_DISABLED, disabled)

    open fun isFeedbackPostponed(): Boolean {
        val postponedUntil = getLong(KEY_FEEDBACK_POSTPONED_UNTIL, 0L)
        val now = kotlin.time.Clock.System
            .now()
            .toEpochMilliseconds()
        return now < postponedUntil
    }

    open fun postponeFeedback(days: Int = DEFAULT_POSTPONE_DAYS) {
        val now = kotlin.time.Clock.System
            .now()
            .toEpochMilliseconds()
        val postponedUntil = now + (days * 86_400_000L)
        putLong(KEY_FEEDBACK_POSTPONED_UNTIL, postponedUntil)
    }

    open fun getEpisodesWatchedCount(): Int = getInt(KEY_EPISODES_WATCHED_COUNT, 0)

    open fun recordEpisodeCompleted(): Int {
        val newCount = getEpisodesWatchedCount() + 1
        putInt(KEY_EPISODES_WATCHED_COUNT, newCount)
        return newCount
    }

    open fun getBookmarksAddedCount(): Int = getInt(KEY_BOOKMARKS_ADDED_COUNT, 0)

    open fun recordBookmarkAdded(): Int {
        val newCount = getBookmarksAddedCount() + 1
        putInt(KEY_BOOKMARKS_ADDED_COUNT, newCount)
        return newCount
    }

    open fun shouldShowDopamineFeedback(): Boolean {
        if (isFeedbackDisabled()) return false
        if (isFeedbackPostponed()) return false
        val episodes = getEpisodesWatchedCount()
        val bookmarks = getBookmarksAddedCount()
        return episodes >= MIN_ENGAGEMENT_THRESHOLD || bookmarks >= MIN_ENGAGEMENT_THRESHOLD
    }

    open fun recordFeedbackPromptDismissed() {
        postponeFeedback(DEFAULT_POSTPONE_DAYS)
    }

    companion object {
        const val KEY_FEEDBACK_DISABLED = "feedback_prompt_disabled"
        const val KEY_FEEDBACK_POSTPONED_UNTIL = "feedback_prompt_postponed_until"
        const val KEY_EPISODES_WATCHED_COUNT = "feedback_episodes_watched_count"
        const val KEY_BOOKMARKS_ADDED_COUNT = "feedback_bookmarks_added_count"
        const val MIN_ENGAGEMENT_THRESHOLD = 3
        const val DEFAULT_POSTPONE_DAYS = 14
    }
}
