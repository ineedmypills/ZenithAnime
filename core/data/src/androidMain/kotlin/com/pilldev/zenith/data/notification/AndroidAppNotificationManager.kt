package com.pilldev.zenith.data.notification

import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import androidx.core.app.NotificationCompat
import coil3.BitmapImage
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.data.service.BookmarkImportForegroundService
import com.pilldev.zenith.data.service.DownloadForegroundService
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.AnimeUpdateEvent
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.NotificationSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject

@AppScope
public class AndroidAppNotificationManager
    @Inject
    constructor(
        private val context: PlatformContext,
        private val notificationSettingsRepository: NotificationSettingsRepository,
        private val appDispatchers: AppDispatchers,
    ) : AppNotificationManager {
        private val scope = CoroutineScope(SupervisorJob() + appDispatchers.io)

        private val notificationManager: NotificationManager by lazy {
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        }

        private val appIconRes: Int by lazy {
            context.applicationInfo.icon.takeIf { it != 0 } ?: android.R.drawable.stat_sys_download
        }

        init {
            NotificationChannels.createNotificationChannels(context)
        }

        override fun showDownloadProgress(
            title: String,
            episode: Int,
            progress: Float,
            speedBytes: Long,
            etaSeconds: Long,
            activeCount: Int,
            posterUrl: String?,
            animeId: Int?,
        ) {
            DownloadForegroundService.start(context)

            if (!notificationSettingsRepository.notificationsEnabled.value ||
                !notificationSettingsRepository.notifyDownloads.value
            ) {
                return
            }

            val progressPercent = (progress * 100).toInt().coerceIn(0, 100)
            val speedText = NotificationFormat.formatSpeed(speedBytes)
            val etaText = NotificationFormat.formatEta(etaSeconds)

            val contentTitle = if (activeCount > 1) "Загрузка ($activeCount): $title" else "Загрузка: $title"
            val contentText = "Серия $episode • $progressPercent% • $speedText • $etaText"

            val builder =
                NotificationCompat
                    .Builder(context, DOWNLOAD_CHANNEL_ID)
                    .setSmallIcon(appIconRes)
                    .setContentTitle(contentTitle)
                    .setContentText(contentText)
                    .setProgress(100, progressPercent, false)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setPriority(NotificationCompat.PRIORITY_LOW)

            if (animeId != null) {
                NotificationIntentFactory.createDetailsIntent(context, animeId, title)?.let { builder.setContentIntent(it) }
            }

            notificationManager.notify(DOWNLOAD_NOTIFICATION_ID, builder.build())
        }

        override fun showDownloadComplete(
            title: String,
            episode: Int,
            posterUrl: String?,
            animeId: Int?,
        ) {
            DownloadForegroundService.stop(context)
            notificationManager.cancel(DOWNLOAD_NOTIFICATION_ID)

            if (!notificationSettingsRepository.notificationsEnabled.value ||
                !notificationSettingsRepository.notifyDownloads.value
            ) {
                return
            }

            val notifId = (title.hashCode() xor episode).and(0x7FFFFFFF)
            val builder =
                NotificationCompat
                    .Builder(context, DOWNLOAD_CHANNEL_ID_COMPLETED)
                    .setSmallIcon(appIconRes)
                    .setContentTitle("Загрузка завершена")
                    .setContentText("$title: $episode серия")
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)

            if (animeId != null) {
                NotificationIntentFactory.createPlayIntent(context, animeId, episode, title)?.let { playIntent ->
                    builder.setContentIntent(playIntent)
                    builder.addAction(android.R.drawable.ic_media_play, "Смотреть", playIntent)
                }
            }

            notificationManager.notify(notifId, builder.build())
        }

        override fun showDownloadError(
            title: String,
            episode: Int,
            error: String,
            posterUrl: String?,
            animeId: Int?,
        ) {
            DownloadForegroundService.stop(context)
            notificationManager.cancel(DOWNLOAD_NOTIFICATION_ID)

            if (!notificationSettingsRepository.notificationsEnabled.value ||
                !notificationSettingsRepository.notifyDownloads.value
            ) {
                return
            }

            val notifId = (title.hashCode() xor episode).and(0x7FFFFFFF)
            val builder =
                NotificationCompat
                    .Builder(context, DOWNLOAD_CHANNEL_ID)
                    .setSmallIcon(appIconRes)
                    .setContentTitle("Ошибка загрузки: $title")
                    .setContentText("Серия $episode: $error")
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)

            notificationManager.notify(notifId, builder.build())
        }

        override fun dismissDownload() {
            DownloadForegroundService.stop(context)
            notificationManager.cancel(DOWNLOAD_NOTIFICATION_ID)
        }

        override fun showNewEpisodeNotification(event: AnimeUpdateEvent.NewEpisode) {
            if (!notificationSettingsRepository.notificationsEnabled.value ||
                !notificationSettingsRepository.notifyNewEpisodes.value
            ) {
                return
            }

            scope.launch {
                val title = event.anime.russianTitle ?: event.anime.name
                val notifTitle = "Новая серия: $title"
                val notifText = "Вышла ${event.episodeNumber} серия в озвучке ${event.voiceover}"
                val posterBitmap = loadPosterBitmap(event.anime.displayPoster)

                val builder =
                    NotificationCompat
                        .Builder(context, NotificationChannels.CHANNEL_NEW_EPISODES)
                        .setSmallIcon(appIconRes)
                        .setContentTitle(notifTitle)
                        .setContentText(notifText)
                        .setAutoCancel(true)
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)

                if (posterBitmap != null) {
                    builder.setLargeIcon(posterBitmap)
                    builder.setStyle(
                        NotificationCompat
                            .BigPictureStyle()
                            .bigPicture(posterBitmap)
                            .bigLargeIcon(null as Bitmap?)
                            .setSummaryText(notifText),
                    )
                }

                NotificationIntentFactory.createPlayIntent(context, event.anime.id, event.resumeEpisode, title)?.let { playIntent ->
                    builder.setContentIntent(playIntent)
                    builder.addAction(android.R.drawable.ic_media_play, "Смотреть", playIntent)
                }

                NotificationIntentFactory.createDetailsIntent(context, event.anime.id, title)?.let { detailsIntent ->
                    builder.addAction(android.R.drawable.ic_menu_info_details, "О тайтле", detailsIntent)
                }

                val notifId = (event.anime.id * 100 + event.episodeNumber).and(0x7FFFFFFF)
                notificationManager.notify(notifId, builder.build())
            }
        }

        override fun showNewSeasonNotification(event: AnimeUpdateEvent.NewSeason) {
            if (!notificationSettingsRepository.notificationsEnabled.value ||
                !notificationSettingsRepository.notifyNewEpisodes.value
            ) {
                return
            }

            scope.launch {
                val title = event.anime.russianTitle ?: event.anime.name
                val notifTitle = "Новый сезон: $title"
                val sequelTitle = event.sequelAnime.russianTitle ?: event.sequelAnime.name
                val notifText = "Анонсирован или начался новый сезон: $sequelTitle"
                val posterBitmap = loadPosterBitmap(event.anime.displayPoster)

                val builder =
                    NotificationCompat
                        .Builder(context, NotificationChannels.CHANNEL_NEW_EPISODES)
                        .setSmallIcon(appIconRes)
                        .setContentTitle(notifTitle)
                        .setContentText(notifText)
                        .setAutoCancel(true)
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)

                if (posterBitmap != null) {
                    builder.setLargeIcon(posterBitmap)
                    builder.setStyle(
                        NotificationCompat
                            .BigPictureStyle()
                            .bigPicture(posterBitmap)
                            .bigLargeIcon(null as Bitmap?)
                            .setSummaryText(notifText),
                    )
                }

                NotificationIntentFactory.createDetailsIntent(context, event.anime.id, title)?.let { detailsIntent ->
                    builder.setContentIntent(detailsIntent)
                    builder.addAction(android.R.drawable.ic_menu_info_details, "Перейти", detailsIntent)
                }

                val notifId = (event.anime.id * 1000 + 777).and(0x7FFFFFFF)
                notificationManager.notify(notifId, builder.build())
            }
        }

        override fun dismissAnimeUpdates() {
            // No-op or cancel active update alerts
        }

        override fun showImportProgress(
            current: Int,
            total: Int,
            currentTitle: String,
        ) {
            if (current == 0) {
                BookmarkImportForegroundService.start(context)
            }

            if (!notificationSettingsRepository.notificationsEnabled.value ||
                !notificationSettingsRepository.notifyImports.value
            ) {
                return
            }

            val title = "Импорт закладок ($current/$total)"
            val subText = currentTitle.ifEmpty { "Обработка тайтлов…" }

            val builder =
                NotificationCompat
                    .Builder(context, IMPORT_CHANNEL_ID)
                    .setSmallIcon(appIconRes)
                    .setContentTitle(title)
                    .setContentText(subText)
                    .setProgress(total, current, false)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setPriority(NotificationCompat.PRIORITY_LOW)

            NotificationIntentFactory.createBookmarksIntent(context, IMPORT_NOTIFICATION_ID)?.let { builder.setContentIntent(it) }
            notificationManager.notify(IMPORT_NOTIFICATION_ID, builder.build())
        }

        override fun showImportSuccess(
            total: Int,
            success: Int,
            unmatched: Int,
            exists: Int,
            error: Int,
        ) {
            BookmarkImportForegroundService.stop(context)
            notificationManager.cancel(IMPORT_NOTIFICATION_ID)

            if (!notificationSettingsRepository.notificationsEnabled.value ||
                !notificationSettingsRepository.notifyImports.value
            ) {
                return
            }

            val text = "Добавлено: $success • Уже в списке: $exists • Не найдено: $unmatched"
            val builder =
                NotificationCompat
                    .Builder(context, IMPORT_CHANNEL_ID)
                    .setSmallIcon(appIconRes)
                    .setContentTitle("Импорт завершён ($total)")
                    .setContentText(text)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)

            NotificationIntentFactory.createBookmarksIntent(context, IMPORT_NOTIFICATION_ID)?.let { builder.setContentIntent(it) }
            notificationManager.notify(IMPORT_NOTIFICATION_ID, builder.build())
        }

        override fun showImportError(message: String) {
            BookmarkImportForegroundService.stop(context)
            notificationManager.cancel(IMPORT_NOTIFICATION_ID)

            if (!notificationSettingsRepository.notificationsEnabled.value ||
                !notificationSettingsRepository.notifyImports.value
            ) {
                return
            }

            val builder =
                NotificationCompat
                    .Builder(context, IMPORT_CHANNEL_ID)
                    .setSmallIcon(appIconRes)
                    .setContentTitle("Ошибка импорта")
                    .setContentText(message)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)

            notificationManager.notify(IMPORT_NOTIFICATION_ID, builder.build())
        }

        override fun dismissImport() {
            BookmarkImportForegroundService.stop(context)
            notificationManager.cancel(IMPORT_NOTIFICATION_ID)
        }

        private suspend fun loadPosterBitmap(url: String?): Bitmap? {
            if (url.isNullOrBlank()) return null
            return withContext(appDispatchers.io) {
                runCatching {
                    val loader = SingletonImageLoader.get(context)
                    val req =
                        ImageRequest
                            .Builder(context)
                            .data(url)
                            .allowHardware(false)
                            .build()
                    val result = loader.execute(req)
                    if (result is SuccessResult) {
                        (result.image as? BitmapImage)?.bitmap
                    } else {
                        null
                    }
                }.getOrNull()
            }
        }

        public companion object {
            public const val DOWNLOAD_CHANNEL_ID: String = NotificationChannels.CHANNEL_DOWNLOADS_ACTIVE
            public const val DOWNLOAD_CHANNEL_ID_COMPLETED: String = NotificationChannels.CHANNEL_DOWNLOADS_COMPLETED
            public const val DOWNLOAD_NOTIFICATION_ID: Int = 2001

            public const val IMPORT_CHANNEL_ID: String = NotificationChannels.CHANNEL_IMPORT
            public const val IMPORT_NOTIFICATION_ID: Int = 1001
        }
    }
