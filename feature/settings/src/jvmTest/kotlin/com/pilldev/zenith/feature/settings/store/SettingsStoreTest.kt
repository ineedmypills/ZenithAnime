package com.pilldev.zenith.feature.settings.store

import app.cash.turbine.test
import arrow.core.left
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.ConnectivityResult
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAuthRepository
import com.pilldev.zenith.domain.testing.FakeDriveSyncRepository
import com.pilldev.zenith.domain.testing.FakeNetworkDiagnosticsRepository
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsStoreTest {
    private val testDispatcher = StandardTestDispatcher()

    private val fakeDispatchers =
        object : AppDispatchers {
            override val main = testDispatcher
            override val io = testDispatcher
            override val default = testDispatcher
            override val unconfined = testDispatcher
        }

    private val fakeAuthRepository = FakeAuthRepository()
    private val fakeDiagnosticsRepository = FakeNetworkDiagnosticsRepository()
    private val fakePlayerSettingsRepository = FakePlayerSettingsRepository()
    private val fakeDriveSyncRepository = FakeDriveSyncRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun settingsStore_initialState_hasDefaultValues() =
        runTest(testDispatcher) {
            val storeDeps =
                SettingsStoreFactoryDependencies(
                    storeFactory = DefaultStoreFactory(),
                    playerSettingsManager = fakePlayerSettingsRepository,
                    authManager = fakeAuthRepository,
                    googleDriveManager = fakeDriveSyncRepository,
                    networkDiagnosticsManager = fakeDiagnosticsRepository,
                    appDispatchers = fakeDispatchers,
                )
            val factory = SettingsStoreFactory(deps = storeDeps)

            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            assertFalse(store.state.isGoogleLoggedIn)
            assertEquals(0, store.state.providerStatuses.size)

            store.accept(SettingsStore.Intent.CheckProviderStatus("ProviderA", "https://example.com"))
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(1, store.state.providerStatuses.size)
            assertTrue(store.state.providerStatuses["ProviderA"] is ConnectivityResult.Success)
        }

    @Test
    fun settingsStore_syncFailurePublishesTheSpecificDriveError() =
        runTest(testDispatcher) {
            val expectedError = "Provider packages exceed the 128 MiB Google Drive backup limit"
            fakeDriveSyncRepository.syncBundleResult = DomainError.Storage(expectedError).left()
            val storeDeps =
                SettingsStoreFactoryDependencies(
                    storeFactory = DefaultStoreFactory(),
                    playerSettingsManager = fakePlayerSettingsRepository,
                    authManager = fakeAuthRepository,
                    googleDriveManager = fakeDriveSyncRepository,
                    networkDiagnosticsManager = fakeDiagnosticsRepository,
                    appDispatchers = fakeDispatchers,
                )
            val store = SettingsStoreFactory(deps = storeDeps).create()

            store.labels.test {
                store.accept(SettingsStore.Intent.SyncNow)
                testDispatcher.scheduler.advanceUntilIdle()

                val label = awaitItem()
                assertTrue(label is SettingsStore.Label.ShowMessage)
                assertEquals(expectedError, label.message)
                assertFalse(store.state.isLoading)
            }
        }
}
