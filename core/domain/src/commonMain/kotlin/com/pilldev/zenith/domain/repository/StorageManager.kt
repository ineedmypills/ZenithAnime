package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.StorageAnimeItem
import com.pilldev.zenith.domain.model.StorageStats

public interface StorageManager {
    public suspend fun getStorageStats(): StorageStats

    public suspend fun getDownloadedAnimeItems(): List<StorageAnimeItem>

    public suspend fun clearCoilCache()

    public suspend fun clearMetadataCache()
}
