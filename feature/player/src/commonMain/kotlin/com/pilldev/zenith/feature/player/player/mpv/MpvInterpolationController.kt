package com.pilldev.zenith.feature.player.player.mpv

import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.model.InterpolationEngine
import com.pilldev.zenith.domain.model.MpvTemporalConfig
import com.pilldev.zenith.domain.model.MvToolsConfig
import com.pilldev.zenith.domain.model.RifeConfig
import com.pilldev.zenith.domain.model.RifeModel
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.feature.player.player.mpv.vpy.VpyScriptGenerator

internal class MpvInterpolationController(
    private val platform: MpvPlatform,
    private val playerSettings: PlayerSettingsRepository?,
    private val setProperties: (List<Pair<String, String>>) -> Unit,
    private val updateDecoder: (String) -> Unit,
) {
    @Volatile
    private var pendingOptions: List<Pair<String, String>>? = null
    private var lastTemporalConfig: MpvTemporalConfig = MpvTemporalConfig()

    fun replay(engine: MpvEngine) {
        val options = pendingOptions ?: return
        applyOptionsToEngine(engine, options, lastTemporalConfig)
    }

    fun applyInterpolation(
        engine: InterpolationEngine,
        mpvConfig: MpvTemporalConfig,
        mvToolsConfig: MvToolsConfig,
        rifeConfig: RifeConfig,
        currentEngine: MpvEngine?,
    ) {
        lastTemporalConfig = mpvConfig
        when (engine) {
            InterpolationEngine.OFF -> {
                val options = MpvOptions.interpolation(InterpolationEngine.OFF)
                pendingOptions = options
                setProperties(options)
            }
            InterpolationEngine.MPV_TEMPORAL -> {
                val options = MpvOptions.interpolation(InterpolationEngine.MPV_TEMPORAL, mpvConfig)
                pendingOptions = options
                setProperties(options)
            }
            InterpolationEngine.MOTION_OPTICAL_FLOW,
            InterpolationEngine.AI_RIFE -> {
                if (platform.isMobile) {
                    val fallback = MpvOptions.interpolation(InterpolationEngine.MPV_TEMPORAL, mpvConfig)
                    pendingOptions = fallback
                    setProperties(fallback)
                    playerSettings?.setInterpolationEngine(InterpolationEngine.MPV_TEMPORAL)
                    return
                }
                val scriptContent =
                    if (engine == InterpolationEngine.MOTION_OPTICAL_FLOW) {
                        VpyScriptGenerator.generateMvToolsScript(mvToolsConfig)
                    } else if (rifeConfig.model == RifeModel.CUSTOM_VPY && !rifeConfig.customVpyPath.isNullOrBlank()) {
                        null
                    } else {
                        VpyScriptGenerator.generateRifeScript(rifeConfig)
                    }
                val scriptPath =
                    if (engine == InterpolationEngine.AI_RIFE &&
                        rifeConfig.model == RifeModel.CUSTOM_VPY &&
                        !rifeConfig.customVpyPath.isNullOrBlank()
                    ) {
                        rifeConfig.customVpyPath
                    } else if (scriptContent != null) {
                        try {
                            VpyScriptGenerator
                                .writeScriptToDisk(
                                    scriptContent = scriptContent,
                                    fileName = if (engine == InterpolationEngine.MOTION_OPTICAL_FLOW) "zenith_mvtools.vpy" else "zenith_rife.vpy",
                                ).toString()
                        } catch (e: Exception) {
                            Logger.withTag("MpvInterpolation").w(e) { "Failed to write VapourSynth script to disk" }
                            null
                        }
                    } else {
                        null
                    }

                val options = MpvOptions.interpolation(engine, mpvConfig, scriptPath)
                pendingOptions = options
                if (currentEngine != null) {
                    applyOptionsToEngine(currentEngine, options, mpvConfig)
                }
            }
        }
    }

    private fun applyOptionsToEngine(
        engine: MpvEngine,
        options: List<Pair<String, String>>,
        mpvConfig: MpvTemporalConfig,
    ) {
        var success = true
        options.forEach { (name, value) ->
            val ok = engine.setProperty(name, value).isRight()
            if (name == "vf" && value.isNotEmpty() && !ok) {
                success = false
            }
        }
        if (!success) {
            Logger.withTag("MpvInterpolation").w { "Failed to set VapourSynth filter, falling back to MPV_TEMPORAL" }
            val fallback = MpvOptions.interpolation(InterpolationEngine.MPV_TEMPORAL, mpvConfig)
            pendingOptions = fallback
            setProperties(fallback)
            playerSettings?.setInterpolationEngine(InterpolationEngine.MPV_TEMPORAL)
        }
    }
}
