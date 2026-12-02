package com.pilldev.zenith.data.notification

import com.pilldev.zenith.domain.model.AnimeUpdateEvent

public open class DefaultAppNotificationManager : AppNotificationManager {
    override fun showDownloadProgress(
        title: String,
        episode: Int,
        progress: Float,
        speedBytes: Long,
        etaSeconds: Long,
        activeCount: Int,
        posterUrl: String?,
        animeId: Int?,
    ) {}

    override fun showDownloadComplete(
        title: String,
        episode: Int,
        posterUrl: String?,
        animeId: Int?,
    ) {}

    override fun showDownloadError(
        title: String,
        episode: Int,
        error: String,
        posterUrl: String?,
        animeId: Int?,
    ) {}

    override fun dismissDownload() {}

    override fun showNewEpisodeNotification(event: AnimeUpdateEvent.NewEpisode) {}

    override fun showNewSeasonNotification(event: AnimeUpdateEvent.NewSeason) {}

    override fun dismissAnimeUpdates() {}

    override fun showImportProgress(
        current: Int,
        total: Int,
        currentTitle: String,
    ) {}

    override fun showImportSuccess(
        total: Int,
        success: Int,
        unmatched: Int,
        exists: Int,
        error: Int,
    ) {}

    override fun showImportError(message: String) {}

    override fun dismissImport() {}
}
