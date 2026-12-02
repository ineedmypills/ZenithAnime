package com.pilldev.zenith.data.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.pilldev.zenith.data.notification.AndroidAppNotificationManager

public class DownloadForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val action = intent?.action
        if (action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val initialNotification =
            NotificationCompat
                .Builder(this, AndroidAppNotificationManager.DOWNLOAD_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle("Загрузка аниме")
                .setContentText("Подготовка к загрузке…")
                .setProgress(100, 0, true)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                AndroidAppNotificationManager.DOWNLOAD_NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(AndroidAppNotificationManager.DOWNLOAD_NOTIFICATION_ID, initialNotification)
        }

        return START_NOT_STICKY
    }

    public companion object {
        public const val ACTION_START: String = "com.pilldev.zenith.action.START_DOWNLOAD_SERVICE"
        public const val ACTION_STOP: String = "com.pilldev.zenith.action.STOP_DOWNLOAD_SERVICE"

        public fun start(context: Context) {
            try {
                val intent =
                    Intent(context, DownloadForegroundService::class.java).apply {
                        action = ACTION_START
                    }
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Throwable) {
                // Background start restriction fallback
            }
        }

        public fun stop(context: Context) {
            try {
                val intent =
                    Intent(context, DownloadForegroundService::class.java).apply {
                        action = ACTION_STOP
                    }
                context.startService(intent)
            } catch (_: Throwable) {
                // Ignored
            }
        }
    }
}
