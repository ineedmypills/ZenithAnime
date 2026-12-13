package com.pilldev.zenith.ui.permission

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.pilldev.zenith.di.AppScope
import me.tatarka.inject.annotations.Inject

@AppScope
public class AndroidNotificationPermissionManager
    @Inject
    constructor(
        private val context: Context,
    ) : NotificationPermissionManager {
        private val notificationManager: NotificationManager? by lazy {
            context.getSystemService(NotificationManager::class.java)
        }

        override fun isPermissionGranted(): Boolean {
            val areNotificationsEnabled = notificationManager?.areNotificationsEnabled() ?: false
            if (!areNotificationsEnabled) return false

            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        override fun isChannelBlocked(channelId: String): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = notificationManager?.getNotificationChannel(channelId) ?: return false
                return channel.importance == NotificationManager.IMPORTANCE_NONE
            }
            return false
        }

        override fun openSystemNotificationSettings() {
            try {
                val intent =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    } else {
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    }
                context.startActivity(intent)
            } catch (_: Throwable) {
                runCatching {
                    val fallback =
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    context.startActivity(fallback)
                }.let { }
            }
        }

        override fun openChannelNotificationSettings(channelId: String) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    val intent =
                        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    context.startActivity(intent)
                    return
                } catch (_: Throwable) {
                    // Fallback to app notification settings
                }
            }
            openSystemNotificationSettings()
        }
    }
