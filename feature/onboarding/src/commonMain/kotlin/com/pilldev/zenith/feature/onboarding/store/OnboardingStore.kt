package com.pilldev.zenith.feature.onboarding.store

import com.arkivanov.mvikotlin.core.store.Store
import com.pilldev.zenith.domain.model.DarkModeConfig
import com.pilldev.zenith.domain.model.ThemeMode

public interface OnboardingStore : Store<OnboardingStore.Intent, OnboardingStore.State, OnboardingStore.Label> {
    public sealed class Intent {
        public data class SetStep(
            val step: Int,
        ) : Intent()

        public object NextStep : Intent()

        public object PreviousStep : Intent()

        public data class SetLegalAccepted(
            val accepted: Boolean,
        ) : Intent()

        public data class SetThemeMode(
            val mode: ThemeMode,
        ) : Intent()

        public data class SetAmoledMode(
            val enabled: Boolean,
        ) : Intent()

        public data class SetDarkModeConfig(
            val config: DarkModeConfig,
        ) : Intent()

        public data class SetImmersiveMode(
            val enabled: Boolean,
        ) : Intent()

        public data class SetDecoderType(
            val type: String,
        ) : Intent()

        public data class SetUseGpuNext(
            val enabled: Boolean,
        ) : Intent()

        public data class SetUseVulkan(
            val enabled: Boolean,
        ) : Intent()

        public data class SetAnime4kType(
            val type: String,
        ) : Intent()

        public data class SetDebandingEnabled(
            val enabled: Boolean,
        ) : Intent()

        public data class SetCasSharpenEnabled(
            val enabled: Boolean,
        ) : Intent()

        public data class SetVolumeNormalization(
            val enabled: Boolean,
        ) : Intent()

        public data class SetAutoSkipOpening(
            val enabled: Boolean,
        ) : Intent()

        public data class SetSkipStep(
            val step: Int,
        ) : Intent()

        public data class SetSeekStep(
            val step: Int,
        ) : Intent()

        public data class HandleGoogleAuth(
            val responseUrl: String?,
        ) : Intent()

        public data class SetRepoUrl(
            val url: String,
        ) : Intent()

        public object FinishOnboarding : Intent()
    }

    public data class State(
        val step: Int = 1,
        val totalSteps: Int = 4,
        val isLegalAccepted: Boolean = false,
        val themeMode: ThemeMode = ThemeMode.ZENITH,
        val isAmoledMode: Boolean = false,
        val darkModeConfig: DarkModeConfig = DarkModeConfig.SYSTEM,
        val isImmersiveMode: Boolean = true,
        val decoderType: String = "hw+",
        val useGpuNext: Boolean = false,
        val useVulkan: Boolean = false,
        val anime4kType: String = "off",
        val debandingEnabled: Boolean = false,
        val casSharpenEnabled: Boolean = false,
        val volumeNormalization: Boolean = false,
        val isAutoSkipOpening: Boolean = true,
        val skipStep: Int = 85,
        val seekStep: Int = 10,
        val repoUrl: String = "",
        val isLoading: Boolean = false,
        val loadingText: String = "",
    )

    public sealed class Label {
        public object NavigateToHome : Label()

        public data class ShowMessage(
            val message: String,
        ) : Label()
    }
}
