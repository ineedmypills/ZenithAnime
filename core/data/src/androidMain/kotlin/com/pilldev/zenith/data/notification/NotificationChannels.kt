package com.pilldev.zenith.data.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.pilldev.zenith.domain.model.NotificationChannels as DomainChannels

public object NotificationChannels {
    public const val CHANNEL_DOWNLOADS_ACTIVE: String = DomainChannels.CHANNEL_DOWNLOADS_ACTIVE
    public const val CHANNEL_DOWNLOADS_COMPLETED: String = DomainChannels.CHANNEL_DOWNLOADS_COMPLETED
    public const val CHANNEL_IMPORT: String = DomainChannels.CHANNEL_IMPORT
    public const val CHANNEL_NEW_EPISODES: String = DomainChannels.CHANNEL_NEW_EPISODES
    public const val CHANNEL_NEW_SEASONS: String = DomainChannels.CHANNEL_NEW_SEASONS

    public fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val channels =
            listOf(
                NotificationChannel(
                    CHANNEL_DOWNLOADS_ACTIVE,
                    "Активные загрузки",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Прогресс скачивания серий в фоне"
                    setShowBadge(false)
                },
                NotificationChannel(
                    CHANNEL_DOWNLOADS_COMPLETED,
                    "Завершённые загрузки",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Оповещение о готовности серии к просмотру"
                    setShowBadge(true)
                    enableVibration(true)
                },
                NotificationChannel(
                    CHANNEL_IMPORT,
                    "Импорт закладок",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Прогресс и итоги импорта из сторонних сервисов"
                    setShowBadge(true)
                    enableVibration(true)
                },
                NotificationChannel(
                    CHANNEL_NEW_EPISODES,
                    "Новые серии",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Выход новых эпизодов в избранной озвучке"
                    setShowBadge(true)
                    enableVibration(true)
                },
                NotificationChannel(
                    CHANNEL_NEW_SEASONS,
                    "Новые сезоны",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Анонсы и премьеры продолжений отслеживаемых аниме"
                    setShowBadge(true)
                    enableVibration(true)
                },
            )

        notificationManager.createNotificationChannels(channels)
    }
}
