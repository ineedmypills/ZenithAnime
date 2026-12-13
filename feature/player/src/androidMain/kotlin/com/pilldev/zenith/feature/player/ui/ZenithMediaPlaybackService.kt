package com.pilldev.zenith.feature.player.ui

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import co.touchlab.kermit.Logger

/**
 * Foreground service hosting the active playback notification for [AndroidPlatformMediaSession].
 * Enters foreground when playing and detaches (keeping the resumable notification) when paused.
 */
public class ZenithMediaPlaybackService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            ACTION_DETACH -> {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
                activeNotification?.let { notification ->
                    runCatching {
                        NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
                    }.let { }
                }
            }
            else -> {
                val notification = activeNotification
                if (notification != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ServiceCompat.startForeground(
                            this,
                            NOTIFICATION_ID,
                            notification,
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                        )
                    } else {
                        startForeground(NOTIFICATION_ID, notification)
                    }
                } else {
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    public companion object {
        public const val CHANNEL_ID: String = "zenith_media_playback_channel"
        public const val NOTIFICATION_ID: Int = 4102
        private const val ACTION_START: String = "com.pilldev.zenith.action.MEDIA_START"
        private const val ACTION_DETACH: String = "com.pilldev.zenith.action.MEDIA_DETACH"
        private const val ACTION_STOP: String = "com.pilldev.zenith.action.MEDIA_STOP"

        private val logger = Logger.withTag("ZenithMediaService")

        @Volatile
        internal var activeNotification: Notification? = null

        internal fun ensureChannel(
            context: Context,
            name: String,
            description: String,
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel =
                NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_LOW).apply {
                    this.description = description
                    setShowBadge(false)
                }
            manager.createNotificationChannel(channel)
        }

        internal fun updateForeground(
            context: Context,
            notification: Notification,
            isPlaying: Boolean,
        ) {
            activeNotification = notification
            val action = if (isPlaying) ACTION_START else ACTION_DETACH
            val intent = Intent(context, ZenithMediaPlaybackService::class.java).setAction(action)
            runCatching {
                if (isPlaying) {
                    ContextCompat.startForegroundService(context, intent)
                } else {
                    NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
                    context.startService(intent)
                }
            }.onFailure { error ->
                logger.w(error) { "Unable to update media playback service ($action)" }
            }
        }

        internal fun stop(context: Context) {
            activeNotification = null
            runCatching {
                NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
                val intent = Intent(context, ZenithMediaPlaybackService::class.java).setAction(ACTION_STOP)
                context.stopService(intent)
            }.let { }
        }
    }
}
