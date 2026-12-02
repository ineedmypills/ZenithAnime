package com.pilldev.zenith.feature.player.player.mpv

import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.feature.player.model.AspectRatioMode
import com.pilldev.zenith.feature.player.model.VideoOptionsPersistence

/**
 * Tracks live mpv session properties so they can be applied immediately to an attached [MpvEngine]
 * and replayed seamlessly across cold-start attachment or renderer hot-swaps.
 */
internal class MpvSessionState(
    playerSettings: PlayerSettingsRepository?,
) {
    private var debanding: Boolean = playerSettings?.debandingEnabled?.value ?: false
    private var debandPreset: String =
        VideoOptionsPersistence.readDebandPreset(playerSettings?.defaultShaders?.value.orEmpty())
    private var toneMappingAlgorithm: String =
        VideoOptionsPersistence.readToneMappingAlgorithm(playerSettings?.defaultShaders?.value.orEmpty())
    private var preferredSlang: String =
        (playerSettings?.preferredSubtitleLanguage?.value ?: "").let { if (it == "all") "" else it }
    private var highQualityScaling: Boolean? = playerSettings?.mpvHighQualityScaling?.value
    private var antiRinging: Boolean? = playerSettings?.mpvAntiRinging?.value
    private var volumeNormalization: Boolean? = playerSettings?.volumeNormalization?.value
    private var hdrProperties: List<Pair<String, String>>? = null
    private var colorProperties: List<Pair<String, String>>? = null
    private var aspectMode: AspectRatioMode = AspectRatioMode.FIT

    fun replay(
        target: MpvEngine,
        speed: Float,
        subtitleScale: Float,
        subtitleDelay: Double,
    ) {
        MpvOptions.replayState(
            target = target,
            speed = speed,
            subtitleScale = subtitleScale,
            subtitleDelay = subtitleDelay,
            panscan = panscan(aspectMode),
            debanding = debanding,
            debandPreset = debandPreset,
            toneMappingAlgorithm = toneMappingAlgorithm,
            colorProperties = colorProperties,
            slang = preferredSlang,
            highQualityScaling = highQualityScaling,
            antiRinging = antiRinging,
            volumeNormalization = volumeNormalization,
            hdrProperties = hdrProperties,
        )
    }

    fun updateSlang(
        engine: MpvEngine?,
        language: String,
    ) {
        val slang = if (language == "all") "" else language
        preferredSlang = slang
        engine?.setProperty("slang", slang)
    }

    fun updateHdr(
        engine: MpvEngine?,
        hdrExposure: Float,
        hdrContrast: Float,
    ) {
        val props = MpvOptions.hdrParams(hdrExposure = hdrExposure, hdrContrast = hdrContrast)
        hdrProperties = props
        setAll(engine, props)
    }

    fun updateColor(
        engine: MpvEngine?,
        brightness: Int,
        saturation: Int,
        contrast: Int,
        gamma: Int,
        hue: Int,
        sharpness: Int,
        isGpuNext: Boolean,
    ) {
        val props = MpvOptions.color(
            brightness = brightness,
            saturation = saturation,
            contrast = contrast,
            gamma = gamma,
            hue = hue,
            sharpness = sharpness,
            isGpuNext = isGpuNext,
        )
        colorProperties = props
        setAll(engine, props)
    }

    fun updateDebanding(
        engine: MpvEngine?,
        enabled: Boolean,
        preset: String,
    ) {
        debanding = enabled
        debandPreset = preset
        setAll(engine, MpvOptions.deband(enabled, preset))
    }

    fun updateToneMapping(
        engine: MpvEngine?,
        algorithm: String,
    ) {
        toneMappingAlgorithm = algorithm
        setAll(engine, MpvOptions.toneMapping(algorithm))
    }

    fun updateHighQualityScaling(
        engine: MpvEngine?,
        enabled: Boolean,
    ) {
        highQualityScaling = enabled
        setAll(engine, MpvOptions.scaling(enabled))
    }

    fun updateAntiRinging(
        engine: MpvEngine?,
        enabled: Boolean,
    ) {
        antiRinging = enabled
        setAll(engine, MpvOptions.antiRinging(enabled))
    }

    fun updateVolumeNormalization(
        engine: MpvEngine?,
        enabled: Boolean,
    ) {
        volumeNormalization = enabled
        engine?.setProperty("af", if (enabled) MpvOptions.VOLUME_NORMALIZATION_FILTER else "")
    }

    fun updateAspectRatio(
        engine: MpvEngine?,
        mode: AspectRatioMode,
    ) {
        aspectMode = mode
        engine?.setProperty("panscan", panscan(mode))
    }

    private fun panscan(mode: AspectRatioMode): String = if (mode == AspectRatioMode.ZOOM) "1.0" else "0.0"

    companion object {
        fun setAll(
            engine: MpvEngine?,
            properties: List<Pair<String, String>>,
        ) {
            val current = engine ?: return
            properties.forEach { (name, value) -> current.setProperty(name, value) }
        }
    }
}
