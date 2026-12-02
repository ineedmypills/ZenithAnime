package com.pilldev.zenith.di

import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory

/**
 * Release StoreFactory: plain [DefaultStoreFactory] with zero logging overhead.
 */
public fun createStoreFactory(): StoreFactory = DefaultStoreFactory()
