package com.pilldev.zenith.domain.model

import kotlinx.serialization.Serializable

@Serializable
public enum class InterpolationEngine(
    public val rawId: String,
) {
    OFF("off"),
    MPV_TEMPORAL("mpv_temporal"),
    MOTION_OPTICAL_FLOW("mvtools"),
    AI_RIFE("rife");

    public companion object {
        public fun fromRawId(rawId: String): InterpolationEngine = entries.find { it.rawId == rawId } ?: OFF
    }
}

@Serializable
public enum class MpvTemporalTscale(
    public val rawId: String,
) {
    OVERSAMPLE("oversample"),
    SPHINX("sphinx"),
    MITCHELL("mitchell"),
    CATMULL_ROM("catmull_rom"),
    LINEAR("linear");

    public companion object {
        public fun fromRawId(rawId: String): MpvTemporalTscale = entries.find { it.rawId == rawId } ?: OVERSAMPLE
    }
}

@Serializable
public data class MpvTemporalConfig(
    val tscale: MpvTemporalTscale = MpvTemporalTscale.OVERSAMPLE,
    val tscaleClamp: Boolean = true,
    val tscaleAntiring: Float = 0.0f,
)

@Serializable
public enum class MvToolsPreset(
    public val rawId: String,
) {
    BALANCED("balanced"),
    ANIME_SMOOTH("anime_smooth"),
    MAX_SMOOTH("max_smooth");

    public companion object {
        public fun fromRawId(rawId: String): MvToolsPreset = entries.find { it.rawId == rawId } ?: BALANCED
    }
}

@Serializable
public enum class InterpolationTargetFps(
    public val rawId: String,
) {
    FPS_2X("fps_2x"),
    FPS_60("fps_60");

    public companion object {
        public fun fromRawId(rawId: String): InterpolationTargetFps = entries.find { it.rawId == rawId } ?: FPS_2X
    }
}

@Serializable
public data class MvToolsConfig(
    val preset: MvToolsPreset = MvToolsPreset.BALANCED,
    val targetFps: InterpolationTargetFps = InterpolationTargetFps.FPS_2X,
    val sceneChangeThreshold: Int = 400,
)

@Serializable
public enum class RifeModel(
    public val rawId: String,
) {
    RIFE_ANIME("rife_anime"),
    RIFE_V4_6("rife_v4_6"),
    RIFE_LITE("rife_lite"),
    CUSTOM_VPY("custom_vpy");

    public companion object {
        public fun fromRawId(rawId: String): RifeModel = entries.find { it.rawId == rawId } ?: RIFE_ANIME
    }
}

@Serializable
public data class RifeConfig(
    val model: RifeModel = RifeModel.RIFE_ANIME,
    val targetFps: InterpolationTargetFps = InterpolationTargetFps.FPS_2X,
    val sceneDetect: Boolean = true,
    val scale: Float = 0.5f,
    val customVpyPath: String? = null,
    val customModelPath: String? = null,
    val customPluginsPath: String? = null,
)

public data class VapourSynthStatus(
    val isVapourSynthInstalled: Boolean = false,
    val isRifePluginFound: Boolean = false,
    val isMvToolsFound: Boolean = false,
    val diagnosticMessage: String? = null,
) {
    public val isAvailable: Boolean get() = isVapourSynthInstalled
    public val isRifePluginInstalled: Boolean get() = isRifePluginFound
}

public interface VapourSynthEnvironmentProber {
    public suspend fun probe(customPluginsPath: String? = null): VapourSynthStatus
}

public open class UnavailableVapourSynthEnvironmentProber : VapourSynthEnvironmentProber {
    override suspend fun probe(customPluginsPath: String?): VapourSynthStatus =
        VapourSynthStatus(
            isVapourSynthInstalled = false,
            isRifePluginFound = false,
            isMvToolsFound = false,
            diagnosticMessage = "VapourSynth is not available on this platform",
        )
}
