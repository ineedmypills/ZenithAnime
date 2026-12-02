package com.pilldev.zenith.data.testing

import com.pilldev.zenith.data.notification.AppNotificationManager
import com.pilldev.zenith.domain.model.AnimeUpdateEvent

public class FakeAppNotificationManager : AppNotificationManager {
    public var lastProgressTitle: String? = null
    public var lastProgressEpisode: Int = 0
    public var lastProgressPercent: Float = 0f
    public var completeCount: Int = 0
    public var errorCount: Int = 0
    public var dismissedCount: Int = 0

    public var lastImportCurrent: Int = 0
    public var lastImportTotal: Int = 0
    public var lastImportSuccessTotal: Int = 0
    public var lastImportSuccessArgs: List<Int>? = null
    public var lastImportError: String? = null
    public var importDismissed: Boolean = false

    public val newEpisodeEvents: MutableList<AnimeUpdateEvent.NewEpisode> = mutableListOf()
    public val newSeasonEvents: MutableList<AnimeUpdateEvent.NewSeason> = mutableListOf()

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
        lastProgressTitle = title
        lastProgressEpisode = episode
        lastProgressPercent = progress
    }

    override fun showDownloadComplete(
        title: String,
        episode: Int,
        posterUrl: String?,
        animeId: Int?,
    ) {
        completeCount++
    }

    override fun showDownloadError(
        title: String,
        episode: Int,
        error: String,
        posterUrl: String?,
        animeId: Int?,
    ) {
        errorCount++
    }

    override fun dismissDownload() {
        dismissedCount++
    }

    override fun showNewEpisodeNotification(event: AnimeUpdateEvent.NewEpisode) {
        newEpisodeEvents.add(event)
    }

    override fun showNewSeasonNotification(event: AnimeUpdateEvent.NewSeason) {
        newSeasonEvents.add(event)
    }

    override fun dismissAnimeUpdates() {}

    override fun showImportProgress(
        current: Int,
        total: Int,
        currentTitle: String,
    ) {
        lastImportCurrent = current
        lastImportTotal = total
    }

    override fun showImportSuccess(
        total: Int,
        success: Int,
        unmatched: Int,
        exists: Int,
        error: Int,
    ) {
        lastImportSuccessTotal = total
        lastImportSuccessArgs = listOf(total, success, unmatched, exists, error)
    }

    override fun showImportError(message: String) {
        lastImportError = message
    }

    override fun dismissImport() {
        importDismissed = true
    }
}
