package com.pilldev.zenith.domain.model

public enum class EffectInteractionSeverity {
    REDUNDANT,
    WARNING,
}

public enum class EffectInteractionReason {
    CAS_REDUNDANT_WITH_ANIME4K_ULTRA_FSR,
    CAS_DOUBLE_SHARPEN_WITH_ULTRA_DEBLUR,
    CAS_CONFLICTS_WITH_MPV_SHARPEN,
    CAS_WITH_ANIME4K_SHARP_RINGING,
    DEBAND_GRAIN_AMPLIFIED_BY_CAS,
    KRIG_OVERRIDES_MPV_CSCALE,
    KRIG_WITH_ULTRA_SSH_CHROMA_DEBLUR,
    HQ_SCALING_REDUNDANT_WITH_UPSCALER,
    HEAVY_UPSCALER_WITH_RIFE_GPU_OVERLOAD,
    UPSCALER_WITH_INTERPOLATION_HIGH_LOAD,
    ARTCNN_C4F32_HEAVY_ON_MOBILE,
    HEAVY_ANIME4K_ON_MOBILE,
    SHARPEN_IGNORED_ON_GPU_NEXT,
    ANTIRINGING_REDUNDANT_WITH_SHADERS,
    AMBIENT_WITH_HEAVY_UPSCALER_MOBILE,
}

public enum class EffectInteractionResolution {
    DISABLE_AMD_CAS,
    DISABLE_KRIG_BILATERAL,
    DISABLE_HQ_SCALING,
    DISABLE_ANTIRINGING,
    DISABLE_DEBANDING,
    DISABLE_INTERPOLATION,
    DISABLE_AMBIENT_MODE,
    SWITCH_TO_LIGHTER_UPSCALER,
    SWITCH_ARTCNN_TO_C4F16,
    SWITCH_ANIME4K_TO_OPTIMAL,
    RESET_MPV_SHARPNESS,
}

public data class EffectInteractionIssue(
    val reason: EffectInteractionReason,
    val severity: EffectInteractionSeverity,
    val resolution: EffectInteractionResolution,
)

public object VideoEffectInteractionValidator {
    public fun analyze(
        anime4kType: String,
        anime4kMode: String,
        krigBilateralEnabled: Boolean,
        casSharpenEnabled: Boolean,
        interpolationEngine: InterpolationEngine,
        mpvHighQualityScaling: Boolean,
        debandingEnabled: Boolean,
        sharpnessVal: Int = 0,
        useGpuNext: Boolean = true,
        isMobile: Boolean = false,
        mpvAntiRinging: Boolean = false,
        ambientModeEnabled: Boolean = false,
    ): List<EffectInteractionIssue> {
        val engine = EnhancerEngine.fromRawId(anime4kType)
        val ultraPreset = if (engine == EnhancerEngine.ANIME4K_ULTRA) Anime4kUltraPreset.fromRawId(anime4kMode) else null
        val anime4kPreset = if (engine == EnhancerEngine.ANIME4K) Anime4kPreset.fromRawId(anime4kType) else null
        val gpuProfile = GpuProfile.fromRawId(anime4kMode)
        val artCnnModel = if (engine == EnhancerEngine.ART_CNN) ArtCnnModel.fromRawId(anime4kMode) else null

        val isUltraFsr =
            ultraPreset == Anime4kUltraPreset.BASE ||
                ultraPreset == Anime4kUltraPreset.DBH_SHARP ||
                ultraPreset == Anime4kUltraPreset.SH ||
                ultraPreset == Anime4kUltraPreset.SSH
        val isUltraDeblurCnn =
            ultraPreset == Anime4kUltraPreset.DBL ||
                ultraPreset == Anime4kUltraPreset.DBM ||
                ultraPreset == Anime4kUltraPreset.DBH
        val isHeavyUpscaler =
            engine == EnhancerEngine.ART_CNN ||
                (engine == EnhancerEngine.ANIME4K && (gpuProfile == GpuProfile.HIGH || gpuProfile == GpuProfile.MAXIMUM)) ||
                isUltraDeblurCnn

        val issues = mutableListOf<EffectInteractionIssue>()

        // 1. AMD CAS redundancy / double-sharpening conflicts
        if (casSharpenEnabled) {
            when {
                isUltraFsr ->
                    issues +=
                        EffectInteractionIssue(
                            reason = EffectInteractionReason.CAS_REDUNDANT_WITH_ANIME4K_ULTRA_FSR,
                            severity = EffectInteractionSeverity.REDUNDANT,
                            resolution = EffectInteractionResolution.DISABLE_AMD_CAS,
                        )
                isUltraDeblurCnn ->
                    issues +=
                        EffectInteractionIssue(
                            reason = EffectInteractionReason.CAS_DOUBLE_SHARPEN_WITH_ULTRA_DEBLUR,
                            severity = EffectInteractionSeverity.WARNING,
                            resolution = EffectInteractionResolution.DISABLE_AMD_CAS,
                        )
                engine == EnhancerEngine.ANIME4K &&
                    (anime4kPreset == Anime4kPreset.MODE_A || anime4kPreset == Anime4kPreset.MODE_A_A) ->
                    issues +=
                        EffectInteractionIssue(
                            reason = EffectInteractionReason.CAS_WITH_ANIME4K_SHARP_RINGING,
                            severity = EffectInteractionSeverity.WARNING,
                            resolution = EffectInteractionResolution.DISABLE_AMD_CAS,
                        )
            }
            if (!useGpuNext && sharpnessVal != 0) {
                issues +=
                    EffectInteractionIssue(
                        reason = EffectInteractionReason.CAS_CONFLICTS_WITH_MPV_SHARPEN,
                        severity = EffectInteractionSeverity.REDUNDANT,
                        resolution = EffectInteractionResolution.RESET_MPV_SHARPNESS,
                    )
            }
            if (debandingEnabled) {
                issues +=
                    EffectInteractionIssue(
                        reason = EffectInteractionReason.DEBAND_GRAIN_AMPLIFIED_BY_CAS,
                        severity = EffectInteractionSeverity.WARNING,
                        resolution = EffectInteractionResolution.DISABLE_AMD_CAS,
                    )
            }
        }

        // 2. Chroma & mpv HQ scaling redundancies
        if (krigBilateralEnabled && ultraPreset == Anime4kUltraPreset.SSH) {
            issues +=
                EffectInteractionIssue(
                    reason = EffectInteractionReason.KRIG_WITH_ULTRA_SSH_CHROMA_DEBLUR,
                    severity = EffectInteractionSeverity.WARNING,
                    resolution = EffectInteractionResolution.DISABLE_KRIG_BILATERAL,
                )
        }
        if (mpvHighQualityScaling) {
            if (krigBilateralEnabled) {
                issues +=
                    EffectInteractionIssue(
                        reason = EffectInteractionReason.KRIG_OVERRIDES_MPV_CSCALE,
                        severity = EffectInteractionSeverity.REDUNDANT,
                        resolution = EffectInteractionResolution.DISABLE_HQ_SCALING,
                    )
            } else if (engine == EnhancerEngine.ANIME4K || engine == EnhancerEngine.ANIME4K_ULTRA || engine == EnhancerEngine.ART_CNN) {
                issues +=
                    EffectInteractionIssue(
                        reason = EffectInteractionReason.HQ_SCALING_REDUNDANT_WITH_UPSCALER,
                        severity = EffectInteractionSeverity.REDUNDANT,
                        resolution = EffectInteractionResolution.DISABLE_HQ_SCALING,
                    )
            }
        }

        // 3. Upscaler + Interpolation combined load
        if (engine != EnhancerEngine.OFF && interpolationEngine != InterpolationEngine.OFF) {
            if (interpolationEngine == InterpolationEngine.AI_RIFE && isHeavyUpscaler) {
                issues +=
                    EffectInteractionIssue(
                        reason = EffectInteractionReason.HEAVY_UPSCALER_WITH_RIFE_GPU_OVERLOAD,
                        severity = EffectInteractionSeverity.WARNING,
                        resolution = EffectInteractionResolution.SWITCH_TO_LIGHTER_UPSCALER,
                    )
            } else {
                issues +=
                    EffectInteractionIssue(
                        reason = EffectInteractionReason.UPSCALER_WITH_INTERPOLATION_HIGH_LOAD,
                        severity = EffectInteractionSeverity.WARNING,
                        resolution = EffectInteractionResolution.DISABLE_INTERPOLATION,
                    )
            }
        }

        // 4. Mobile-specific heavy profile advisories
        if (isMobile) {
            if (engine == EnhancerEngine.ART_CNN && artCnnModel == ArtCnnModel.C4F32_HQ) {
                issues +=
                    EffectInteractionIssue(
                        reason = EffectInteractionReason.ARTCNN_C4F32_HEAVY_ON_MOBILE,
                        severity = EffectInteractionSeverity.WARNING,
                        resolution = EffectInteractionResolution.SWITCH_ARTCNN_TO_C4F16,
                    )
            }
            if (engine == EnhancerEngine.ANIME4K && (gpuProfile == GpuProfile.HIGH || gpuProfile == GpuProfile.MAXIMUM)) {
                issues +=
                    EffectInteractionIssue(
                        reason = EffectInteractionReason.HEAVY_ANIME4K_ON_MOBILE,
                        severity = EffectInteractionSeverity.WARNING,
                        resolution = EffectInteractionResolution.SWITCH_ANIME4K_TO_OPTIMAL,
                    )
            }
            if (ambientModeEnabled && isHeavyUpscaler) {
                issues +=
                    EffectInteractionIssue(
                        reason = EffectInteractionReason.AMBIENT_WITH_HEAVY_UPSCALER_MOBILE,
                        severity = EffectInteractionSeverity.WARNING,
                        resolution = EffectInteractionResolution.DISABLE_AMBIENT_MODE,
                    )
            }
        }

        // 5. mpv built-in sharpness under gpu-next & anti-ringing redundancy
        if (useGpuNext && sharpnessVal != 0) {
            issues +=
                EffectInteractionIssue(
                    reason = EffectInteractionReason.SHARPEN_IGNORED_ON_GPU_NEXT,
                    severity = EffectInteractionSeverity.REDUNDANT,
                    resolution = EffectInteractionResolution.RESET_MPV_SHARPNESS,
                )
        }
        if (mpvAntiRinging &&
            krigBilateralEnabled &&
            (engine == EnhancerEngine.ANIME4K || engine == EnhancerEngine.ANIME4K_ULTRA || engine == EnhancerEngine.ART_CNN)
        ) {
            issues +=
                EffectInteractionIssue(
                    reason = EffectInteractionReason.ANTIRINGING_REDUNDANT_WITH_SHADERS,
                    severity = EffectInteractionSeverity.REDUNDANT,
                    resolution = EffectInteractionResolution.DISABLE_ANTIRINGING,
                )
        }

        return issues
    }
}
