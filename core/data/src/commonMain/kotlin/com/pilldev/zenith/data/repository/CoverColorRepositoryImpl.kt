package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.CoverColorRepository
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject

@AppScope
public class CoverColorRepositoryImpl
    @Inject
    constructor(
        private val settingsDao: ZenithSettingsDao,
        private val appDispatchers: AppDispatchers,
    ) : CoverColorRepository {
        public companion object {
            private const val KEY_PREFIX = "cover_color:"
        }

        private fun buildKey(
            provider: String,
            url: String,
        ): String = "$KEY_PREFIX${provider.lowercase().trim()}|$url"

        override suspend fun getColor(
            provider: String,
            url: String,
        ): Long? =
            withContext(appDispatchers.io) {
                val key = buildKey(provider, url)
                val value = settingsDao.getLong(key, -1L)
                if (value == -1L) null else value
            }

        override suspend fun saveColor(
            provider: String,
            url: String,
            argb: Long,
        ): Unit =
            withContext(appDispatchers.io) {
                val key = buildKey(provider, url)
                settingsDao.putLong(key, argb)
            }

        override suspend fun getAllColors(): Map<String, Long> =
            withContext(appDispatchers.io) {
                val allSettings = settingsDao.getAllSettingsList()
                allSettings
                    .filter { it.key.startsWith(KEY_PREFIX) }
                    .mapNotNull { entity ->
                        val subKey = entity.key.removePrefix(KEY_PREFIX)
                        val colorLong = entity.settingValue.toLongOrNull()
                        if (colorLong != null) subKey to colorLong else null
                    }.toMap()
            }

        override suspend fun clear(): Unit =
            withContext(appDispatchers.io) {
                val allSettings = settingsDao.getAllSettingsList()
                allSettings.forEach { entity ->
                    if (entity.key.startsWith(KEY_PREFIX)) {
                        settingsDao.remove(entity.key)
                    }
                }
            }
    }
