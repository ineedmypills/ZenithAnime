package com.pilldev.zenith.feature.player.player.mpv

import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.model.InterpolationAvailability
import com.pilldev.zenith.domain.model.InterpolationAvailabilityValidator
import com.pilldev.zenith.domain.model.InterpolationEngine
import com.pilldev.zenith.domain.model.InterpolationUnavailabilityReason
import com.pilldev.zenith.domain.model.MpvTemporalConfig
import com.pilldev.zenith.domain.model.MvToolsConfig
import com.pilldev.zenith.domain.model.RifeConfig
import com.pilldev.zenith.domain.model.RifeModel
import com.pilldev.zenith.domain.model.VapourSynthStatus
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.feature.player.player.mpv.vpy.VpyScriptGenerator

internal class MpvInterpolationController(
    private val platform: MpvPlatform,
    private val playerSettings: PlayerSettingsRepository?,
    private val setProperties: (List<Pair<String, String>>) -> Unit,
    private val updateDecoder: (String) -> Unit,
    private val onConflictChanged: (InterpolationAvailability?) -> Unit = {},
) {
    @Volatile
    private var pendingOptions: List<Pair<String, String>>? = null
    private var lastEngine: InterpolationEngine = playerSettings?.activeInterpolationEngine?.value ?: InterpolationEngine.OFF
    private var lastTemporalConfig: MpvTemporalConfig = playerSettings?.mpvTemporalConfig?.value ?: MpvTemporalConfig()
    private var lastMvToolsConfig: MvToolsConfig = playerSettings?.mvToolsConfig?.value ?: MvToolsConfig()
    private var lastRifeConfig: RifeConfig = playerSettings?.rifeConfig?.value ?: RifeConfig()
    private var activeVo: String? = null

    fun onVo(
        vo: String,
        currentEngine: MpvEngine?,
    ) {
        if (vo == activeVo) return
        activeVo = vo
        reapply(currentEngine)
    }

    fun reapply(currentEngine: MpvEngine?) {
        applyInterpolation(
            engine = lastEngine,
            mpvConfig = lastTemporalConfig,
            mvToolsConfig = lastMvToolsConfig,
            rifeConfig = lastRifeConfig,
            currentEngine = currentEngine,
        )
    }

    fun replay(engine: MpvEngine) {
        val options = pendingOptions ?: return
        applyOptionsToEngine(engine, options, lastEngine)
    }

    fun applyInterpolation(
        engine: InterpolationEngine,
        mpvConfig: MpvTemporalConfig,
        mvToolsConfig: MvToolsConfig,
        rifeConfig: RifeConfig,
        currentEngine: MpvEngine?,
    ) {
        lastEngine = engine
        lastTemporalConfig = mpvConfig
        lastMvToolsConfig = mvToolsConfig
        lastRifeConfig = rifeConfig

        val decoderType = playerSettings?.decoderType?.value ?: if (platform.isMobile) "mediacodec-copy" else "auto-copy"
        val vsStatus = playerSettings?.vapourSynthStatus?.value ?: VapourSynthStatus()

        val availability =
            InterpolationAvailabilityValidator.checkEngine(
                engine = engine,
                decoderType = decoderType,
                isMobile = platform.isMobile,
                vsStatus = vsStatus,
                isVulkanHardwareSupported = platform.isVulkanHardwareSupported,
                isSoftwareRenderTier = platform.isSoftwareRenderTier,
                activeVo = activeVo,
                rifeModel = rifeConfig.model,
                rifeCustomVpyPath = rifeConfig.customVpyPath,
            )

        if (!availability.isAvailable) {
            Logger.withTag("MpvInterpolation").w {
                "Blocking interpolation engine $engine due to conflict: ${availability.reason}"
            }
            val offOptions = MpvOptions.interpolation(InterpolationEngine.OFF)
            pendingOptions = offOptions
            setProperties(offOptions)
            onConflictChanged(availability)
            return
        }

        onConflictChanged(null)

        when (engine) {
            InterpolationEngine.OFF -> {
                val options = MpvOptions.interpolation(InterpolationEngine.OFF)
                pendingOptions = options
                setProperties(options)
            }
            InterpolationEngine.MPV_TEMPORAL -> {
                val options = MpvOptions.interpolation(InterpolationEngine.MPV_TEMPORAL, mpvConfig)
                pendingOptions = options
                if (currentEngine != null) {
                    applyOptionsToEngine(currentEngine, options, engine)
                } else {
                    setProperties(options)
                }
            }
            InterpolationEngine.MOTION_OPTICAL_FLOW,
            InterpolationEngine.AI_RIFE -> {
                val scriptContent =
                    if (engine == InterpolationEngine.MOTION_OPTICAL_FLOW) {
                        VpyScriptGenerator.generateMvToolsScript(mvToolsConfig)
                    } else {
                        VpyScriptGenerator.generateRifeScript(rifeConfig)
                    }
                val scriptPath =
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

                if (scriptPath.isNullOrBlank()) {
                    val offOptions = MpvOptions.interpolation(InterpolationEngine.OFF)
                    pendingOptions = offOptions
                    setProperties(offOptions)
                    onConflictChanged(
                        InterpolationAvailability.unavailable(
                            InterpolationUnavailabilityReason.VPY_SCRIPT_WRITE_FAILED,
                        ),
                    )
                    return
                }

                val options = MpvOptions.interpolation(engine, mpvConfig, scriptPath)
                pendingOptions = options
                if (currentEngine != null) {
                    applyOptionsToEngine(currentEngine, options, engine)
                }
            }
        }
    }

    private fun applyOptionsToEngine(
        engine: MpvEngine,
        options: List<Pair<String, String>>,
        requestedEngine: InterpolationEngine,
    ) {
        var success = true
        options.forEach { (name, value) ->
            val ok = engine.setProperty(name, value).isRight()
            val isCriticalProperty =
                (name == "vf" && value.isNotEmpty()) ||
                    (requestedEngine == InterpolationEngine.MPV_TEMPORAL && (name == "interpolation" || name == "video-sync"))
            if (isCriticalProperty && !ok) {
                success = false
            }
        }
        if (!success) {
            Logger.withTag("MpvInterpolation").w { "Failed to apply interpolation options for $requestedEngine" }
            val offOptions = MpvOptions.interpolation(InterpolationEngine.OFF)
            pendingOptions = offOptions
            setProperties(offOptions)
            onConflictChanged(
                InterpolationAvailability.unavailable(
                    InterpolationUnavailabilityReason.MPV_APPLY_FAILED,
                ),
            )
        }
    }
}
