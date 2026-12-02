package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.model.StorageAnimeItem
import com.pilldev.zenith.domain.model.StorageStats
import com.pilldev.zenith.domain.repository.StorageManager

public class FakeStorageManager(
    initialStats: StorageStats = StorageStats(
        videoBytes = 1024L * 1024 * 500,
        posterBytes = 1024L * 1024 * 50,
        coilCacheBytes = 1024L * 1024 * 100,
        freeBytes = 1024L * 1024 * 1024 * 10,
        totalBytes = 1024L * 1024 * 1024 * 64,
    ),
    initialAnimeItems: List<StorageAnimeItem> = emptyList(),
) : StorageManager {
    public var stats: StorageStats = initialStats
    public var animeItems: List<StorageAnimeItem> = initialAnimeItems
    public var clearCoilCacheCallCount: Int = 0
    public var clearMetadataCacheCallCount: Int = 0
    public var shouldFail: Boolean = false
    public var errorMessage: String = "Storage error"

    override suspend fun getStorageStats(): StorageStats {
        if (shouldFail) throw RuntimeException(errorMessage)
        return stats
    }

    override suspend fun getDownloadedAnimeItems(): List<StorageAnimeItem> {
        if (shouldFail) throw RuntimeException(errorMessage)
        return animeItems
    }

    override suspend fun clearCoilCache() {
        if (shouldFail) throw RuntimeException(errorMessage)
        clearCoilCacheCallCount++
        stats = stats.copy(coilCacheBytes = 0L)
    }

    override suspend fun clearMetadataCache() {
        if (shouldFail) throw RuntimeException(errorMessage)
        clearMetadataCacheCallCount++
        stats = stats.copy(posterBytes = 0L)
    }
}
