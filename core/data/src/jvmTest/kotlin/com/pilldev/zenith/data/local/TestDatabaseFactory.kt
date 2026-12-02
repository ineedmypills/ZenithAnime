package com.pilldev.zenith.data.local

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext

public fun createInMemoryTestDatabase(
    coroutineContext: CoroutineContext = Dispatchers.Unconfined,
): ZenithDatabase =
    Room
        .inMemoryDatabaseBuilder<ZenithDatabase>()
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(coroutineContext)
        .build()
