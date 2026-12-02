package com.pilldev.zenith.data.repository

import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.local.dao.ZenithDownloadDao
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.DownloadStatus
import com.pilldev.zenith.domain.model.TorrentPhase
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.TorrentClient
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject
import okio.FileSystem
import okio.Path
import kotlin.time.Clock

private const val LOG_TAG = "DownloadTorrentEngine"

@AppScope
class DownloadTorrentEngine
    @Inject
    constructor(
        private val dao: ZenithDownloadDao,
        private val appDispatchers: AppDispatchers,
        private val torrentClient: TorrentClient,
    ) {
        suspend fun downloadTorrent(
            mediaId: String,
            episodeNumber: Int,
            torrentUrl: String,
            episodeDir: Path,
            destFile: Path,
            onProgressUpdate: ((progress: Float, speed: Long, eta: Long) -> Unit)? = null,
        ) = withContext(appDispatchers.io) {
            if (!FileSystem.SYSTEM.exists(episodeDir)) {
                FileSystem.SYSTEM.createDirectories(episodeDir)
            }

            val existingDownload = dao.getDownload(mediaId, episodeNumber)
            val existingResumeData = existingDownload?.resumeData

            Logger.withTag(LOG_TAG).i {
                "Starting torrent download: mediaId=$mediaId, ep=$episodeNumber, hasResumeData=${existingResumeData != null}"
            }

            torrentClient.start(torrentUrl, episodeNumber, existingResumeData)

            try {
                var lastDbWriteTime = 0L

                while (currentCoroutineContext().isActive) {
                    val metrics = torrentClient.metrics.value
                    val progress = (metrics.progress / 100f).coerceIn(0f, 1f)
                    val speed = metrics.downloadSpeedBytesPerSec
                    val now = Clock.System.now().toEpochMilliseconds()

                    if (metrics.phase == TorrentPhase.ERROR) {
                        dao.updateDownloadStatus(
                            mediaId = mediaId,
                            episodeNumber = episodeNumber,
                            status = DownloadStatus.FAILED.name,
                            localPath = null,
                            errorMessage = "Torrent download failed",
                        )
                        return@withContext
                    }

                    if (metrics.phase == TorrentPhase.FINISHED || progress >= 1.0f) {
                        val finalFile = torrentClient.getSelectedFilePath() ?: destFile.toString()
                        val resumeData = torrentClient.getResumeData()

                        dao.updateDownloadProgress(
                            mediaId = mediaId,
                            episodeNumber = episodeNumber,
                            status = DownloadStatus.COMPLETED.name,
                            progress = 1.0f,
                            downloadedBytes = 1000L,
                            totalBytes = 1000L,
                            speedBytesPerSecond = 0L,
                            etaSeconds = 0L,
                        )
                        if (resumeData != null) {
                            dao.updateDownloadResumeData(mediaId, episodeNumber, resumeData)
                        }
                        dao.updateDownloadStatus(
                            mediaId = mediaId,
                            episodeNumber = episodeNumber,
                            status = DownloadStatus.COMPLETED.name,
                            localPath = finalFile,
                            errorMessage = null,
                        )
                        Logger.withTag(LOG_TAG).i { "Torrent download finished: $finalFile" }
                        break
                    }

                    if (now - lastDbWriteTime >= 500L) {
                        val resumeData = torrentClient.getResumeData()
                        val eta = if (speed > 0) ((1.0f - progress) * 1000L / speed).toLong() else 0L
                        dao.updateDownloadProgress(
                            mediaId = mediaId,
                            episodeNumber = episodeNumber,
                            status = DownloadStatus.DOWNLOADING.name,
                            progress = progress,
                            downloadedBytes = (progress * 1000L).toLong(),
                            totalBytes = 1000L,
                            speedBytesPerSecond = speed,
                            etaSeconds = eta,
                        )
                        if (resumeData != null) {
                            dao.updateDownloadResumeData(mediaId, episodeNumber, resumeData)
                        }
                        onProgressUpdate?.invoke(progress, speed, eta)
                        lastDbWriteTime = now
                    }

                    delay(250)
                }
            } finally {
                val finalResume = torrentClient.getResumeData()
                if (finalResume != null) {
                    dao.updateDownloadResumeData(mediaId, episodeNumber, finalResume)
                }
            }
        }
    }
