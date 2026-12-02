package com.pilldev.zenith.domain.repository

import kotlinx.coroutines.flow.StateFlow

public interface NotificationSettingsRepository {
    public val notificationsEnabled: StateFlow<Boolean>
    public val notifyDownloads: StateFlow<Boolean>
    public val notifyImports: StateFlow<Boolean>
    public val notifyNewEpisodes: StateFlow<Boolean>
    public val notifyNewSeasons: StateFlow<Boolean>
    public val hapticFeedbackEnabled: StateFlow<Boolean>

    public fun setNotificationsEnabled(enabled: Boolean)

    public fun setNotifyDownloads(enabled: Boolean)

    public fun setNotifyImports(enabled: Boolean)

    public fun setNotifyNewEpisodes(enabled: Boolean)

    public fun setNotifyNewSeasons(enabled: Boolean)

    public fun setHapticFeedbackEnabled(enabled: Boolean)
}
