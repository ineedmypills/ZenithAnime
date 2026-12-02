package com.pilldev.zenith.feature.player.player

import com.pilldev.zenith.feature.player.player.mpv.MpvLogEntry
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

public class FakeZenithPlayer : ZenithPlayer {
    public val mutablePosition: MutableStateFlow<Long> = MutableStateFlow(0L)
    public val mutableDuration: MutableStateFlow<Long> = MutableStateFlow(0L)
    public val mutableIsPlaying: MutableStateFlow<Boolean> = MutableStateFlow(false)
    public val mutableIsBuffering: MutableStateFlow<Boolean> = MutableStateFlow(false)
    public val mutablePlaybackSpeed: MutableStateFlow<Float> = MutableStateFlow(1.0f)
    public val mutablePlaybackState: MutableStateFlow<PlaybackState> = MutableStateFlow(PlaybackState.IDLE)
    public val mutableAudioTracks: MutableStateFlow<List<TrackInfo>> = MutableStateFlow(emptyList())
    public val mutableSubtitleTracks: MutableStateFlow<List<TrackInfo>> = MutableStateFlow(emptyList())
    public val mutableSubtitleScale: MutableStateFlow<Float> = MutableStateFlow(1.0f)
    public val mutableSubtitleDelay: MutableStateFlow<Double> = MutableStateFlow(0.0)
    public val mutableActiveShaders: MutableStateFlow<List<String>> = MutableStateFlow(emptyList())
    public val mutableIsAnime4KBlocked: MutableStateFlow<Boolean> = MutableStateFlow(false)
    public val mutableAmbientColors: MutableStateFlow<List<androidx.compose.ui.graphics.Color>> =
        MutableStateFlow(emptyList())
    public val mutableAmbientImage: MutableStateFlow<androidx.compose.ui.graphics.ImageBitmap?> =
        MutableStateFlow(null)
    public val mutablePlaybackStats: MutableStateFlow<PlaybackStats> = MutableStateFlow(PlaybackStats())
    public val mutableVideoSize: MutableStateFlow<Pair<Int, Int>> = MutableStateFlow(0 to 0)
    public val mutablePlaybackError: MutableStateFlow<String?> = MutableStateFlow(null)
    public val mutableRecentLogs: MutableStateFlow<ImmutableList<MpvLogEntry>> = MutableStateFlow(persistentListOf())

    override val currentPosition: StateFlow<Long> = mutablePosition
    override val duration: StateFlow<Long> = mutableDuration
    override val isPlaying: StateFlow<Boolean> = mutableIsPlaying
    override val isBuffering: StateFlow<Boolean> = mutableIsBuffering
    override val playbackSpeed: StateFlow<Float> = mutablePlaybackSpeed
    override val playbackState: StateFlow<PlaybackState> = mutablePlaybackState
    override val audioTracks: StateFlow<List<TrackInfo>> = mutableAudioTracks
    override val subtitleTracks: StateFlow<List<TrackInfo>> = mutableSubtitleTracks
    override val subtitleScale: StateFlow<Float> = mutableSubtitleScale
    override val subtitleDelay: StateFlow<Double> = mutableSubtitleDelay
    override val availableShaders: List<String> = emptyList()
    override val activeShaders: StateFlow<List<String>> = mutableActiveShaders
    override val isAnime4KBlocked: StateFlow<Boolean> = mutableIsAnime4KBlocked
    override val ambientColors: StateFlow<List<androidx.compose.ui.graphics.Color>> = mutableAmbientColors
    override val ambientImage: StateFlow<androidx.compose.ui.graphics.ImageBitmap?> = mutableAmbientImage
    override val playbackStats: StateFlow<PlaybackStats> = mutablePlaybackStats
    override val videoSize: StateFlow<Pair<Int, Int>> = mutableVideoSize
    override val playbackError: StateFlow<String?> = mutablePlaybackError
    override val recentLogs: StateFlow<ImmutableList<MpvLogEntry>> = mutableRecentLogs

    public var stopCount: Int = 0
        private set

    override fun clearPlaybackError() {
        mutablePlaybackError.value = null
    }

    override fun stop() {
        stopCount++
        mutableIsPlaying.value = false
        mutableIsBuffering.value = false
        mutablePosition.value = 0L
        mutableDuration.value = 0L
        mutablePlaybackError.value = null
        mutablePlaybackState.value = PlaybackState.IDLE
    }

    override fun setAmbientColors(colors: List<androidx.compose.ui.graphics.Color>) {
        mutableAmbientColors.value = colors
    }

    public var lastLoadedMediaUrl: String? = null
    public var lastHeaders: Map<String, String>? = null

    override fun play() {
        mutableIsPlaying.value = true
    }

    override fun pause() {
        mutableIsPlaying.value = false
    }

    override fun seekTo(positionMs: Long) {
        mutablePosition.value = positionMs
    }

    override fun setPlaybackSpeed(speed: Float) {
        mutablePlaybackSpeed.value = speed
    }

    override fun selectAudioTrack(index: Int) {}

    override fun selectSubtitleTrack(index: Int) {}

    override fun setSubtitleScale(scale: Float) {
        mutableSubtitleScale.value = scale
    }

    override fun setSubtitleDelay(delaySeconds: Double) {
        mutableSubtitleDelay.value = delaySeconds
    }

    override fun addExternalSubtitleTrack(
        url: String,
        title: String
    ) {}

    override fun setMediaUrl(
        url: String,
        headers: Map<String, String>,
        startPositionMs: Long
    ) {
        lastLoadedMediaUrl = url
        lastHeaders = headers
        mutablePosition.value = startPositionMs
    }

    override fun setControlsVisible(visible: Boolean) {}

    override fun selectShaders(shaderNames: List<String>) {
        mutableActiveShaders.value = shaderNames
    }

    override fun updateShaderOptions(
        anime4kStrength: Float,
        hdrExposure: Float,
        hdrContrast: Float
    ) {}

    override fun updateColorSettings(
        brightness: Int,
        saturation: Int,
        contrast: Int,
        gamma: Int,
        hue: Int,
        sharpness: Int,
    ) {}

    override fun updateDebanding(
        enabled: Boolean,
        preset: String,
    ) {}

    override fun updateToneMapping(algorithm: String) {}

    override fun toggleNativeStats() {}

    override fun updateDecoder(decoderType: String) {}

    override fun updateAnime4kPreset(
        type: String,
        mode: String
    ) {}

    public var lastPostFilters: Triple<Boolean, Boolean, Boolean>? = null
    public var lastHqScaling: Boolean? = null

    override fun updateMpvHighQualityScaling(enabled: Boolean) {
        lastHqScaling = enabled
    }

    public var lastInterpolationEngine: com.pilldev.zenith.domain.model.InterpolationEngine? = null
    public var lastMpvTemporalConfig: com.pilldev.zenith.domain.model.MpvTemporalConfig? = null
    public var lastMvToolsConfig: com.pilldev.zenith.domain.model.MvToolsConfig? = null
    public var lastRifeConfig: com.pilldev.zenith.domain.model.RifeConfig? = null

    override fun updateInterpolation(
        engine: com.pilldev.zenith.domain.model.InterpolationEngine,
        mpvConfig: com.pilldev.zenith.domain.model.MpvTemporalConfig,
        mvToolsConfig: com.pilldev.zenith.domain.model.MvToolsConfig,
        rifeConfig: com.pilldev.zenith.domain.model.RifeConfig,
    ) {
        lastInterpolationEngine = engine
        lastMpvTemporalConfig = mpvConfig
        lastMvToolsConfig = mvToolsConfig
        lastRifeConfig = rifeConfig
    }

    override fun updateMpvAntiRinging(enabled: Boolean) {}

    override fun updateRenderBackend(
        useGpuNext: Boolean,
        useVulkan: Boolean,
    ) {}

    override fun updateVolumeNormalization(enabled: Boolean) {}

    override fun updateAnime4kPostFilters(
        darken: Boolean,
        thin: Boolean,
        deblur: Boolean,
    ) {
        lastPostFilters = Triple(darken, thin, deblur)
    }

    override fun setAspectRatio(mode: com.pilldev.zenith.feature.player.model.AspectRatioMode) {}

    public var lastCommand: List<String>? = null

    override fun command(vararg args: String): Boolean {
        lastCommand = args.toList()
        return true
    }

    override fun release() {}
}
