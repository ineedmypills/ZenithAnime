package com.pilldev.zenith.data

import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao
import com.pilldev.zenith.data.local.dao.ZenithDownloadDao
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.StorageAnimeItem
import com.pilldev.zenith.domain.model.StorageStats
import com.pilldev.zenith.domain.model.StorageVoiceoverItem
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.CoverColorRepository
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject
import okio.FileSystem
import okio.Path
import com.pilldev.zenith.domain.repository.StorageManager as DomainStorageManager

@AppScope
class StorageManager
    @Inject
    constructor(
        private val context: PlatformContext,
        private val downloadDao: ZenithDownloadDao,
        private val animeCacheDao: ZenithAnimeCacheDao,
        private val appDispatchers: AppDispatchers,
        private val coverColorRepository: CoverColorRepository? = null,
    ) : DomainStorageManager {
        override suspend fun getStorageStats(): StorageStats =
            withContext(appDispatchers.io) {
                val downloadsDir = context.filesDir / "downloads"
                val (videoBytes, posterBytes) = calculateDownloadsSizes(downloadsDir)

                val coilCacheDir = context.cacheDir / "image_cache"
                val coilCacheBytes = getFolderSize(coilCacheDir)

                val freeBytes = context.freeDiskSpaceBytes
                val totalBytes = context.totalDiskSpaceBytes

                StorageStats(
                    videoBytes = videoBytes,
                    posterBytes = posterBytes,
                    coilCacheBytes = coilCacheBytes,
                    freeBytes = freeBytes,
                    totalBytes = totalBytes,
                )
            }

        private fun calculateDownloadsSizes(downloadsDir: Path): Pair<Long, Long> {
            if (!FileSystem.SYSTEM.exists(downloadsDir)) return Pair(0L, 0L)
            var videoBytes = 0L
            var posterBytes = 0L
            val animeDirs = FileSystem.SYSTEM.listOrNull(downloadsDir) ?: return Pair(0L, 0L)
            for (animeDir in animeDirs) {
                val dirMeta = FileSystem.SYSTEM.metadataOrNull(animeDir) ?: continue
                if (!dirMeta.isDirectory) continue
                val files = FileSystem.SYSTEM.listOrNull(animeDir) ?: continue
                for (file in files) {
                    val fileMeta = FileSystem.SYSTEM.metadataOrNull(file) ?: continue
                    if (file.name == "poster.jpg") {
                        posterBytes += fileMeta.size ?: 0L
                    } else if (fileMeta.isDirectory) {
                        videoBytes += getFolderSize(file)
                    } else {
                        videoBytes += fileMeta.size ?: 0L
                    }
                }
            }
            return Pair(videoBytes, posterBytes)
        }

        override suspend fun getDownloadedAnimeItems(): List<StorageAnimeItem> =
            withContext(appDispatchers.io) {
                val downloads = downloadDao.getDownloads()
                val grouped = downloads.groupBy { it.mediaId }

                grouped
                    .map { (mediaIdStr, list) ->
                        val first = list.first()
                        val animeDir = context.filesDir / "downloads/$mediaIdStr"
                        var sizeBytes = 0L
                        if (FileSystem.SYSTEM.exists(animeDir)) {
                            sizeBytes = getFolderSize(animeDir)
                        }

                        val localPosterFile = animeDir / "poster.jpg"
                        val posterUrl = if (FileSystem.SYSTEM.exists(localPosterFile)) "file://$localPosterFile" else null

                        val voiceovers =
                            list
                                .groupBy { item ->
                                    val quality =
                                        if (item.videoUrl.contains("?quality=")) {
                                            item.videoUrl.substringAfter("?quality=")
                                        } else {
                                            "default"
                                        }
                                    item.voiceoverName to quality
                                }.map { (pair, voList) ->
                                    val (voName, quality) = pair
                                    val sanitizedVoiceover = voName.replace("[^a-zA-Z0-9]".toRegex(), "_")

                                    val groupSizeBytes =
                                        if (FileSystem.SYSTEM.exists(animeDir)) {
                                            FileSystem.SYSTEM
                                                .listOrNull(animeDir)
                                                ?.filter { file ->
                                                    val meta = FileSystem.SYSTEM.metadataOrNull(file)
                                                    if (meta?.isDirectory == true) {
                                                        file.name.startsWith("ep_") && file.name.endsWith("_$sanitizedVoiceover")
                                                    } else {
                                                        file.name.contains("_$sanitizedVoiceover")
                                                    }
                                                }?.sumOf {
                                                    val meta = FileSystem.SYSTEM.metadataOrNull(it)
                                                    if (meta?.isDirectory == true) getFolderSize(it) else meta?.size ?: 0L
                                                } ?: 0L
                                        } else {
                                            0L
                                        }

                                    StorageVoiceoverItem(
                                        voiceoverName = voName,
                                        quality = quality,
                                        episodesCount = voList.count { it.status == "COMPLETED" || it.localPath != null },
                                        sizeBytes = groupSizeBytes,
                                    )
                                }.filter { it.episodesCount > 0 }

                        StorageAnimeItem(
                            id = mediaIdStr.toIntOrNull() ?: 0,
                            name = first.animeName,
                            russian = first.russianName,
                            episodesCount = list.count { it.status == "COMPLETED" || it.localPath != null },
                            sizeBytes = sizeBytes,
                            posterUrl = posterUrl,
                            voiceovers = voiceovers,
                        )
                    }.filter { it.episodesCount > 0 }
            }

        override suspend fun clearCoilCache() {
            withContext(appDispatchers.io) {
                runCatching {
                    val coilCacheDir = context.cacheDir / "image_cache"
                    if (FileSystem.SYSTEM.exists(coilCacheDir)) {
                        FileSystem.SYSTEM.listOrNull(coilCacheDir)?.forEach { file ->
                            FileSystem.SYSTEM.deleteRecursively(file)
                        }
                    }
                    coverColorRepository?.clear()
                }.onFailure { e ->
                    co.touchlab.kermit.Logger
                        .e(e) { "Failed to clear Coil cache directory" }
                }
            }
        }

        override suspend fun clearMetadataCache() {
            withContext(appDispatchers.io) {
                runCatching {
                    animeCacheDao.clearAnimeCacheByType("details")
                    animeCacheDao.clearAnimeCacheByType("search")
                    animeCacheDao.clearAnimeCacheByType("trending")
                    animeCacheDao.clearAnimeCacheByType("seasonal")
                    animeCacheDao.clearAnimeCacheByType("popular")
                    animeCacheDao.deleteExpiredPosters(Long.MAX_VALUE)
                }.onFailure { e ->
                    co.touchlab.kermit.Logger
                        .e(e) { "Failed to clear metadata cache" }
                }
            }
        }

        private fun getFolderSize(dir: Path): Long {
            if (!FileSystem.SYSTEM.exists(dir)) return 0L
            var size = 0L
            val queue = ArrayDeque<Path>()
            queue.add(dir)
            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                val children = FileSystem.SYSTEM.listOrNull(current) ?: continue
                for (child in children) {
                    val meta = FileSystem.SYSTEM.metadataOrNull(child) ?: continue
                    if (meta.isDirectory) {
                        queue.add(child)
                    } else {
                        size += meta.size ?: 0L
                    }
                }
            }
            return size
        }
    }
