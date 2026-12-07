package com.pilldev.zenith.feature.player.player

import com.pilldev.zenith.domain.model.InterpolationAvailability
import com.pilldev.zenith.domain.model.ShaderAvailability
import com.pilldev.zenith.feature.player.player.mpv.MpvLogEntry
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

public enum class PlaybackState {
    IDLE,
    BUFFERING,
    READY,
    ENDED,
}

public data class TrackInfo(
    val index: Int,
    val name: String,
    val language: String? = null,
    val isSelected: Boolean = false,
)

public data class PlaybackStats(
    val videoCodec: String = "",
    val audioCodec: String = "",
    val resolution: String = "",
    val fps: Double = 0.0,
    val droppedFrames: Long = 0L,
    val hwdecCurrent: String = "",
    val videoBitrateKbps: Long = 0L,
    val vo: String = "",
    val activeShaders: List<String> = emptyList(),
)

public interface ZenithPlayer {
    public val currentPosition: StateFlow<Long>
    public val duration: StateFlow<Long>
    public val isPlaying: StateFlow<Boolean>
    public val isBuffering: StateFlow<Boolean>
    public val playbackSpeed: StateFlow<Float>
    public val playbackState: StateFlow<PlaybackState>
    public val audioTracks: StateFlow<List<TrackInfo>>
    public val subtitleTracks: StateFlow<List<TrackInfo>>
    public val subtitleScale: StateFlow<Float>
    public val subtitleDelay: StateFlow<Double>
    public val volume: StateFlow<Int> get() = kotlinx.coroutines.flow.MutableStateFlow(100)

    public val availableShaders: List<String>
    public val activeShaders: StateFlow<List<String>>
    public val isAnime4KBlocked: StateFlow<Boolean>
    public val shaderConflict: StateFlow<ShaderAvailability?> get() = MutableStateFlow(null)
    public val interpolationConflict: StateFlow<InterpolationAvailability?> get() = MutableStateFlow(null)
    public val isSoftwareRenderTier: StateFlow<Boolean> get() = MutableStateFlow(false)
    public val ambientColors: StateFlow<List<androidx.compose.ui.graphics.Color>>
    public val ambientImage: StateFlow<androidx.compose.ui.graphics.ImageBitmap?>
        get() = kotlinx.coroutines.flow.MutableStateFlow(null)
    public val playbackStats: StateFlow<PlaybackStats>
    public val videoSize: StateFlow<Pair<Int, Int>> get() = MutableStateFlow(0 to 0)
    public val playbackError: StateFlow<String?> get() = MutableStateFlow(null)
    public val recentLogs: StateFlow<ImmutableList<MpvLogEntry>> get() = MutableStateFlow(persistentListOf())

    public fun clearPlaybackError() {}

    public fun stop() {}

    public fun setAmbientColors(colors: List<androidx.compose.ui.graphics.Color>) {}

    public fun play()

    public fun pause()

    public fun seekTo(positionMs: Long)

    public fun setPlaybackSpeed(speed: Float)

    public fun setVolume(volume: Int) {}

    public fun selectAudioTrack(index: Int)

    public fun selectSubtitleTrack(index: Int)

    public fun setSubtitleScale(scale: Float)

    public fun setSubtitleDelay(delaySeconds: Double)

    public fun setPreferredSubtitleLanguage(language: String) {}

    public fun addExternalSubtitleTrack(
        url: String,
        title: String,
    )

    public fun setMediaUrl(
        url: String,
        headers: Map<String, String>,
        startPositionMs: Long = 0L,
    )

    public fun setControlsVisible(visible: Boolean)

    public fun selectShaders(shaderNames: List<String>)

    public fun updateShaderOptions(
        anime4kStrength: Float,
        hdrExposure: Float,
        hdrContrast: Float,
    )

    public fun updateColorSettings(
        brightness: Int,
        saturation: Int,
        contrast: Int,
        gamma: Int,
        hue: Int,
        sharpness: Int,
    )

    public fun updateDebanding(enabled: Boolean) {
        updateDebanding(enabled, "medium")
    }

    public fun updateDebanding(
        enabled: Boolean,
        preset: String,
    )

    public fun updateToneMapping(algorithm: String)

    public fun toggleNativeStats()

    public fun updateDecoder(decoderType: String)

    public fun updateAnime4kPreset(
        type: String,
        mode: String,
    )

    public fun updateMpvHighQualityScaling(enabled: Boolean)

    public fun updateInterpolation(
        engine: com.pilldev.zenith.domain.model.InterpolationEngine,
        mpvConfig: com.pilldev.zenith.domain.model.MpvTemporalConfig = com.pilldev.zenith.domain.model
            .MpvTemporalConfig(),
        mvToolsConfig: com.pilldev.zenith.domain.model.MvToolsConfig = com.pilldev.zenith.domain.model
            .MvToolsConfig(),
        rifeConfig: com.pilldev.zenith.domain.model.RifeConfig = com.pilldev.zenith.domain.model
            .RifeConfig(),
    )

    public fun updateMpvAntiRinging(enabled: Boolean)

    public fun updateRenderBackend(
        useGpuNext: Boolean,
        useVulkan: Boolean,
    )

    public fun updateVolumeNormalization(enabled: Boolean)

    public fun updateAnime4kPostFilters(
        darken: Boolean,
        thin: Boolean,
        deblur: Boolean,
    )

    public fun setAspectRatio(mode: com.pilldev.zenith.feature.player.model.AspectRatioMode)

    public fun command(vararg args: String): Boolean = false

    public fun release()
}
