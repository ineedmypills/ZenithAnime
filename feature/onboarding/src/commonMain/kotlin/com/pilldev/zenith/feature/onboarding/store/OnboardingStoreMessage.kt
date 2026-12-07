package com.pilldev.zenith.feature.onboarding.store

import com.pilldev.zenith.domain.model.DarkModeConfig
import com.pilldev.zenith.domain.model.ThemeMode

internal sealed class OnboardingStoreMessage {
    data class SetStep(
        val step: Int,
    ) : OnboardingStoreMessage()

    data class SetLegalAccepted(
        val accepted: Boolean,
    ) : OnboardingStoreMessage()

    data class SetThemeMode(
        val mode: ThemeMode,
    ) : OnboardingStoreMessage()

    data class SetAmoledMode(
        val enabled: Boolean,
    ) : OnboardingStoreMessage()

    data class SetDarkModeConfig(
        val config: DarkModeConfig,
    ) : OnboardingStoreMessage()

    data class SetImmersiveMode(
        val enabled: Boolean,
    ) : OnboardingStoreMessage()

    data class SetDecoderType(
        val type: String,
    ) : OnboardingStoreMessage()

    data class SetUseGpuNext(
        val enabled: Boolean,
    ) : OnboardingStoreMessage()

    data class SetUseVulkan(
        val enabled: Boolean,
    ) : OnboardingStoreMessage()

    data class SetAnime4kType(
        val type: String,
    ) : OnboardingStoreMessage()

    data class SetDebandingEnabled(
        val enabled: Boolean,
    ) : OnboardingStoreMessage()

    data class SetCasSharpenEnabled(
        val enabled: Boolean,
    ) : OnboardingStoreMessage()

    data class SetVolumeNormalization(
        val enabled: Boolean,
    ) : OnboardingStoreMessage()

    data class SetAutoSkipOpening(
        val enabled: Boolean,
    ) : OnboardingStoreMessage()

    data class SetSkipStep(
        val step: Int,
    ) : OnboardingStoreMessage()

    data class SetSeekStep(
        val step: Int,
    ) : OnboardingStoreMessage()

    data class SetLoading(
        val isLoading: Boolean,
        val loadingText: String = "",
    ) : OnboardingStoreMessage()

    data class SetRepoUrl(
        val url: String,
    ) : OnboardingStoreMessage()
}
