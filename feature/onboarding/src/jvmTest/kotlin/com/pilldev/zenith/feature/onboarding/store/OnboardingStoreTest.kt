@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.onboarding.store

import app.cash.turbine.test
import arrow.core.left
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.DarkModeConfig
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.ThemeMode
import com.pilldev.zenith.domain.model.ZenithSyncBundle
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAuthRepository
import com.pilldev.zenith.domain.testing.FakeDriveSyncRepository
import com.pilldev.zenith.domain.testing.FakeExtensionRepoRepository
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.domain.testing.FakeThemeSettingsDelegate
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
import kotlin.test.assertTrue

class OnboardingStoreTest {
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
    private lateinit var extensionRepoRepository: FakeExtensionRepoRepository
    private lateinit var storeFactory: OnboardingStoreFactory

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        themeManager = FakeThemeSettingsDelegate()
        playerSettingsRepository = FakePlayerSettingsRepository()
        authRepository = FakeAuthRepository()
        driveSyncRepository = FakeDriveSyncRepository()
        extensionRepoRepository = FakeExtensionRepoRepository()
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
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state reflects theme and player preferences`() {
        themeManager.setThemeMode(ThemeMode.EXPRESSIVE)
        playerSettingsRepository.setDecoderType("hw+")

        val store = storeFactory.create()
        val state = store.state

        assertEquals(1, state.step)
        assertEquals(4, state.totalSteps)
        assertFalse(state.isLegalAccepted)
        assertEquals(ThemeMode.EXPRESSIVE, state.themeMode)
        assertEquals("hw+", state.decoderType)
        assertEquals(DarkModeConfig.SYSTEM, state.darkModeConfig)
        assertFalse(state.isAmoledMode)
        assertEquals("off", OnboardingStore.State().anime4kType)
    }

    @Test
    fun `initial state normalizes decoderType variants to hw+ or hw`() {
        for (hwPlusVariant in listOf("auto", "auto-safe", "auto-copy", "mediacodec-copy", "hw+", "HW+")) {
            playerSettingsRepository.setDecoderType(hwPlusVariant)
            val store = storeFactory.create()
            assertEquals("hw+", store.state.decoderType, "Expected $hwPlusVariant to normalize to hw+")
        }

        for (hwVariant in listOf("hw", "HW", "mediacodec", "MediaCodec")) {
            playerSettingsRepository.setDecoderType(hwVariant)
            val store = storeFactory.create()
            assertEquals("hw", store.state.decoderType, "Expected $hwVariant to normalize to hw")
        }

        for (swVariant in listOf("no", "sw", "SW", "software", "Программный")) {
            playerSettingsRepository.setDecoderType(swVariant)
            val store = storeFactory.create()
            assertEquals("no", store.state.decoderType, "Expected $swVariant to normalize to no")
        }
    }

    @Test
    fun `navigation through onboarding steps respects boundaries`() {
        val store = storeFactory.create()

        assertEquals(1, store.state.step)

        store.accept(OnboardingStore.Intent.PreviousStep)
        assertEquals(1, store.state.step) // boundary check: cannot go below 1

        store.accept(OnboardingStore.Intent.NextStep)
        assertEquals(2, store.state.step)

        store.accept(OnboardingStore.Intent.NextStep)
        assertEquals(3, store.state.step)

        store.accept(OnboardingStore.Intent.NextStep)
        assertEquals(4, store.state.step)

        store.accept(OnboardingStore.Intent.NextStep)
        assertEquals(4, store.state.step) // boundary check: cannot exceed totalSteps=4

        store.accept(OnboardingStore.Intent.PreviousStep)
        assertEquals(3, store.state.step)

        store.accept(OnboardingStore.Intent.SetStep(2))
        assertEquals(2, store.state.step)
    }

    @Test
    fun `appearance and theme settings intents update store and delegate`() {
        val store = storeFactory.create()

        store.accept(OnboardingStore.Intent.SetLegalAccepted(true))
        assertTrue(store.state.isLegalAccepted)

        store.accept(OnboardingStore.Intent.SetThemeMode(ThemeMode.STANDARD))
        assertEquals(ThemeMode.STANDARD, store.state.themeMode)
        assertEquals(ThemeMode.STANDARD, themeManager.themeMode.value)

        store.accept(OnboardingStore.Intent.SetAmoledMode(true))
        assertTrue(store.state.isAmoledMode)
        assertTrue(themeManager.isAmoledMode.value)

        store.accept(OnboardingStore.Intent.SetDarkModeConfig(DarkModeConfig.LIGHT))
        assertEquals(DarkModeConfig.LIGHT, store.state.darkModeConfig)
        assertEquals(DarkModeConfig.LIGHT, themeManager.darkModeConfig.value)

        store.accept(OnboardingStore.Intent.SetImmersiveMode(false))
        assertFalse(store.state.isImmersiveMode)
        assertFalse(themeManager.isImmersiveModeEnabled.value)
    }

    @Test
    fun `player and playback configuration intents update store and repository`() {
        val store = storeFactory.create()

        store.accept(OnboardingStore.Intent.SetDecoderType("no"))
        assertEquals("no", store.state.decoderType)
        assertEquals("no", playerSettingsRepository.decoderType.value)

        store.accept(OnboardingStore.Intent.SetDecoderType("hw"))
        assertEquals("hw", store.state.decoderType)
        assertEquals("hw", playerSettingsRepository.decoderType.value)

        store.accept(OnboardingStore.Intent.SetUseGpuNext(true))
        assertTrue(store.state.useGpuNext)
        assertTrue(playerSettingsRepository.useGpuNext.value)

        store.accept(OnboardingStore.Intent.SetUseVulkan(true))
        assertTrue(store.state.useVulkan)
        assertTrue(playerSettingsRepository.useVulkan.value)

        store.accept(OnboardingStore.Intent.SetAnime4kType("GAN"))
        assertEquals("GAN", store.state.anime4kType)
        assertEquals("GAN", playerSettingsRepository.anime4kType.value)

        store.accept(OnboardingStore.Intent.SetDebandingEnabled(true))
        assertTrue(store.state.debandingEnabled)
        assertTrue(playerSettingsRepository.debandingEnabled.value)

        store.accept(OnboardingStore.Intent.SetCasSharpenEnabled(true))
        assertTrue(store.state.casSharpenEnabled)
        assertTrue(playerSettingsRepository.casSharpenEnabled.value)

        store.accept(OnboardingStore.Intent.SetVolumeNormalization(true))
        assertTrue(store.state.volumeNormalization)
        assertTrue(playerSettingsRepository.volumeNormalization.value)

        store.accept(OnboardingStore.Intent.SetAutoSkipOpening(false))
        assertFalse(store.state.isAutoSkipOpening)
        assertFalse(playerSettingsRepository.skipOpeningEnabled.value)

        store.accept(OnboardingStore.Intent.SetSkipStep(90))
        assertEquals(90, store.state.skipStep)
        assertEquals(90, playerSettingsRepository.skipStep.value)

        store.accept(OnboardingStore.Intent.SetSeekStep(15))
        assertEquals(15, store.state.seekStep)
        assertEquals(15, playerSettingsRepository.seekStep.value)
    }

    @Test
    fun `finish onboarding marks onboarded and navigates to home`() =
        runTest(testDispatcher) {
            val store = storeFactory.create()

            store.labels.test {
                store.accept(OnboardingStore.Intent.FinishOnboarding)
                testDispatcher.scheduler.advanceUntilIdle()

                val label = awaitItem()
                assertEquals(OnboardingStore.Label.NavigateToHome, label)
                assertFalse(playerSettingsRepository.isFirstLaunch.value)
                assertTrue(themeManager.isOnboarded.value)
            }
        }

    @Test
    fun `handle google auth with null intent publishes error label`() =
        runTest(testDispatcher) {
            val store = storeFactory.create()

            store.labels.test {
                store.accept(OnboardingStore.Intent.HandleGoogleAuth(null))
                testDispatcher.scheduler.advanceUntilIdle()

                val label = awaitItem()
                assertTrue(label is OnboardingStore.Label.ShowMessage)
                assertEquals("Ошибка авторизации", label.message)
            }
        }

    @Test
    fun `handle google auth success with remote settings updates preferences and navigates home`() =
        runTest(testDispatcher) {
            driveSyncRepository.remoteSettings =
                playerSettingsRepository.getSettingsAsDto().copy(
                    maxRating = "r_plus",
                    showHentai = true,
                )

            val store = storeFactory.create()

            store.labels.test {
                store.accept(OnboardingStore.Intent.HandleGoogleAuth("valid_token_intent"))
                testDispatcher.scheduler.advanceUntilIdle()

                val label = awaitItem()
                assertEquals(OnboardingStore.Label.NavigateToHome, label)

                assertFalse(playerSettingsRepository.isFirstLaunch.value)
                assertTrue(themeManager.isOnboarded.value)
                assertEquals("r_plus", playerSettingsRepository.maxRating.value)
            }
        }

    @Test
    fun `handle google auth reports bundle restore errors before navigating home`() =
        runTest(testDispatcher) {
            val expectedError = "Provider packages in the Google Drive backup exceed the 128 MiB limit"
            driveSyncRepository.remoteBundle = ZenithSyncBundle(timestamp = 1L)
            driveSyncRepository.syncBundleResult = DomainError.Storage(expectedError).left()

            val store = storeFactory.create()

            store.labels.test {
                store.accept(OnboardingStore.Intent.HandleGoogleAuth("valid_token_intent"))
                testDispatcher.scheduler.advanceUntilIdle()

                val message = awaitItem()
                assertTrue(message is OnboardingStore.Label.ShowMessage)
                assertEquals(expectedError, message.message)
                assertEquals(OnboardingStore.Label.NavigateToHome, awaitItem())
            }
        }

    @Test
    fun `initial state is clean by default without preselected providers`() {
        val store = storeFactory.create()
        assertEquals("", store.state.repoUrl)
    }

    @Test
    fun `set repo url updates state and saves repo to repository on finish`() =
        runTest {
            val store = storeFactory.create()

            store.accept(OnboardingStore.Intent.SetRepoUrl("https://example.com/custom_repo.json"))
            assertEquals("https://example.com/custom_repo.json", store.state.repoUrl)

            store.labels.test {
                store.accept(OnboardingStore.Intent.FinishOnboarding)
                assertEquals(OnboardingStore.Label.NavigateToHome, awaitItem())
                assertTrue(extensionRepoRepository.getAllRepositories().contains("https://example.com/custom_repo.json"))
            }
        }

    @Test
    fun `finish onboarding without repo url leaves repository empty`() =
        runTest {
            val store = storeFactory.create()
            assertEquals("", store.state.repoUrl)

            store.labels.test {
                store.accept(OnboardingStore.Intent.FinishOnboarding)
                assertEquals(OnboardingStore.Label.NavigateToHome, awaitItem())
                assertTrue(extensionRepoRepository.getAllRepositories().isEmpty())
            }
        }

    @Test
    fun `finish onboarding locally when google not connected does not sync or emit auth error`() =
        runTest(testDispatcher) {
            authRepository.googleAccessToken = null
            var syncBundleCalls = 0
            val trackingDriveSync = object : com.pilldev.zenith.domain.repository.DriveSyncRepository by driveSyncRepository {
                override suspend fun syncBundle(): arrow.core.Either<DomainError, Unit> {
                    syncBundleCalls++
                    return DomainError.Auth("Google Drive account is not connected").left()
                }
            }
            val customFactory =
                OnboardingStoreFactory(
                    storeFactory = DefaultStoreFactory(),
                    themeManager = themeManager,
                    playerSettingsManager = playerSettingsRepository,
                    authRepository = authRepository,
                    driveSyncRepository = trackingDriveSync,
                    extensionRepoRepository = extensionRepoRepository,
                    appDispatchers = testAppDispatchers,
                )

            val store = customFactory.create()
            store.labels.test {
                store.accept(OnboardingStore.Intent.FinishOnboarding)
                testDispatcher.scheduler.advanceUntilIdle()

                assertEquals(OnboardingStore.Label.NavigateToHome, awaitItem())
                expectNoEvents()
            }
            assertEquals(0, syncBundleCalls)
            assertFalse(playerSettingsRepository.isFirstLaunch.value)
            assertTrue(themeManager.isOnboarded.value)
        }
}
