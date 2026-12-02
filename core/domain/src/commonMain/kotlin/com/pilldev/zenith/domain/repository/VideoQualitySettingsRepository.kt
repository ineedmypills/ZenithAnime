package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.InterpolationEngine
import com.pilldev.zenith.domain.model.MpvTemporalConfig
import com.pilldev.zenith.domain.model.MvToolsConfig
import com.pilldev.zenith.domain.model.RifeConfig
import com.pilldev.zenith.domain.model.VapourSynthStatus
import com.pilldev.zenith.domain.model.VideoQualityPreferences
import kotlinx.coroutines.flow.StateFlow

public interface VideoQualitySettingsRepository {
    public val videoQualityPreferences: StateFlow<VideoQualityPreferences>

    public val decoderType: StateFlow<String>
    public val defaultShaders: StateFlow<Set<String>>
    public val anime4kType: StateFlow<String>
    public val anime4kMode: StateFlow<String>
    public val anime4kStrength: StateFlow<Float>
    public val anime4kDarken: StateFlow<Boolean>
    public val anime4kThin: StateFlow<Boolean>
    public val anime4kDeblur: StateFlow<Boolean>
    public val debandingEnabled: StateFlow<Boolean>
    public val mpvHighQualityScaling: StateFlow<Boolean>
    public val mpvAntiRinging: StateFlow<Boolean>
    public val useGpuNext: StateFlow<Boolean>
    public val useVulkan: StateFlow<Boolean>
    public val krigBilateralEnabled: StateFlow<Boolean>
    public val casSharpenEnabled: StateFlow<Boolean>
    public val hdrExposure: StateFlow<Float>
    public val hdrContrast: StateFlow<Float>
    public val brightnessVal: StateFlow<Int>
    public val saturationVal: StateFlow<Int>
    public val contrastVal: StateFlow<Int>
    public val gammaVal: StateFlow<Int>
    public val hueVal: StateFlow<Int>
    public val sharpnessVal: StateFlow<Int>
    public val colorPreset: StateFlow<String>
    public val activeInterpolationEngine: StateFlow<InterpolationEngine>
    public val mpvTemporalConfig: StateFlow<MpvTemporalConfig>
    public val mvToolsConfig: StateFlow<MvToolsConfig>
    public val rifeConfig: StateFlow<RifeConfig>
    public val vapourSynthStatus: StateFlow<VapourSynthStatus>

    public fun updateVideoQuality(transform: (VideoQualityPreferences) -> VideoQualityPreferences)

    public fun setDecoderType(value: String)

    public fun toggleDefaultShader(
        shader: String,
        active: Boolean
    )

    public fun setAnime4kType(value: String)

    public fun setAnime4kMode(value: String)

    public fun setAnime4kStrength(strength: Float)

    public fun setAnime4kDarken(value: Boolean)

    public fun setAnime4kThin(value: Boolean)

    public fun setAnime4kDeblur(value: Boolean)

    public fun setDebandingEnabled(value: Boolean)

    public fun setMpvHighQualityScaling(value: Boolean)

    public fun setMpvAntiRinging(value: Boolean)

    public fun setUseGpuNext(value: Boolean)

    public fun setUseVulkan(value: Boolean)

    public fun setKrigBilateralEnabled(value: Boolean)

    public fun setCasSharpenEnabled(value: Boolean)

    public fun setHdrExposure(exposure: Float)

    public fun setHdrContrast(contrast: Float)

    public fun setBrightnessVal(value: Int)

    public fun setSaturationVal(value: Int)

    public fun setContrastVal(value: Int)

    public fun setGammaVal(value: Int)

    public fun setHueVal(value: Int)

    public fun setSharpnessVal(value: Int)

    public fun setColorPreset(value: String)

    public fun setInterpolationEngine(engine: InterpolationEngine)

    public fun setMpvTemporalConfig(config: MpvTemporalConfig)

    public fun setMvToolsConfig(config: MvToolsConfig)

    public fun setRifeConfig(config: RifeConfig)

    public fun checkVapourSynthEnvironment()
}
