package com.pilldev.zenith.feature.onboarding.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.pilldev.zenith.domain.model.ThemeSettingsDelegate
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.AuthRepository
import com.pilldev.zenith.domain.repository.DriveSyncRepository
import com.pilldev.zenith.domain.repository.ExtensionRepoRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import me.tatarka.inject.annotations.Inject

public class OnboardingStoreFactory
    @Inject
    constructor(
        private val storeFactory: StoreFactory,
        private val themeManager: ThemeSettingsDelegate,
        private val playerSettingsManager: PlayerSettingsRepository,
        private val authRepository: AuthRepository,
        private val driveSyncRepository: DriveSyncRepository,
        private val extensionRepoRepository: ExtensionRepoRepository,
        private val appDispatchers: AppDispatchers,
    ) {
        public fun create(): OnboardingStore =
            object :
                OnboardingStore,
                Store<OnboardingStore.Intent, OnboardingStore.State, OnboardingStore.Label> by storeFactory.create(
                    name = "OnboardingStore",
                    initialState =
                        OnboardingStore.State(
                            themeMode = themeManager.themeMode.value,
                            isAmoledMode = themeManager.isAmoledMode.value,
                            darkModeConfig = themeManager.darkModeConfig.value,
                            isImmersiveMode = themeManager.isImmersiveModeEnabled.value,
                            decoderType = normalizeOnboardingDecoderType(playerSettingsManager.decoderType.value),
                            useGpuNext = playerSettingsManager.useGpuNext.value,
                            useVulkan = playerSettingsManager.useVulkan.value,
                            anime4kType = playerSettingsManager.anime4kType.value,
                            debandingEnabled = playerSettingsManager.debandingEnabled.value,
                            casSharpenEnabled = playerSettingsManager.casSharpenEnabled.value,
                            volumeNormalization = playerSettingsManager.volumeNormalization.value,
                            isAutoSkipOpening = playerSettingsManager.skipOpeningEnabled.value,
                            skipStep = playerSettingsManager.skipStep.value,
                            seekStep = playerSettingsManager.seekStep.value,
                        ),
                    bootstrapper = SimpleBootstrapper(Unit),
                    executorFactory = {
                        OnboardingStoreExecutor(
                            themeManager = themeManager,
                            playerSettingsManager = playerSettingsManager,
                            authRepository = authRepository,
                            driveSyncRepository = driveSyncRepository,
                            extensionRepoRepository = extensionRepoRepository,
                            appDispatchers = appDispatchers,
                        )
                    },
                    reducer = ReducerImpl,
                ) {}

        private object ReducerImpl : Reducer<OnboardingStore.State, OnboardingStoreMessage> {
            override fun OnboardingStore.State.reduce(msg: OnboardingStoreMessage): OnboardingStore.State =
                when (msg) {
                    is OnboardingStoreMessage.SetStep -> copy(step = msg.step)
                    is OnboardingStoreMessage.SetLegalAccepted -> copy(isLegalAccepted = msg.accepted)
                    is OnboardingStoreMessage.SetThemeMode -> copy(themeMode = msg.mode)
                    is OnboardingStoreMessage.SetAmoledMode -> copy(isAmoledMode = msg.enabled)
                    is OnboardingStoreMessage.SetDarkModeConfig -> copy(darkModeConfig = msg.config)
                    is OnboardingStoreMessage.SetImmersiveMode -> copy(isImmersiveMode = msg.enabled)
                    is OnboardingStoreMessage.SetDecoderType -> copy(decoderType = normalizeOnboardingDecoderType(msg.type))
                    is OnboardingStoreMessage.SetUseGpuNext -> copy(useGpuNext = msg.enabled)
                    is OnboardingStoreMessage.SetUseVulkan -> copy(useVulkan = msg.enabled)
                    is OnboardingStoreMessage.SetAnime4kType -> copy(anime4kType = msg.type)
                    is OnboardingStoreMessage.SetDebandingEnabled -> copy(debandingEnabled = msg.enabled)
                    is OnboardingStoreMessage.SetCasSharpenEnabled -> copy(casSharpenEnabled = msg.enabled)
                    is OnboardingStoreMessage.SetVolumeNormalization -> copy(volumeNormalization = msg.enabled)
                    is OnboardingStoreMessage.SetAutoSkipOpening -> copy(isAutoSkipOpening = msg.enabled)
                    is OnboardingStoreMessage.SetSkipStep -> copy(skipStep = msg.step)
                    is OnboardingStoreMessage.SetSeekStep -> copy(seekStep = msg.step)
                    is OnboardingStoreMessage.SetLoading -> copy(isLoading = msg.isLoading, loadingText = msg.loadingText)
                    is OnboardingStoreMessage.SetRepoUrl -> copy(repoUrl = msg.url)
                }
        }
    }

internal fun normalizeOnboardingDecoderType(rawDecoderType: String): String =
    when {
        rawDecoderType.equals("no", ignoreCase = true) ||
            rawDecoderType.equals("sw", ignoreCase = true) ||
            rawDecoderType.equals("software", ignoreCase = true) ||
            rawDecoderType.equals("программный", ignoreCase = true) -> "no"
        rawDecoderType.equals("hw", ignoreCase = true) ||
            rawDecoderType.equals("mediacodec", ignoreCase = true) -> "hw"
        else -> "hw+"
    }
