package com.pilldev.zenith.ui.permission

import com.pilldev.zenith.di.AppScope
import me.tatarka.inject.annotations.Inject

@AppScope
public open class DefaultNotificationPermissionManager
    @Inject
    constructor() : NotificationPermissionManager {
        override fun isPermissionGranted(): Boolean = true

        override fun isChannelBlocked(channelId: String): Boolean = false

        override fun openSystemNotificationSettings() {
            // No system notification settings required
        }

        override fun openChannelNotificationSettings(channelId: String) {
            // No channel settings required
        }
    }
