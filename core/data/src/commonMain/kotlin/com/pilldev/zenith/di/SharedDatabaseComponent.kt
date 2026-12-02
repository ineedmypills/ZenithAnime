package com.pilldev.zenith.di

import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao
import com.pilldev.zenith.data.local.dao.ZenithAnimeFtsDao
import com.pilldev.zenith.data.local.dao.ZenithBookmarkDao
import com.pilldev.zenith.data.local.dao.ZenithDownloadDao
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.data.local.dao.ZenithWatchHistoryDao
import com.pilldev.zenith.domain.repository.AppDispatchers
import me.tatarka.inject.annotations.Provides

public interface SharedDatabaseComponent : DatabaseComponent {
    @Provides
    @AppScope
    public fun provideDatabase(
        builder: RoomDatabase.Builder<ZenithDatabase>,
        appDispatchers: AppDispatchers,
    ): ZenithDatabase =
        builder
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(appDispatchers.io)
            .fallbackToDestructiveMigration(true)
            .build()

    @Provides
    @AppScope
    public fun provideZenithSettingsDao(database: ZenithDatabase): ZenithSettingsDao = database.settingsDao()

    @Provides
    @AppScope
    public fun provideZenithAnimeCacheDao(database: ZenithDatabase): ZenithAnimeCacheDao = database.animeCacheDao()

    @Provides
    @AppScope
    public fun provideZenithBookmarkDao(database: ZenithDatabase): ZenithBookmarkDao = database.bookmarkDao()

    @Provides
    @AppScope
    public fun provideZenithDownloadDao(database: ZenithDatabase): ZenithDownloadDao = database.downloadDao()

    @Provides
    @AppScope
    public fun provideZenithWatchHistoryDao(database: ZenithDatabase): ZenithWatchHistoryDao = database.watchHistoryDao()

    @Provides
    @AppScope
    public fun provideZenithAnimeFtsDao(database: ZenithDatabase): ZenithAnimeFtsDao = database.animeFtsDao()
}
