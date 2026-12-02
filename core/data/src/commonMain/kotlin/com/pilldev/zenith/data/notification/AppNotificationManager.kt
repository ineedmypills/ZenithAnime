package com.pilldev.zenith.data.notification

import com.pilldev.zenith.domain.model.AnimeUpdateEvent

public interface AppNotificationManager {
    public fun showDownloadProgress(
        title: String,
        episode: Int,
        progress: Float,
        speedBytes: Long,
        etaSeconds: Long,
        activeCount: Int = 1,
        posterUrl: String? = null,
        animeId: Int? = null,
    )

    public fun showDownloadComplete(
        title: String,
        episode: Int,
        posterUrl: String? = null,
        animeId: Int? = null,
    )

    public fun showDownloadError(
        title: String,
        episode: Int,
        error: String,
        posterUrl: String? = null,
        animeId: Int? = null,
    )

    public fun dismissDownload()

    public fun showNewEpisodeNotification(event: AnimeUpdateEvent.NewEpisode)

    public fun showNewSeasonNotification(event: AnimeUpdateEvent.NewSeason)

    public fun dismissAnimeUpdates()

    public fun showImportProgress(
        current: Int,
        total: Int,
        currentTitle: String,
    )

    public fun showImportSuccess(
        total: Int,
        success: Int,
        unmatched: Int,
        exists: Int,
        error: Int,
    )

    public fun showImportError(message: String)

    public fun dismissImport()
}
