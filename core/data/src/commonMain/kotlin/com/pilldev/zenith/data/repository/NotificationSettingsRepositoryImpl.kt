package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.NotificationSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import me.tatarka.inject.annotations.Inject

@AppScope
public class NotificationSettingsRepositoryImpl
    @Inject
    constructor(
        private val settingsDao: ZenithSettingsDao,
        private val appDispatchers: AppDispatchers,
    ) : NotificationSettingsRepository {
        private val scope = CoroutineScope(SupervisorJob() + appDispatchers.io)

        private val _notificationsEnabled =
            MutableStateFlow(settingsDao.getBoolean(KEY_NOTIFICATIONS_ENABLED, true))
        override val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

        private val _notifyDownloads =
            MutableStateFlow(settingsDao.getBoolean(KEY_NOTIFY_DOWNLOADS, true))
        override val notifyDownloads: StateFlow<Boolean> = _notifyDownloads.asStateFlow()

        private val _notifyImports =
            MutableStateFlow(settingsDao.getBoolean(KEY_NOTIFY_IMPORTS, true))
        override val notifyImports: StateFlow<Boolean> = _notifyImports.asStateFlow()

        private val _notifyNewEpisodes =
            MutableStateFlow(settingsDao.getBoolean(KEY_NOTIFY_NEW_EPISODES, true))
        override val notifyNewEpisodes: StateFlow<Boolean> = _notifyNewEpisodes.asStateFlow()

        private val _notifyNewSeasons =
            MutableStateFlow(settingsDao.getBoolean(KEY_NOTIFY_NEW_SEASONS, true))
        override val notifyNewSeasons: StateFlow<Boolean> = _notifyNewSeasons.asStateFlow()

        private val _hapticFeedbackEnabled =
            MutableStateFlow(settingsDao.getBoolean(KEY_HAPTIC_FEEDBACK_ENABLED, true))
        override val hapticFeedbackEnabled: StateFlow<Boolean> = _hapticFeedbackEnabled.asStateFlow()

        override fun setNotificationsEnabled(enabled: Boolean) {
            _notificationsEnabled.value = enabled
            scope.launch { settingsDao.putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled) }
        }

        override fun setNotifyDownloads(enabled: Boolean) {
            _notifyDownloads.value = enabled
            scope.launch { settingsDao.putBoolean(KEY_NOTIFY_DOWNLOADS, enabled) }
        }

        override fun setNotifyImports(enabled: Boolean) {
            _notifyImports.value = enabled
            scope.launch { settingsDao.putBoolean(KEY_NOTIFY_IMPORTS, enabled) }
        }

        override fun setNotifyNewEpisodes(enabled: Boolean) {
            _notifyNewEpisodes.value = enabled
            scope.launch { settingsDao.putBoolean(KEY_NOTIFY_NEW_EPISODES, enabled) }
        }

        override fun setNotifyNewSeasons(enabled: Boolean) {
            _notifyNewSeasons.value = enabled
            scope.launch { settingsDao.putBoolean(KEY_NOTIFY_NEW_SEASONS, enabled) }
        }

        override fun setHapticFeedbackEnabled(enabled: Boolean) {
            _hapticFeedbackEnabled.value = enabled
            scope.launch { settingsDao.putBoolean(KEY_HAPTIC_FEEDBACK_ENABLED, enabled) }
        }

        public companion object {
            public const val KEY_NOTIFICATIONS_ENABLED: String = "notif_master_enabled"
            public const val KEY_NOTIFY_DOWNLOADS: String = "notif_downloads_enabled"
            public const val KEY_NOTIFY_IMPORTS: String = "notif_imports_enabled"
            public const val KEY_NOTIFY_NEW_EPISODES: String = "notif_new_episodes_enabled"
            public const val KEY_NOTIFY_NEW_SEASONS: String = "notif_new_seasons_enabled"
            public const val KEY_HAPTIC_FEEDBACK_ENABLED: String = "haptic_feedback_enabled"
        }
    }
