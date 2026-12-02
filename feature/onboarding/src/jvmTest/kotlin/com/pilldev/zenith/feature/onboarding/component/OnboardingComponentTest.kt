@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.onboarding.component

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.ThemeMode
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAuthRepository
import com.pilldev.zenith.domain.testing.FakeDriveSyncRepository
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.domain.testing.FakeThemeSettingsDelegate
import com.pilldev.zenith.feature.onboarding.store.OnboardingStore
import com.pilldev.zenith.feature.onboarding.store.OnboardingStoreFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OnboardingComponentTest {
    private val testDispatcher = StandardTestDispatcher()
    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private lateinit var themeManager: FakeThemeSettingsDelegate
    private lateinit var playerSettingsRepository: FakePlayerSettingsRepository
    private lateinit var authRepository: FakeAuthRepository
    private lateinit var driveSyncRepository: FakeDriveSyncRepository
    private lateinit var storeFactory: OnboardingStoreFactory
    private lateinit var lifecycle: LifecycleRegistry

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        lifecycle = LifecycleRegistry()
        themeManager = FakeThemeSettingsDelegate()
        playerSettingsRepository = FakePlayerSettingsRepository()
        authRepository = FakeAuthRepository()
        driveSyncRepository = FakeDriveSyncRepository()
        val extensionRepoRepository = com.pilldev.zenith.domain.testing
            .FakeExtensionRepoRepository()
        storeFactory =
            OnboardingStoreFactory(
                storeFactory = DefaultStoreFactory(),
                themeManager = themeManager,
                playerSettingsManager = playerSettingsRepository,
                authRepository = authRepository,
                driveSyncRepository = driveSyncRepository,
                extensionRepoRepository = extensionRepoRepository,
                appDispatchers = testAppDispatchers,
            )
    }

    @AfterTest
    fun tearDown() {
        lifecycle.destroy()
        Dispatchers.resetMain()
    }

    private fun createComponent(): DefaultOnboardingComponent {
        lifecycle.resume()
        return DefaultOnboardingComponent(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            storeFactory = storeFactory,
            driveSyncRepository = driveSyncRepository,
            appDispatchers = testAppDispatchers,
        )
    }

    @Test
    fun `component exposes models and responds to step and setting intents`() {
        val component = createComponent()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, component.models.value.step)

        component.onIntent(OnboardingStore.Intent.NextStep)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(2, component.models.value.step)

        component.onIntent(OnboardingStore.Intent.SetThemeMode(ThemeMode.STANDARD))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(ThemeMode.STANDARD, component.models.value.themeMode)

        component.onIntent(OnboardingStore.Intent.SetLegalAccepted(true))
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(component.models.value.isLegalAccepted)
    }

    @Test
    fun `getGoogleAuthUrl delegates to driveSyncRepository`() {
        val component = createComponent()
        assertNull(component.getGoogleAuthUrl())
    }
}
