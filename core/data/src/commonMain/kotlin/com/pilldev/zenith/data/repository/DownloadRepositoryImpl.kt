package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.data.filesDir
import com.pilldev.zenith.data.local.DownloadEntity
import com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao
import com.pilldev.zenith.data.local.dao.ZenithDownloadDao
import com.pilldev.zenith.data.notification.AppNotificationManager
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.DownloadItem
import com.pilldev.zenith.domain.model.DownloadStatus
import com.pilldev.zenith.domain.model.ResolutionResult
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.DownloadRepository
import com.pilldev.zenith.domain.usecase.player.ResolveEpisodeUrlUseCase
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import me.tatarka.inject.annotations.Inject
import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.time.Clock

/**
 * Implementation of DownloadRepository for caching media content offline.
 */
@AppScope
class DownloadRepositoryImpl
    @Inject
    constructor(
        private val context: PlatformContext,
        private val dao: ZenithDownloadDao,
        private val animeCacheDao: ZenithAnimeCacheDao,
        private val resolveEpisodeUrlUseCase: ResolveEpisodeUrlUseCase,
        private val downloadNotificationManager: AppNotificationManager,
        private val appDispatchers: AppDispatchers,
        private val applicationScope: CoroutineScope,
        private val hlsEngine: DownloadHlsEngine,
        private val httpEngine: DownloadHttpEngine,
        private val torrentEngine: DownloadTorrentEngine,
        private val networkObserverFactory: DownloadNetworkObserverFactory,
    ) : DownloadRepository {
        private val activeJobs = mutableMapOf<String, Job>()
        private val jobMutex = Mutex()
        private val downloadSemaphore = Semaphore(2)
        private var networkObserver: DownloadNetworkObserver? = null

        init {
            resumePendingDownloads()
            networkObserver = networkObserverFactory
                .create(
                    scope = applicationScope,
                    appDispatchers = appDispatchers,
                    onNetworkAvailable = { resumePendingDownloads() },
                ).apply { register() }
        }

        private fun resumePendingDownloads() {
            applicationScope.launch(appDispatchers.io) {
                runCatching {
                    dao
                        .getDownloads()
                        .filter { it.status == DownloadStatus.DOWNLOADING.name || it.status == DownloadStatus.PENDING.name }
                        .forEach { startDownloadJob(MediaId(it.mediaId), it.episodeNumber) }
                }.let { }
            }
        }

        override fun getDownloadsFlow(): Flow<List<DownloadItem>> = dao.getDownloadsFlow().map { list -> list.map { it.toDomain() } }

        override fun getDownloadsForAnimeFlow(mediaId: MediaId): Flow<List<DownloadItem>> = dao.getDownloadsForAnimeFlow(mediaId.value).map { list -> list.map { it.toDomain() } }

        override suspend fun getDownloads(): List<DownloadItem> = dao.getDownloads().map { it.toDomain() }

        override suspend fun getDownloadsForAnime(mediaId: MediaId): List<DownloadItem> = dao.getDownloadsForAnime(mediaId.value).map { it.toDomain() }

        override suspend fun getDownload(
            mediaId: MediaId,
            episodeNumber: Int,
        ): DownloadItem? = dao.getDownload(mediaId.value, episodeNumber)?.toDomain()

        override suspend fun addDownload(
            mediaId: MediaId,
            episodeNumber: Int,
            animeName: String,
            russianName: String?,
            voiceoverName: String,
            sourceType: String,
            videoUrl: String,
        ) {
            val entity =
                DownloadEntity(
                    mediaId = mediaId.value,
                    episodeNumber = episodeNumber,
                    animeName = animeName,
                    russianName = russianName,
                    voiceoverName = voiceoverName,
                    sourceType = sourceType,
                    videoUrl = videoUrl,
                    localPath = null,
                    status = DownloadStatus.PENDING.name,
                    progress = 0f,
                    downloadedBytes = 0,
                    totalBytes = 0,
                    speedBytesPerSecond = 0,
                    etaSeconds = 0,
                    errorMessage = null,
                    timestamp = Clock.System.now().toEpochMilliseconds(),
                    resumeData = null,
                )
            dao.insertDownload(entity)
            startDownloadJob(mediaId, episodeNumber)
        }

        override suspend fun pauseDownload(
            mediaId: MediaId,
            episodeNumber: Int,
        ) {
            val key = "${mediaId.value}-$episodeNumber"
            jobMutex.withLock {
                activeJobs[key]?.cancel()
                activeJobs.remove(key)
            }
            dao.updateDownloadStatus(
                mediaId = mediaId.value,
                episodeNumber = episodeNumber,
                status = DownloadStatus.PENDING.name,
                localPath = null,
                errorMessage = null,
            )
        }

        override suspend fun resumeDownload(
            mediaId: MediaId,
            episodeNumber: Int,
        ) {
            startDownloadJob(mediaId, episodeNumber)
        }

        override suspend fun deleteDownload(
            mediaId: MediaId,
            episodeNumber: Int,
        ) {
            deleteDownloads(mediaId, listOf(episodeNumber))
        }

        override suspend fun deleteDownloads(
            mediaId: MediaId,
            episodeNumbers: List<Int>,
        ) {
            if (episodeNumbers.isEmpty()) return
            jobMutex.withLock {
                for (ep in episodeNumbers) {
                    val key = "${mediaId.value}-$ep"
                    activeJobs[key]?.cancel()
                    activeJobs.remove(key)
                }
            }
            for (ep in episodeNumbers) {
                val item = dao.getDownload(mediaId.value, ep)
                if (item?.localPath != null) {
                    val path = item.localPath.toPath()
                    val parent = path.parent
                    if (parent != null && parent.name.startsWith("ep_")) {
                        FileSystem.SYSTEM.deleteRecursively(parent)
                    } else if (FileSystem.SYSTEM.exists(path)) {
                        FileSystem.SYSTEM.delete(path, mustExist = false)
                    }
                }
            }
            val animeDir = context.filesDir / "downloads/${mediaId.value}"
            if (FileSystem.SYSTEM.exists(animeDir) && FileSystem.SYSTEM.listOrNull(animeDir).isNullOrEmpty()) {
                FileSystem.SYSTEM.deleteRecursively(animeDir)
            }
            dao.deleteDownloads(mediaId.value, episodeNumbers)
        }

        private fun startDownloadJob(
            mediaId: MediaId,
            episodeNumber: Int,
        ) {
            val key = "${mediaId.value}-$episodeNumber"
            applicationScope.launch {
                jobMutex.withLock {
                    if (activeJobs.containsKey(key)) return@launch
                    val job =
                        applicationScope.launch(appDispatchers.io) {
                            runDownload(mediaId, episodeNumber)
                        }
                    activeJobs[key] = job
                }
            }
        }

        private suspend fun runDownload(
            mediaId: MediaId,
            episodeNumber: Int,
        ) {
            val key = "${mediaId.value}-$episodeNumber"
            try {
                downloadSemaphore.withPermit {
                    val item = dao.getDownload(mediaId.value, episodeNumber)
                    if (item == null || item.status == DownloadStatus.COMPLETED.name) return@withPermit

                    val animeTitle = item.russianName ?: item.animeName
                    val posterUrl = animeCacheDao.getPoster(mediaId.value, "Catalog")?.url ?: animeCacheDao.getAllPosters().firstOrNull { it.mediaId == mediaId.value }?.url
                    val intAnimeId = mediaId.value.toIntOrNull() ?: 0

                    dao.updateDownloadStatus(
                        mediaId = mediaId.value,
                        episodeNumber = episodeNumber,
                        status = DownloadStatus.DOWNLOADING.name,
                        localPath = null,
                        errorMessage = null,
                    )

                    val progressCallback: (Float, Long, Long) -> Unit = { progress, speed, eta ->
                        downloadNotificationManager.showDownloadProgress(
                            title = animeTitle,
                            episode = episodeNumber,
                            progress = progress,
                            speedBytes = speed,
                            etaSeconds = eta,
                            activeCount = activeJobs.size.coerceAtLeast(1),
                            posterUrl = posterUrl,
                            animeId = intAnimeId,
                        )
                    }

                    progressCallback(0f, 0L, 0L)

                    runCatching {
                        val cleanVideoUrl = item.videoUrl.substringBefore("?quality=")
                        val isTorrent = item.sourceType.equals("torrent", ignoreCase = true) ||
                            cleanVideoUrl.startsWith("magnet:") ||
                            cleanVideoUrl.contains(".torrent")

                        if (isTorrent) {
                            val sanitizedVoiceover = item.voiceoverName.replace("[^a-zA-Z0-9]".toRegex(), "_")
                            val episodeDir = context.filesDir / "downloads/${mediaId.value}/ep_${episodeNumber}_$sanitizedVoiceover"
                            val destFile = episodeDir / "video.mkv"
                            torrentEngine.downloadTorrent(
                                mediaId = mediaId.value,
                                episodeNumber = episodeNumber,
                                torrentUrl = cleanVideoUrl,
                                episodeDir = episodeDir,
                                destFile = destFile,
                                onProgressUpdate = progressCallback,
                            )
                            val completedItem = dao.getDownload(mediaId.value, episodeNumber)
                            if (completedItem?.status == DownloadStatus.COMPLETED.name) {
                                downloadNotificationManager.showDownloadComplete(
                                    title = animeTitle,
                                    episode = episodeNumber,
                                    posterUrl = posterUrl,
                                    animeId = intAnimeId,
                                )
                            }
                            return@withPermit
                        }

                        val selectedQuality =
                            if (item.videoUrl.contains("?quality=")) {
                                item.videoUrl.substringAfter("?quality=")
                            } else {
                                null
                            }

                        val sourceType = item.sourceType.trim()
                        require(sourceType.isNotEmpty()) { "Cannot resume provider download without a provider ID" }
                        val providerId = ProviderId(sourceType.lowercase())
                        val resolved = resolveEpisodeUrlUseCase(mediaId, cleanVideoUrl, episodeNumber, providerId)

                        if (resolved !is ResolutionResult.Success) {
                            val errorMsg = if (resolved is ResolutionResult.Error) resolved.message else "Failed to resolve stream link"
                            dao.updateDownloadStatus(
                                mediaId = mediaId.value,
                                episodeNumber = episodeNumber,
                                status = DownloadStatus.FAILED.name,
                                localPath = null,
                                errorMessage = errorMsg,
                            )
                            downloadNotificationManager.showDownloadError(
                                title = animeTitle,
                                episode = episodeNumber,
                                error = errorMsg,
                                posterUrl = posterUrl,
                                animeId = intAnimeId,
                            )
                            return@withPermit
                        }

                        val downloadUrl = (selectedQuality?.let { resolved.qualities[it] }) ?: resolved.url
                        val headers = resolved.headers
                        val isHls = downloadUrl.substringBefore("?").contains(".m3u")
                        val sanitizedVoiceover = item.voiceoverName.replace("[^a-zA-Z0-9]".toRegex(), "_")
                        val episodeDir = context.filesDir / "downloads/${mediaId.value}/ep_${episodeNumber}_$sanitizedVoiceover"
                        if (!FileSystem.SYSTEM.exists(episodeDir)) FileSystem.SYSTEM.createDirectories(episodeDir)

                        if (isHls) {
                            val destFile = episodeDir / "playlist.m3u8"
                            val tempFile = episodeDir / "playlist.m3u8.tmp"
                            hlsEngine.downloadHls(downloadUrl, headers, episodeDir, destFile, tempFile, intAnimeId, episodeNumber, progressCallback)
                        } else {
                            val destFile = episodeDir / "video.mp4"
                            val tempFile = episodeDir / "video.mp4.tmp"
                            httpEngine.downloadHttp(downloadUrl, headers, destFile, tempFile, intAnimeId, episodeNumber, progressCallback)
                        }

                        downloadNotificationManager.showDownloadComplete(
                            title = animeTitle,
                            episode = episodeNumber,
                            posterUrl = posterUrl,
                            animeId = intAnimeId,
                        )
                    }.onFailure { e ->
                        val errorMsg = e.message ?: "Unknown error"
                        dao.updateDownloadStatus(
                            mediaId = mediaId.value,
                            episodeNumber = episodeNumber,
                            status = DownloadStatus.FAILED.name,
                            localPath = null,
                            errorMessage = errorMsg,
                        )
                        downloadNotificationManager.showDownloadError(
                            title = animeTitle,
                            episode = episodeNumber,
                            error = errorMsg,
                            posterUrl = posterUrl,
                            animeId = intAnimeId,
                        )
                    }
                }
            } finally {
                jobMutex.withLock {
                    activeJobs.remove(key)
                    if (activeJobs.isEmpty()) {
                        downloadNotificationManager.dismissDownload()
                    }
                }
            }
        }
    }
