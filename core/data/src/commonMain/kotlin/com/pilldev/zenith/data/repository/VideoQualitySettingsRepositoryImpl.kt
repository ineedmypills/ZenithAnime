package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.preferences.PreferencesStore
import com.pilldev.zenith.data.preferences.mapState
import com.pilldev.zenith.domain.model.InterpolationEngine
import com.pilldev.zenith.domain.model.MpvTemporalConfig
import com.pilldev.zenith.domain.model.MvToolsConfig
import com.pilldev.zenith.domain.model.RifeConfig
import com.pilldev.zenith.domain.model.VapourSynthEnvironmentProber
import com.pilldev.zenith.domain.model.VapourSynthStatus
import com.pilldev.zenith.domain.model.VideoQualityPreferences
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.VideoQualitySettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

public class VideoQualitySettingsRepositoryImpl(
    private val store: PreferencesStore,
    private val vapourSynthProber: VapourSynthEnvironmentProber?,
    private val applicationScope: CoroutineScope,
    private val appDispatchers: AppDispatchers,
) : VideoQualitySettingsRepository {
    override val videoQualityPreferences: StateFlow<VideoQualityPreferences> = store.preferences.mapState { it.videoQuality }
    override val decoderType: StateFlow<String> = store.preferences.mapState { it.videoQuality.decoderType }
    override val defaultShaders: StateFlow<Set<String>> = store.preferences.mapState { it.videoQuality.defaultShaders }
    override val anime4kType: StateFlow<String> = store.preferences.mapState { it.videoQuality.anime4kType }
    override val anime4kMode: StateFlow<String> = store.preferences.mapState { it.videoQuality.anime4kMode }
    override val anime4kStrength: StateFlow<Float> = store.preferences.mapState { it.videoQuality.anime4kStrength }
    override val anime4kDarken: StateFlow<Boolean> = store.preferences.mapState { it.videoQuality.anime4kDarken }
    override val anime4kThin: StateFlow<Boolean> = store.preferences.mapState { it.videoQuality.anime4kThin }
    override val anime4kDeblur: StateFlow<Boolean> = store.preferences.mapState { it.videoQuality.anime4kDeblur }
    override val debandingEnabled: StateFlow<Boolean> = store.preferences.mapState { it.videoQuality.debandingEnabled }
    override val mpvHighQualityScaling: StateFlow<Boolean> = store.preferences.mapState { it.videoQuality.mpvHighQualityScaling }
    override val mpvAntiRinging: StateFlow<Boolean> = store.preferences.mapState { it.videoQuality.mpvAntiRinging }
    override val useGpuNext: StateFlow<Boolean> = store.preferences.mapState { it.videoQuality.useGpuNext }
    override val useVulkan: StateFlow<Boolean> = store.preferences.mapState { it.videoQuality.useVulkan }
    override val krigBilateralEnabled: StateFlow<Boolean> = store.preferences.mapState { it.videoQuality.krigBilateralEnabled }
    override val casSharpenEnabled: StateFlow<Boolean> = store.preferences.mapState { it.videoQuality.casSharpenEnabled }
    override val hdrExposure: StateFlow<Float> = store.preferences.mapState { it.videoQuality.hdrExposure }
    override val hdrContrast: StateFlow<Float> = store.preferences.mapState { it.videoQuality.hdrContrast }
    override val brightnessVal: StateFlow<Int> = store.preferences.mapState { it.videoQuality.brightnessVal }
    override val saturationVal: StateFlow<Int> = store.preferences.mapState { it.videoQuality.saturationVal }
    override val contrastVal: StateFlow<Int> = store.preferences.mapState { it.videoQuality.contrastVal }
    override val gammaVal: StateFlow<Int> = store.preferences.mapState { it.videoQuality.gammaVal }
    override val hueVal: StateFlow<Int> = store.preferences.mapState { it.videoQuality.hueVal }
    override val sharpnessVal: StateFlow<Int> = store.preferences.mapState { it.videoQuality.sharpnessVal }
    override val colorPreset: StateFlow<String> = store.preferences.mapState { it.videoQuality.colorPreset }
    override val activeInterpolationEngine: StateFlow<InterpolationEngine> = store.preferences.mapState { it.videoQuality.activeInterpolationEngine }
    override val mpvTemporalConfig: StateFlow<MpvTemporalConfig> = store.preferences.mapState { it.videoQuality.mpvTemporalConfig }
    override val mvToolsConfig: StateFlow<MvToolsConfig> = store.preferences.mapState { it.videoQuality.mvToolsConfig }
    override val rifeConfig: StateFlow<RifeConfig> = store.preferences.mapState { it.videoQuality.rifeConfig }

    private val _vapourSynthStatus = MutableStateFlow(VapourSynthStatus())
    override val vapourSynthStatus: StateFlow<VapourSynthStatus> = _vapourSynthStatus.asStateFlow()

    override fun updateVideoQuality(transform: (VideoQualityPreferences) -> VideoQualityPreferences) {
        store.updatePreferences { it.copy(videoQuality = transform(it.videoQuality)) }
    }

    override fun setDecoderType(value: String) = updateVideoQuality { it.copy(decoderType = value) }

    override fun toggleDefaultShader(
        shader: String,
        active: Boolean,
    ) = updateVideoQuality {
        val current = it.defaultShaders.toMutableSet()
        if (active) current.add(shader) else current.remove(shader)
        it.copy(defaultShaders = current)
    }

    override fun setAnime4kType(value: String) = updateVideoQuality { it.copy(anime4kType = value) }

    override fun setAnime4kMode(value: String) = updateVideoQuality { it.copy(anime4kMode = value) }

    override fun setAnime4kStrength(strength: Float) = updateVideoQuality { it.copy(anime4kStrength = strength) }

    override fun setAnime4kDarken(value: Boolean) = updateVideoQuality { it.copy(anime4kDarken = value) }

    override fun setAnime4kThin(value: Boolean) = updateVideoQuality { it.copy(anime4kThin = value) }

    override fun setAnime4kDeblur(value: Boolean) = updateVideoQuality { it.copy(anime4kDeblur = value) }

    override fun setDebandingEnabled(value: Boolean) = updateVideoQuality { it.copy(debandingEnabled = value) }

    override fun setMpvHighQualityScaling(value: Boolean) = updateVideoQuality { it.copy(mpvHighQualityScaling = value) }

    override fun setMpvAntiRinging(value: Boolean) = updateVideoQuality { it.copy(mpvAntiRinging = value) }

    override fun setUseGpuNext(value: Boolean) = updateVideoQuality { it.copy(useGpuNext = value) }

    override fun setUseVulkan(value: Boolean) = updateVideoQuality { it.copy(useVulkan = value) }

    override fun setKrigBilateralEnabled(value: Boolean) = updateVideoQuality { it.copy(krigBilateralEnabled = value) }

    override fun setCasSharpenEnabled(value: Boolean) = updateVideoQuality { it.copy(casSharpenEnabled = value) }

    override fun setHdrExposure(exposure: Float) = updateVideoQuality { it.copy(hdrExposure = exposure) }

    override fun setHdrContrast(contrast: Float) = updateVideoQuality { it.copy(hdrContrast = contrast) }

    override fun setBrightnessVal(value: Int) = updateVideoQuality { it.copy(brightnessVal = value) }

    override fun setSaturationVal(value: Int) = updateVideoQuality { it.copy(saturationVal = value) }

    override fun setContrastVal(value: Int) = updateVideoQuality { it.copy(contrastVal = value) }

    override fun setGammaVal(value: Int) = updateVideoQuality { it.copy(gammaVal = value) }

    override fun setHueVal(value: Int) = updateVideoQuality { it.copy(hueVal = value) }

    override fun setSharpnessVal(value: Int) = updateVideoQuality { it.copy(sharpnessVal = value) }

    override fun setColorPreset(value: String) = updateVideoQuality { it.copy(colorPreset = value) }

    override fun setInterpolationEngine(engine: InterpolationEngine) = updateVideoQuality { it.copy(activeInterpolationEngine = engine) }

    override fun setMpvTemporalConfig(config: MpvTemporalConfig) = updateVideoQuality { it.copy(mpvTemporalConfig = config) }

    override fun setMvToolsConfig(config: MvToolsConfig) = updateVideoQuality { it.copy(mvToolsConfig = config) }

    override fun setRifeConfig(config: RifeConfig) = updateVideoQuality { it.copy(rifeConfig = config) }

    override fun checkVapourSynthEnvironment() {
        val prober = vapourSynthProber ?: return
        applicationScope.launch(appDispatchers.io) {
            val status = prober.probe(rifeConfig.value.customPluginsPath)
            _vapourSynthStatus.value = status
        }
    }
}
