package com.pilldev.zenith.data.torrent

import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.data.cacheDir
import com.pilldev.zenith.data.externalCacheDir
import com.pilldev.zenith.di.AppScope
import me.tatarka.inject.annotations.Inject
import okio.FileSystem
import okio.Path

@AppScope
class TorrentCacheManager
    @Inject
    constructor(
        private val context: PlatformContext,
    ) {
        private val CACHE_SUBDIR = "torrent_data"
        private val MAX_CACHE_SIZE = 3L * 1024 * 1024 * 1024 // 3 GB

        fun getTorrentCacheDir(): Path {
            val baseDir = context.externalCacheDir ?: context.cacheDir
            return baseDir / CACHE_SUBDIR
        }

        private fun calculateDirectorySize(dir: Path): Long {
            val meta = FileSystem.SYSTEM.metadataOrNull(dir) ?: return 0L
            if (!meta.isDirectory) return meta.size ?: 0L
            val files = FileSystem.SYSTEM.listOrNull(dir) ?: return 0L
            return files.sumOf { calculateDirectorySize(it) }
        }

        /**
         * Clean up cache based on LRU policy.
         * Deletes oldest files if total size exceeds MAX_CACHE_SIZE.
         */
        fun performCleanup() {
            val cacheDir = getTorrentCacheDir()
            val meta = FileSystem.SYSTEM.metadataOrNull(cacheDir)
            if (meta == null || !meta.isDirectory) return

            val files = FileSystem.SYSTEM.listOrNull(cacheDir) ?: return
            var totalSize = files.sumOf { calculateDirectorySize(it) }

            if (totalSize > MAX_CACHE_SIZE) {
                co.touchlab.kermit.Logger
                    .withTag("TorrentCache")
                    .i { "Cache size exceeded ($totalSize bytes), cleaning up..." }

                val sortedFiles = files.sortedBy { FileSystem.SYSTEM.metadataOrNull(it)?.lastModifiedAtMillis ?: 0L }

                for (file in sortedFiles) {
                    val size = calculateDirectorySize(file)
                    runCatching {
                        FileSystem.SYSTEM.deleteRecursively(file)
                        totalSize -= size
                        co.touchlab.kermit.Logger
                            .withTag("TorrentCache")
                            .d { "Deleted old cache file: ${file.name}" }
                    }.let { }
                    if (totalSize <= MAX_CACHE_SIZE * 0.7) break
                }
            }
        }

        fun clearAll() {
            val cacheDir = getTorrentCacheDir()
            if (FileSystem.SYSTEM.exists(cacheDir)) {
                FileSystem.SYSTEM.deleteRecursively(cacheDir)
            }
        }
    }
