package com.pilldev.zenith.feature.player.player.mpv

import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.feature.player.player.VideoEnhancerPipelineBuilder

internal class MpvVideoEnhancer(
    private val platform: MpvPlatform,
    private val playerSettings: PlayerSettingsRepository?,
    private val pipeline: MpvShaderPipeline,
) {
    private var presetType: String = playerSettings?.anime4kType?.value ?: "Выкл"
    private var presetMode: String = playerSettings?.anime4kMode?.value ?: "Легко"
    private var darken: Boolean = playerSettings?.anime4kDarken?.value ?: false
    private var thin: Boolean = playerSettings?.anime4kThin?.value ?: false
    private var deblur: Boolean = playerSettings?.anime4kDeblur?.value ?: false
    private var strength: Float = playerSettings?.anime4kStrength?.value ?: 1.5f
    private var thermalThrottled: Boolean = false
    private var videoWidth: Int = 0
    private var videoHeight: Int = 0
    private var activeVo: String? = null

    fun onVo(
        engine: MpvEngine?,
        vo: String,
        fileLoaded: Boolean,
    ) {
        if (vo == activeVo) return
        activeVo = vo
        if (fileLoaded && engine != null) reapply(engine)
    }

    fun onWidth(
        engine: MpvEngine?,
        width: Int,
        fileLoaded: Boolean,
    ) {
        if (width == videoWidth) return
        videoWidth = width
        if (fileLoaded && engine != null) reapply(engine)
    }

    fun onHeight(
        engine: MpvEngine?,
        height: Int,
        fileLoaded: Boolean,
    ) {
        if (height == videoHeight) return
        videoHeight = height
        if (fileLoaded && engine != null) reapply(engine)
    }

    fun onStartFile() {
        videoWidth = 0
        videoHeight = 0
    }

    fun reset() {
        pipeline.reset()
    }

    fun applyCustomShaders(
        engine: MpvEngine,
        shaderNames: List<String>,
    ) {
        pipeline.apply(engine, shaderNames, strength, videoWidth, videoHeight)
    }

    fun updateStrength(
        engine: MpvEngine?,
        strength: Float,
        fileLoaded: Boolean,
    ) {
        this.strength = strength
        if (fileLoaded && engine != null) reapply(engine)
    }

    fun updatePreset(
        engine: MpvEngine?,
        type: String,
        mode: String,
        fileLoaded: Boolean,
    ) {
        presetType = type
        presetMode = mode
        if (fileLoaded && engine != null) reapply(engine)
    }

    fun updatePostFilters(
        engine: MpvEngine?,
        darken: Boolean,
        thin: Boolean,
        deblur: Boolean,
        fileLoaded: Boolean,
    ) {
        this.darken = darken
        this.thin = thin
        this.deblur = deblur
        if (fileLoaded && engine != null) reapply(engine)
    }

    fun updateThermalThrottling(
        engine: MpvEngine?,
        throttled: Boolean,
        fileLoaded: Boolean,
    ) {
        if (thermalThrottled == throttled) return
        thermalThrottled = throttled
        if (fileLoaded && engine != null) reapply(engine)
    }

    fun reapply(engine: MpvEngine) {
        val is4k =
            videoWidth >= 3840 ||
                videoHeight >= 2160 ||
                (videoWidth > 0 && videoHeight > 0 && videoWidth.toLong() * videoHeight >= 3840L * 2160L)
        val effectiveMode = if (thermalThrottled) "Энергосбережение" else presetMode
        // Build the requested shader chain without silently erasing it on mediacodec,
        // so MpvShaderPipeline can run the strict compatibility check and telegraph the exact conflict.
        val shaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = presetType,
                presetMode = effectiveMode,
                isMobilePlatform = platform.isMobile,
                is4kVideo = is4k,
                krigBilateral = !thermalThrottled && (playerSettings?.krigBilateralEnabled?.value ?: false),
                darken = !thermalThrottled && darken,
                thin = !thermalThrottled && thin,
                deblur = !thermalThrottled && deblur,
                casSharpen = playerSettings?.casSharpenEnabled?.value ?: false,
                isDirectMediaCodec = false,
                anamorphicStretch = false,
            )
        val anamorphicKey =
            if (shaders.contains("Anamorphic_Edge_Stretch")) {
                "${playerSettings?.anamorphicCrop?.value}|${playerSettings?.anamorphicSafeZone?.value}|${playerSettings?.anamorphicExponent?.value}"
            } else {
                ""
            }
        pipeline.apply(engine, shaders, strength, videoWidth, videoHeight, anamorphicKey, activeVo)
    }
}
