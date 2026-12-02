package com.pilldev.zenith.di

import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.logging.store.LoggingStoreFactory
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory

/**
 * Debug-only StoreFactory that wraps [DefaultStoreFactory] with [LoggingStoreFactory].
 * Logs every Intent → Action → Message → State transition to Logcat,
 * providing a full MVI audit trail for diagnostics.
 */
public fun createStoreFactory(): StoreFactory = LoggingStoreFactory(delegate = DefaultStoreFactory())
