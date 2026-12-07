package com.pilldev.zenith.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VideoEffectInteractionValidatorTest {
    @Test
    fun cleanConfiguration_producesNoIssues() {
        val issues =
            VideoEffectInteractionValidator.analyze(
                anime4kType = Anime4kPreset.MODE_B.rawId,
                anime4kMode = GpuProfile.OPTIMAL.rawId,
                krigBilateralEnabled = true,
                casSharpenEnabled = false,
                interpolationEngine = InterpolationEngine.OFF,
                mpvHighQualityScaling = false,
                debandingEnabled = false,
                sharpnessVal = 0,
                useGpuNext = true,
                isMobile = true,
            )
        assertTrue(issues.isEmpty())
    }

    @Test
    fun amdCasWithAnime4kUltraFsr_isFlaggedRedundant() {
        val issues =
            VideoEffectInteractionValidator.analyze(
                anime4kType = EnhancerEngine.ANIME4K_ULTRA.rawId,
                anime4kMode = Anime4kUltraPreset.BASE.rawId,
                krigBilateralEnabled = false,
                casSharpenEnabled = true,
                interpolationEngine = InterpolationEngine.OFF,
                mpvHighQualityScaling = false,
                debandingEnabled = false,
            )
        assertEquals(1, issues.size)
        assertEquals(EffectInteractionReason.CAS_REDUNDANT_WITH_ANIME4K_ULTRA_FSR, issues.single().reason)
        assertEquals(EffectInteractionSeverity.REDUNDANT, issues.single().severity)
        assertEquals(EffectInteractionResolution.DISABLE_AMD_CAS, issues.single().resolution)
    }

    @Test
    fun amdCasWithAnime4kUltraDeblur_warnsDoubleSharpen() {
        val issues =
            VideoEffectInteractionValidator.analyze(
                anime4kType = EnhancerEngine.ANIME4K_ULTRA.rawId,
                anime4kMode = Anime4kUltraPreset.DBM.rawId,
                krigBilateralEnabled = false,
                casSharpenEnabled = true,
                interpolationEngine = InterpolationEngine.OFF,
                mpvHighQualityScaling = false,
                debandingEnabled = false,
            )
        assertTrue(issues.any { it.reason == EffectInteractionReason.CAS_DOUBLE_SHARPEN_WITH_ULTRA_DEBLUR })
    }

    @Test
    fun amdCasWithMpvSharpenAndDebanding_reportsBothConflicts() {
        val issues =
            VideoEffectInteractionValidator.analyze(
                anime4kType = EnhancerEngine.OFF.rawId,
                anime4kMode = GpuProfile.OPTIMAL.rawId,
                krigBilateralEnabled = false,
                casSharpenEnabled = true,
                interpolationEngine = InterpolationEngine.OFF,
                mpvHighQualityScaling = false,
                debandingEnabled = true,
                sharpnessVal = 25,
                useGpuNext = false,
            )
        assertTrue(issues.any { it.reason == EffectInteractionReason.CAS_CONFLICTS_WITH_MPV_SHARPEN })
        assertTrue(issues.any { it.reason == EffectInteractionReason.DEBAND_GRAIN_AMPLIFIED_BY_CAS })
    }

    @Test
    fun krigAndHqScalingAndUltraSsh_flagRedundancies() {
        val issues =
            VideoEffectInteractionValidator.analyze(
                anime4kType = EnhancerEngine.ANIME4K_ULTRA.rawId,
                anime4kMode = Anime4kUltraPreset.SSH.rawId,
                krigBilateralEnabled = true,
                casSharpenEnabled = false,
                interpolationEngine = InterpolationEngine.OFF,
                mpvHighQualityScaling = true,
                debandingEnabled = false,
            )
        assertTrue(issues.any { it.reason == EffectInteractionReason.KRIG_WITH_ULTRA_SSH_CHROMA_DEBLUR })
        assertTrue(issues.any { it.reason == EffectInteractionReason.KRIG_OVERRIDES_MPV_CSCALE })
    }

    @Test
    fun heavyUpscalerWithRife_warnsGpuOverloadWithoutDuplicateGenericWarning() {
        val issues =
            VideoEffectInteractionValidator.analyze(
                anime4kType = EnhancerEngine.ART_CNN.rawId,
                anime4kMode = ArtCnnModel.C4F32_HQ.rawId,
                krigBilateralEnabled = false,
                casSharpenEnabled = false,
                interpolationEngine = InterpolationEngine.AI_RIFE,
                mpvHighQualityScaling = false,
                debandingEnabled = false,
                isMobile = false,
            )
        assertTrue(issues.any { it.reason == EffectInteractionReason.HEAVY_UPSCALER_WITH_RIFE_GPU_OVERLOAD })
        assertTrue(issues.none { it.reason == EffectInteractionReason.UPSCALER_WITH_INTERPOLATION_HIGH_LOAD })
    }

    @Test
    fun mobileHeavyProfiles_warnOnArtCnnC4f32AndHighAnime4k() {
        val artCnnIssues =
            VideoEffectInteractionValidator.analyze(
                anime4kType = EnhancerEngine.ART_CNN.rawId,
                anime4kMode = ArtCnnModel.C4F32_HQ.rawId,
                krigBilateralEnabled = false,
                casSharpenEnabled = false,
                interpolationEngine = InterpolationEngine.OFF,
                mpvHighQualityScaling = false,
                debandingEnabled = false,
                isMobile = true,
            )
        assertTrue(artCnnIssues.any { it.reason == EffectInteractionReason.ARTCNN_C4F32_HEAVY_ON_MOBILE })

        val anime4kIssues =
            VideoEffectInteractionValidator.analyze(
                anime4kType = Anime4kPreset.MODE_A.rawId,
                anime4kMode = GpuProfile.MAXIMUM.rawId,
                krigBilateralEnabled = false,
                casSharpenEnabled = false,
                interpolationEngine = InterpolationEngine.MPV_TEMPORAL,
                mpvHighQualityScaling = false,
                debandingEnabled = false,
                isMobile = true,
            )
        assertTrue(anime4kIssues.any { it.reason == EffectInteractionReason.HEAVY_ANIME4K_ON_MOBILE })
        assertTrue(anime4kIssues.any { it.reason == EffectInteractionReason.UPSCALER_WITH_INTERPOLATION_HIGH_LOAD })
    }

    @Test
    fun gpuNextSharpness_antiRingingRedundancy_andMobileAmbient_areDetected() {
        val issues =
            VideoEffectInteractionValidator.analyze(
                anime4kType = Anime4kPreset.MODE_A.rawId,
                anime4kMode = GpuProfile.HIGH.rawId,
                krigBilateralEnabled = true,
                casSharpenEnabled = false,
                interpolationEngine = InterpolationEngine.OFF,
                mpvHighQualityScaling = false,
                debandingEnabled = false,
                sharpnessVal = 15,
                useGpuNext = true,
                isMobile = true,
                mpvAntiRinging = true,
                ambientModeEnabled = true,
            )
        assertTrue(issues.any { it.reason == EffectInteractionReason.SHARPEN_IGNORED_ON_GPU_NEXT })
        assertTrue(issues.any { it.reason == EffectInteractionReason.ANTIRINGING_REDUNDANT_WITH_SHADERS })
        assertTrue(issues.any { it.reason == EffectInteractionReason.AMBIENT_WITH_HEAVY_UPSCALER_MOBILE })
    }
}
