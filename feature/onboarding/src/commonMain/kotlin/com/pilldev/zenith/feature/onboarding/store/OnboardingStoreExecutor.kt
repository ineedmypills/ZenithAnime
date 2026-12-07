package com.pilldev.zenith.feature.onboarding.store

import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.pilldev.zenith.domain.model.ThemeSettingsDelegate
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.AuthRepository
import com.pilldev.zenith.domain.repository.DriveSyncRepository
import com.pilldev.zenith.domain.repository.ExtensionRepoRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class OnboardingStoreExecutor(
    private val themeManager: ThemeSettingsDelegate,
    private val playerSettingsManager: PlayerSettingsRepository,
    private val authRepository: AuthRepository,
    private val driveSyncRepository: DriveSyncRepository,
    private val extensionRepoRepository: ExtensionRepoRepository,
    private val appDispatchers: AppDispatchers,
) : CoroutineExecutor<OnboardingStore.Intent, Unit, OnboardingStore.State, OnboardingStoreMessage, OnboardingStore.Label>(
        mainContext = appDispatchers.main,
    ) {
    override fun executeIntent(intent: OnboardingStore.Intent) {
        when (intent) {
            is OnboardingStore.Intent.SetStep -> dispatch(OnboardingStoreMessage.SetStep(intent.step))
            OnboardingStore.Intent.NextStep -> {
                val state = state()
                if (state.step < state.totalSteps) {
                    dispatch(OnboardingStoreMessage.SetStep(state.step + 1))
                }
            }
            OnboardingStore.Intent.PreviousStep -> {
                val state = state()
                if (state.step > 1) {
                    dispatch(OnboardingStoreMessage.SetStep(state.step - 1))
                }
            }
            is OnboardingStore.Intent.SetLegalAccepted -> {
                dispatch(OnboardingStoreMessage.SetLegalAccepted(intent.accepted))
            }
            is OnboardingStore.Intent.SetThemeMode -> {
                themeManager.setThemeMode(intent.mode)
                dispatch(OnboardingStoreMessage.SetThemeMode(intent.mode))
            }
            is OnboardingStore.Intent.SetAmoledMode -> {
                themeManager.setAmoledMode(intent.enabled)
                dispatch(OnboardingStoreMessage.SetAmoledMode(intent.enabled))
            }
            is OnboardingStore.Intent.SetDarkModeConfig -> {
                themeManager.setDarkModeConfig(intent.config)
                dispatch(OnboardingStoreMessage.SetDarkModeConfig(intent.config))
            }
            is OnboardingStore.Intent.SetImmersiveMode -> {
                themeManager.setImmersiveModeEnabled(intent.enabled)
                dispatch(OnboardingStoreMessage.SetImmersiveMode(intent.enabled))
            }
            is OnboardingStore.Intent.SetDecoderType -> {
                val normalized = normalizeOnboardingDecoderType(intent.type)
                playerSettingsManager.setDecoderType(normalized)
                dispatch(OnboardingStoreMessage.SetDecoderType(normalized))
            }
            is OnboardingStore.Intent.SetUseGpuNext -> {
                playerSettingsManager.setUseGpuNext(intent.enabled)
                dispatch(OnboardingStoreMessage.SetUseGpuNext(intent.enabled))
            }
            is OnboardingStore.Intent.SetUseVulkan -> {
                playerSettingsManager.setUseVulkan(intent.enabled)
                dispatch(OnboardingStoreMessage.SetUseVulkan(intent.enabled))
            }
            is OnboardingStore.Intent.SetAnime4kType -> {
                playerSettingsManager.setAnime4kType(intent.type)
                dispatch(OnboardingStoreMessage.SetAnime4kType(intent.type))
            }
            is OnboardingStore.Intent.SetDebandingEnabled -> {
                playerSettingsManager.setDebandingEnabled(intent.enabled)
                dispatch(OnboardingStoreMessage.SetDebandingEnabled(intent.enabled))
            }
            is OnboardingStore.Intent.SetCasSharpenEnabled -> {
                playerSettingsManager.setCasSharpenEnabled(intent.enabled)
                dispatch(OnboardingStoreMessage.SetCasSharpenEnabled(intent.enabled))
            }
            is OnboardingStore.Intent.SetVolumeNormalization -> {
                playerSettingsManager.setVolumeNormalization(intent.enabled)
                dispatch(OnboardingStoreMessage.SetVolumeNormalization(intent.enabled))
            }
            is OnboardingStore.Intent.SetAutoSkipOpening -> {
                playerSettingsManager.setSkipOpeningEnabled(intent.enabled)
                dispatch(OnboardingStoreMessage.SetAutoSkipOpening(intent.enabled))
            }
            is OnboardingStore.Intent.SetSkipStep -> {
                playerSettingsManager.setSkipStep(intent.step)
                dispatch(OnboardingStoreMessage.SetSkipStep(intent.step))
            }
            is OnboardingStore.Intent.SetSeekStep -> {
                playerSettingsManager.setSeekStep(intent.step)
                dispatch(OnboardingStoreMessage.SetSeekStep(intent.step))
            }
            is OnboardingStore.Intent.HandleGoogleAuth -> handleGoogleAuth(intent.responseUrl)
            is OnboardingStore.Intent.SetRepoUrl -> {
                dispatch(OnboardingStoreMessage.SetRepoUrl(intent.url))
            }
            OnboardingStore.Intent.FinishOnboarding -> {
                val state = state()
                playerSettingsManager.setFirstLaunch(false)
                themeManager.setOnboarded(true)
                scope.launch {
                    if (state.repoUrl.isNotBlank()) {
                        withContext(appDispatchers.io) {
                            extensionRepoRepository.addRepository(state.repoUrl.trim())
                        }
                    }
                    val isGoogleLoggedIn = withContext(appDispatchers.io) {
                        authRepository.isGoogleLoggedIn()
                    }
                    if (isGoogleLoggedIn) {
                        val syncResult = withContext(appDispatchers.io) {
                            driveSyncRepository.syncBundle()
                        }
                        if (syncResult is arrow.core.Either.Left) {
                            publish(OnboardingStore.Label.ShowMessage(syncResult.value.message))
                        }
                    }
                    publish(OnboardingStore.Label.NavigateToHome)
                }
            }
        }
    }

    private fun handleGoogleAuth(responseUrl: String?) {
        scope.launch {
            if (responseUrl == null) {
                publish(OnboardingStore.Label.ShowMessage("Ошибка авторизации"))
                return@launch
            }
            dispatch(OnboardingStoreMessage.SetLoading(true, "Авторизация в Google Drive..."))
            val success =
                withContext(appDispatchers.io) {
                    driveSyncRepository.handleAuthorizationResponse(responseUrl)
                }
            if (success) {
                dispatch(OnboardingStoreMessage.SetLoading(true, "Поиск резервной копии..."))

                val remoteBundle =
                    withContext(appDispatchers.io) {
                        driveSyncRepository.getRemoteBundle()
                    }
                if (remoteBundle != null) {
                    dispatch(OnboardingStoreMessage.SetLoading(true, "Восстановление данных..."))
                    val syncResult = withContext(appDispatchers.io) {
                        driveSyncRepository.syncBundle()
                    }
                    if (syncResult is arrow.core.Either.Left) {
                        publish(OnboardingStore.Label.ShowMessage(syncResult.value.message))
                    }
                    playerSettingsManager.setFirstLaunch(false)
                    themeManager.setOnboarded(true)
                    publish(OnboardingStore.Label.NavigateToHome)
                } else {
                    val settings =
                        withContext(appDispatchers.io) {
                            driveSyncRepository.getRemoteSettings()
                        }
                    if (settings != null) {
                        dispatch(OnboardingStoreMessage.SetLoading(true, "Восстановление настроек..."))
                        playerSettingsManager.updateFromDto(settings)
                        val syncResult = withContext(appDispatchers.io) {
                            driveSyncRepository.syncBundle()
                        }
                        if (syncResult is arrow.core.Either.Left) {
                            publish(OnboardingStore.Label.ShowMessage(syncResult.value.message))
                        }
                        playerSettingsManager.setFirstLaunch(false)
                        themeManager.setOnboarded(true)
                        publish(OnboardingStore.Label.NavigateToHome)
                    } else {
                        publish(OnboardingStore.Label.ShowMessage("Резервная копия не найдена. Продолжение настройки..."))
                        val state = state()
                        dispatch(OnboardingStoreMessage.SetStep(state.step + 1))
                    }
                }
            } else {
                publish(OnboardingStore.Label.ShowMessage("Ошибка авторизации Google Drive"))
            }
            dispatch(OnboardingStoreMessage.SetLoading(false))
        }
    }
}
