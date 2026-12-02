package com.pilldev.zenith.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao
import com.pilldev.zenith.data.local.dao.ZenithAnimeFtsDao
import com.pilldev.zenith.data.local.dao.ZenithBookmarkDao
import com.pilldev.zenith.data.local.dao.ZenithDownloadDao
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.data.local.dao.ZenithWatchHistoryDao

@Database(
    entities = [
        BookmarkEntity::class,
        WatchHistoryEntity::class,
        DownloadEntity::class,
        TorrentResumeEntity::class,
        AnimeCacheEntity::class,
        PosterCacheEntity::class,
        MediaExternalIdEntity::class,
        ProviderSettingEntity::class,
        SettingsEntity::class,
        AnimeFtsEntity::class,
    ],
    version = 1,
)
@ConstructedBy(ZenithDatabaseConstructor::class)
abstract class ZenithDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): ZenithBookmarkDao

    abstract fun watchHistoryDao(): ZenithWatchHistoryDao

    abstract fun downloadDao(): ZenithDownloadDao

    abstract fun animeCacheDao(): ZenithAnimeCacheDao

    abstract fun settingsDao(): ZenithSettingsDao

    abstract fun animeFtsDao(): ZenithAnimeFtsDao
}

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect object ZenithDatabaseConstructor : RoomDatabaseConstructor<ZenithDatabase> {
    override fun initialize(): ZenithDatabase
}
