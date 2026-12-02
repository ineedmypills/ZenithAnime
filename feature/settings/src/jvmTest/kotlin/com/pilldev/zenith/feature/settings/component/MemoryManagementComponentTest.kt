@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.settings.component

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeDownloadRepository
import com.pilldev.zenith.domain.testing.FakeStorageManager
import com.pilldev.zenith.feature.settings.store.MemoryManagementStore
import com.pilldev.zenith.feature.settings.store.MemoryManagementStoreFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

class MemoryManagementComponentTest {
    private val testDispatcher = StandardTestDispatcher()

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private lateinit var storageManager: FakeStorageManager
    private lateinit var downloadRepository: FakeDownloadRepository
    private lateinit var storeFactory: MemoryManagementStoreFactory

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        storageManager = FakeStorageManager()
        downloadRepository = FakeDownloadRepository()
        storeFactory =
            MemoryManagementStoreFactory(
                storeFactory = DefaultStoreFactory(),
                storageManager = storageManager,
                downloadRepository = downloadRepository,
                appDispatchers = testAppDispatchers,
            )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun models_reflectsStoreStateAutomatically() =
        runTest(testDispatcher) {
            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultMemoryManagementComponent(
                    componentContext = context,
                    onOutput = {},
                    appDispatchers = testAppDispatchers,
                    storeFactory = storeFactory,
                )

            testDispatcher.scheduler.advanceUntilIdle()

            val state = component.models.value
            assertFalse(state.isLoading)
            assertNotNull(state.stats)

            lifecycle.destroy()
        }

    @Test
    fun onBack_invokesBackCallback() =
        runTest(testDispatcher) {
            val outputs = mutableListOf<MemoryManagementComponent.Output>()

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultMemoryManagementComponent(
                    componentContext = context,
                    onOutput = { outputs.add(it) },
                    appDispatchers = testAppDispatchers,
                    storeFactory = storeFactory,
                )

            component.onBack()
            assertEquals(listOf<MemoryManagementComponent.Output>(MemoryManagementComponent.Output.NavigateBack), outputs)

            lifecycle.destroy()
        }

    @Test
    fun onIntent_clearsCoilCacheAndUpdatesStore() =
        runTest(testDispatcher) {
            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultMemoryManagementComponent(
                    componentContext = context,
                    onOutput = {},
                    appDispatchers = testAppDispatchers,
                    storeFactory = storeFactory,
                )

            testDispatcher.scheduler.advanceUntilIdle()

            component.onIntent(MemoryManagementStore.Intent.ClearCoilCache)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(1, storageManager.clearCoilCacheCallCount)
            assertEquals(
                0L,
                component.models.value.stats
                    ?.coilCacheBytes
            )

            lifecycle.destroy()
        }
}
