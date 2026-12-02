package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.repository.NotificationSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeNotificationSettingsRepository : NotificationSettingsRepository {
    public val _notificationsEnabled: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    public val _notifyDownloads: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val notifyDownloads: StateFlow<Boolean> = _notifyDownloads.asStateFlow()

    public val _notifyImports: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val notifyImports: StateFlow<Boolean> = _notifyImports.asStateFlow()

    public val _notifyNewEpisodes: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val notifyNewEpisodes: StateFlow<Boolean> = _notifyNewEpisodes.asStateFlow()

    public val _notifyNewSeasons: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val notifyNewSeasons: StateFlow<Boolean> = _notifyNewSeasons.asStateFlow()

    public val _hapticFeedbackEnabled: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val hapticFeedbackEnabled: StateFlow<Boolean> = _hapticFeedbackEnabled.asStateFlow()

    override fun setNotificationsEnabled(enabled: Boolean) {
        _notificationsEnabled.value = enabled
    }

    override fun setNotifyDownloads(enabled: Boolean) {
        _notifyDownloads.value = enabled
    }

    override fun setNotifyImports(enabled: Boolean) {
        _notifyImports.value = enabled
    }

    override fun setNotifyNewEpisodes(enabled: Boolean) {
        _notifyNewEpisodes.value = enabled
    }

    override fun setNotifyNewSeasons(enabled: Boolean) {
        _notifyNewSeasons.value = enabled
    }

    override fun setHapticFeedbackEnabled(enabled: Boolean) {
        _hapticFeedbackEnabled.value = enabled
    }
}
