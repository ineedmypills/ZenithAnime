package com.pilldev.zenith.feature.player.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.pilldev.zenith.domain.model.InterpolationAvailability
import com.pilldev.zenith.domain.model.InterpolationEngine
import com.pilldev.zenith.domain.model.MpvTemporalConfig
import com.pilldev.zenith.domain.model.MvToolsConfig
import com.pilldev.zenith.domain.model.RifeConfig
import com.pilldev.zenith.domain.model.ShaderAvailability
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.feature.player.model.AspectRatioMode
import com.pilldev.zenith.feature.player.player.mpv.MpvDiagnosticsBuffer
import com.pilldev.zenith.feature.player.player.mpv.MpvEndFileReason
import com.pilldev.zenith.feature.player.player.mpv.MpvEngine
import com.pilldev.zenith.feature.player.player.mpv.MpvEvent
import com.pilldev.zenith.feature.player.player.mpv.MpvEventListener
import com.pilldev.zenith.feature.player.player.mpv.MpvInterpolationController
import com.pilldev.zenith.feature.player.player.mpv.MpvLogEntry
import com.pilldev.zenith.feature.player.player.mpv.MpvMediaRequest
import com.pilldev.zenith.feature.player.player.mpv.MpvOptions
import com.pilldev.zenith.feature.player.player.mpv.MpvPlatform
import com.pilldev.zenith.feature.player.player.mpv.MpvPlaybackStatsUpdater
import com.pilldev.zenith.feature.player.player.mpv.MpvSessionState
import com.pilldev.zenith.feature.player.player.mpv.MpvShaderPipeline
import com.pilldev.zenith.feature.player.player.mpv.MpvTrackParser
import com.pilldev.zenith.feature.player.player.mpv.MpvVideoEnhancer
import com.pilldev.zenith.feature.player.player.mpv.ShaderLibrary
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** Single [ZenithPlayer] implementation for all platforms talking to libmpv through [MpvEngine]. */
public abstract class MpvZenithPlayer internal constructor(
    private val appDispatchers: AppDispatchers,
    private val playerSettings: PlayerSettingsRepository?,
    private val platform: MpvPlatform,
    shaderLibrary: ShaderLibrary,
) : ZenithPlayer {
    private val scope = CoroutineScope(SupervisorJob() + appDispatchers.default)

    private val _currentPosition = MutableStateFlow(0L)
    override val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()
    private val _duration = MutableStateFlow(0L)
    override val duration: StateFlow<Long> = _duration.asStateFlow()
    private val _isPlaying = MutableStateFlow(false)
    override val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()
    private val _isBuffering = MutableStateFlow(false)
    override val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()
    private val _playbackSpeed = MutableStateFlow(1.0f)
    override val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()
    private val _playbackState = MutableStateFlow(PlaybackState.IDLE)
    override val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()
    private val _audioTracks = MutableStateFlow<List<TrackInfo>>(emptyList())
    override val audioTracks: StateFlow<List<TrackInfo>> = _audioTracks.asStateFlow()
    private val _subtitleTracks = MutableStateFlow<List<TrackInfo>>(emptyList())
    override val subtitleTracks: StateFlow<List<TrackInfo>> = _subtitleTracks.asStateFlow()
    private val _subtitleScale = MutableStateFlow(playerSettings?.subtitleFontScale?.value ?: 1.0f)
    override val subtitleScale: StateFlow<Float> = _subtitleScale.asStateFlow()
    private val _subtitleDelay = MutableStateFlow(playerSettings?.subtitleDelay?.value ?: 0.0)
    override val subtitleDelay: StateFlow<Double> = _subtitleDelay.asStateFlow()
    override val availableShaders: List<String> = shaderLibrary.names
    private val _activeShaders = MutableStateFlow<List<String>>(emptyList())
    override val activeShaders: StateFlow<List<String>> = _activeShaders.asStateFlow()
    private val _isAnime4KBlocked = MutableStateFlow(false)
    override val isAnime4KBlocked: StateFlow<Boolean> = _isAnime4KBlocked.asStateFlow()
    private val _shaderConflict = MutableStateFlow<ShaderAvailability?>(null)
    override val shaderConflict: StateFlow<ShaderAvailability?> = _shaderConflict.asStateFlow()
    private val _interpolationConflict = MutableStateFlow<InterpolationAvailability?>(null)
    override val interpolationConflict: StateFlow<InterpolationAvailability?> = _interpolationConflict.asStateFlow()
    private val _ambientColors = MutableStateFlow<List<Color>>(emptyList())
    override val ambientColors: StateFlow<List<Color>> = _ambientColors.asStateFlow()
    private val _ambientImage = MutableStateFlow<ImageBitmap?>(null)
    override val ambientImage: StateFlow<ImageBitmap?> = _ambientImage.asStateFlow()
    private val _playbackStats = MutableStateFlow(PlaybackStats())
    override val playbackStats: StateFlow<PlaybackStats> = _playbackStats.asStateFlow()
    private val _videoSize = MutableStateFlow(0 to 0)
    override val videoSize: StateFlow<Pair<Int, Int>> = _videoSize.asStateFlow()

    private val diagnostics = MpvDiagnosticsBuffer()
    override val playbackError: StateFlow<String?> = diagnostics.lastError
    override val recentLogs: StateFlow<ImmutableList<MpvLogEntry>> = diagnostics.recentLogs

    override fun setAmbientColors(colors: List<Color>) {
        _ambientColors.value = colors
    }

    override fun clearPlaybackError(): Unit = diagnostics.clearError()

    private val shaderPipeline =
        MpvShaderPipeline(
            platform = platform,
            library = shaderLibrary,
            scope = scope,
            ioDispatcher = appDispatchers.io,
            onBlockedChanged = { _isAnime4KBlocked.value = it },
            onActiveChanged = {
                _activeShaders.value = it
                _playbackStats.value = _playbackStats.value.copy(activeShaders = it)
            },
            onConflictChanged = { _shaderConflict.value = it },
        )

    private val sessionState = MpvSessionState(playerSettings)
    private val enhancer = MpvVideoEnhancer(platform, playerSettings, shaderPipeline)
    private val interpolationController =
        MpvInterpolationController(
            platform = platform,
            playerSettings = playerSettings,
            setProperties = { props -> MpvSessionState.setAll(engine, props) },
            updateDecoder = ::updateDecoder,
            onConflictChanged = { _interpolationConflict.value = it },
        )

    @Volatile internal var engine: MpvEngine? = null

    @Volatile private var media: MpvMediaRequest? = null

    @Volatile private var loading = false

    @Volatile private var fileLoaded = false

    @Volatile private var eofReached = false

    @Volatile private var cacheBuffering = false

    @Volatile internal var isReleased: Boolean = false
        private set

    private var appliedGpuNext: Boolean? = null
    private var appliedVulkan: Boolean? = null

    private var lastPositionMark: TimeMark? = null
    private var videoWidth = 0
    private var videoHeight = 0
    private var displayWidth = 0
    private var displayHeight = 0

    private val listener =
        MpvEventListener { event ->
            when (event) {
                is MpvEvent.PropertyChange -> handleProperty(event.name, event.value)
                MpvEvent.StartFile -> {
                    enhancer.onStartFile()
                    cacheBuffering = false
                    diagnostics.clearError()
                    markLoading()
                }
                MpvEvent.FileLoaded -> {
                    loading = false
                    cacheBuffering = false
                    fileLoaded = true
                    eofReached = false
                    engine?.getProperty("duration")?.getOrNull()?.toDoubleOrNull()?.let {
                        _duration.value = (it * 1000).toLong()
                    }
                    refreshTracks()
                    refreshPlaybackState()
                    engine?.let(enhancer::reapply)
                }
                is MpvEvent.EndFile -> handleEndFile(event)
                is MpvEvent.LogMessage -> diagnostics.recordLog(event.entry)
                MpvEvent.Shutdown -> {
                    loading = false
                    cacheBuffering = false
                    _isPlaying.value = false
                    refreshPlaybackState()
                }
            }
        }

    private fun handleEndFile(event: MpvEvent.EndFile) {
        resetTransientFlags()
        when (event.reason) {
            MpvEndFileReason.EOF -> eofReached = true
            MpvEndFileReason.ERROR -> {
                fileLoaded = false
                diagnostics.recordError(event.error?.message ?: "MPV playback error")
            }
            else -> fileLoaded = false
        }
        refreshPlaybackState()
    }

    private fun resetTransientFlags() {
        loading = false
        cacheBuffering = false
        eofReached = false
        _isPlaying.value = false
    }

    /** mpv options to set before `mpv_initialize` for a freshly created engine. */
    internal fun initialOptions(): List<Pair<String, String>> = MpvOptions.initial(playerSettings, platform)

    /** Adopts an initialized engine, replacing (and releasing) any previous one, and replays the current media on it. */
    internal fun attachEngine(newEngine: MpvEngine) {
        if (isReleased) {
            newEngine.release()
            return
        }
        detachEngine()
        engine = newEngine
        newEngine.setListener(listener)
        MpvOptions.OBSERVED_PROPERTIES.forEach { (name, format) -> newEngine.observe(name, format) }
        sessionState.replay(
            target = newEngine,
            speed = _playbackSpeed.value,
            subtitleScale = _subtitleScale.value,
            subtitleDelay = _subtitleDelay.value,
        )
        interpolationController.replay(newEngine)
        onEngineAttached(newEngine)
        media?.let { MpvOptions.loadMedia(newEngine, it) }
    }

    /** Releases the current engine, remembering position and pause state so a later [attachEngine] resumes seamlessly. */
    internal open fun detachEngine() {
        val old = engine ?: return
        engine = null
        media = media?.copy(startMs = _currentPosition.value, paused = !_isPlaying.value)
        enhancer.reset()
        fileLoaded = false
        old.setListener(null)
        old.release()
    }

    protected open suspend fun captureAmbientFrame(): AmbientFrame? = null

    internal fun setThermalThrottled(throttled: Boolean): Unit = enhancer.updateThermalThrottling(engine, throttled, fileLoaded)

    private val ambientSampler =
        MpvAmbientSampler(
            scope = scope,
            ioDispatcher = appDispatchers.io,
            playerSettings = playerSettings,
            isPlaying = _isPlaying,
            playbackState = _playbackState,
            isReleased = { isReleased },
            captureFrame = ::captureAmbientFrame,
            onColors = ::setAmbientColors,
            onImage = { _ambientImage.value = it },
        )

    internal open fun onEngineAttached(engine: MpvEngine): Unit = ambientSampler.start()

    internal fun startAmbientSampling(): Unit = ambientSampler.start()

    internal fun extractEdgeColors(frame: AmbientFrame): List<Color> = MpvAmbientSampler.extractEdgeColors(frame)

    internal fun setMpvProperty(
        name: String,
        value: String,
    ): Boolean = engine?.setProperty(name, value)?.isRight() ?: false

    override fun play() {
        _isPlaying.value = true
        engine?.setProperty("pause", "no")
    }

    override fun pause() {
        _isPlaying.value = false
        engine?.setProperty("pause", "yes")
    }

    override fun seekTo(positionMs: Long) {
        _currentPosition.value = positionMs
        engine?.command("seek", (positionMs / 1000.0).toString(), "absolute")
    }

    override fun setPlaybackSpeed(speed: Float) {
        _playbackSpeed.value = speed
        engine?.setProperty("speed", speed.toString())
    }

    override fun selectAudioTrack(index: Int): Unit = selectTrack("aid", index)

    override fun selectSubtitleTrack(index: Int): Unit = selectTrack("sid", index)

    override fun setSubtitleScale(scale: Float) {
        _subtitleScale.value = scale
        engine?.setProperty("sub-scale", scale.toString())
    }

    override fun setSubtitleDelay(delaySeconds: Double) {
        _subtitleDelay.value = delaySeconds
        engine?.setProperty("sub-delay", delaySeconds.toString())
    }

    override fun setPreferredSubtitleLanguage(language: String): Unit = sessionState.updateSlang(engine, language)

    override fun addExternalSubtitleTrack(
        url: String,
        title: String,
    ) {
        engine?.command("sub-add", url, "auto", title)
    }

    override fun setMediaUrl(
        url: String,
        headers: Map<String, String>,
        startPositionMs: Long,
    ) {
        val request = MpvMediaRequest(url, headers, startPositionMs, paused = false)
        media = request
        _currentPosition.value = startPositionMs
        markLoading()
        engine?.let { MpvOptions.loadMedia(it, request) }
    }

    override fun setControlsVisible(visible: Boolean) {}

    override fun selectShaders(shaderNames: List<String>) {
        val current = engine ?: return
        if (fileLoaded) enhancer.applyCustomShaders(current, shaderNames)
    }

    override fun updateShaderOptions(
        anime4kStrength: Float,
        hdrExposure: Float,
        hdrContrast: Float,
    ) {
        enhancer.updateStrength(engine, anime4kStrength, fileLoaded)
        sessionState.updateHdr(engine, hdrExposure, hdrContrast)
    }

    override fun updateAnime4kPreset(
        type: String,
        mode: String,
    ): Unit = enhancer.updatePreset(engine, type, mode, fileLoaded)

    override fun updateAnime4kPostFilters(
        darken: Boolean,
        thin: Boolean,
        deblur: Boolean,
    ): Unit = enhancer.updatePostFilters(engine, darken, thin, deblur, fileLoaded)

    override fun updateColorSettings(
        brightness: Int,
        saturation: Int,
        contrast: Int,
        gamma: Int,
        hue: Int,
        sharpness: Int,
    ): Unit =
        sessionState.updateColor(
            engine = engine,
            brightness = brightness,
            saturation = saturation,
            contrast = contrast,
            gamma = gamma,
            hue = hue,
            sharpness = sharpness,
            isGpuNext = platform.isGpuNext,
        )

    override fun updateDebanding(
        enabled: Boolean,
        preset: String,
    ): Unit = sessionState.updateDebanding(engine, enabled, preset)

    override fun updateToneMapping(algorithm: String): Unit = sessionState.updateToneMapping(engine, algorithm)

    override fun toggleNativeStats() {
        engine?.command("script-binding", "stats/display-stats-toggle")
    }

    override fun updateDecoder(decoderType: String) {
        val current = engine ?: return
        MpvOptions.applyDecoder(current, decoderType, platform.isMobile)
        enhancer.reapply(current)
        interpolationController.reapply(current)
    }

    override fun updateMpvHighQualityScaling(enabled: Boolean): Unit = sessionState.updateHighQualityScaling(engine, enabled)

    override fun updateInterpolation(
        engine: InterpolationEngine,
        mpvConfig: MpvTemporalConfig,
        mvToolsConfig: MvToolsConfig,
        rifeConfig: RifeConfig,
    ): Unit = interpolationController.applyInterpolation(engine, mpvConfig, mvToolsConfig, rifeConfig, this.engine)

    override fun updateMpvAntiRinging(enabled: Boolean): Unit = sessionState.updateAntiRinging(engine, enabled)

    override fun updateVolumeNormalization(enabled: Boolean): Unit = sessionState.updateVolumeNormalization(engine, enabled)

    protected open fun recreateEngineForBackendChange() {
        val current = engine ?: return
        if (fileLoaded) enhancer.reapply(current)
    }

    override fun updateRenderBackend(
        useGpuNext: Boolean,
        useVulkan: Boolean,
    ) {
        val prevGpuNext = appliedGpuNext
        val prevVulkan = appliedVulkan
        appliedGpuNext = useGpuNext
        appliedVulkan = useVulkan
        if (prevGpuNext == null || prevVulkan == null) {
            return
        }
        if (prevGpuNext != useGpuNext || prevVulkan != useVulkan) {
            recreateEngineForBackendChange()
        } else {
            val current = engine ?: return
            if (fileLoaded) enhancer.reapply(current)
        }
    }

    override fun setAspectRatio(mode: AspectRatioMode): Unit = sessionState.updateAspectRatio(engine, mode)

    override fun stop() {
        media = null
        fileLoaded = false
        resetTransientFlags()
        videoWidth = 0
        videoHeight = 0
        displayWidth = 0
        displayHeight = 0
        _videoSize.value = 0 to 0
        _isBuffering.value = false
        _currentPosition.value = 0L
        _duration.value = 0L
        _audioTracks.value = emptyList()
        _subtitleTracks.value = emptyList()
        diagnostics.clearError()
        _playbackState.value = PlaybackState.IDLE
        engine?.command("stop")
    }

    override fun release() {
        if (isReleased) return
        isReleased = true
        ambientSampler.stop()
        scope.cancel()
        detachEngine()
    }

    private fun handleProperty(
        name: String,
        value: Any?,
    ) {
        when (name) {
            "time-pos" -> (value as? Double)?.let { publishPosition((it * 1000).toLong()) }
            "duration" -> (value as? Double)?.let { _duration.value = (it * 1000).toLong() }
            "pause" -> (value as? Boolean)?.let { _isPlaying.value = !it }
            "speed" -> (value as? Double)?.let { _playbackSpeed.value = it.toFloat() }
            "track-list" -> refreshTracks()
            "paused-for-cache" -> (value as? Boolean)?.let {
                cacheBuffering = it
                refreshPlaybackState()
            }
            "eof-reached" -> (value as? Boolean)?.let {
                eofReached = it
                if (it) _isPlaying.value = false
                refreshPlaybackState()
            }
            "width" -> (value as? Long)?.let {
                videoWidth = it.toInt()
                enhancer.onWidth(engine, videoWidth, fileLoaded)
                updateResolution()
            }
            "height" -> (value as? Long)?.let {
                videoHeight = it.toInt()
                enhancer.onHeight(engine, videoHeight, fileLoaded)
                updateResolution()
            }
            "dwidth" -> (value as? Long)?.let {
                displayWidth = it.toInt()
                updateResolution()
            }
            "dheight" -> (value as? Long)?.let {
                displayHeight = it.toInt()
                updateResolution()
            }
            "vo" -> {
                val voName = value as? String ?: ""
                if (voName.isNotBlank()) {
                    enhancer.onVo(engine, voName, fileLoaded)
                    interpolationController.onVo(voName, engine)
                }
                MpvPlaybackStatsUpdater.apply(_playbackStats.value, name, value)?.let { _playbackStats.value = it }
            }
            else -> MpvPlaybackStatsUpdater.apply(_playbackStats.value, name, value)?.let { _playbackStats.value = it }
        }
    }

    private fun updateResolution() {
        if (videoWidth > 0 && videoHeight > 0) {
            _playbackStats.value = _playbackStats.value.copy(resolution = "${videoWidth}x$videoHeight")
        }
        val effectiveW = if (displayWidth > 0) displayWidth else videoWidth
        val effectiveH = if (displayHeight > 0) displayHeight else videoHeight
        if (effectiveW > 0 && effectiveH > 0) {
            _videoSize.value = effectiveW to effectiveH
        }
    }

    private fun publishPosition(positionMs: Long) {
        val mark = lastPositionMark
        if (mark == null || mark.elapsedNow() >= POSITION_INTERVAL || abs(positionMs - _currentPosition.value) >= POSITION_JUMP_MS) {
            lastPositionMark = TimeSource.Monotonic.markNow()
            _currentPosition.value = positionMs
        }
    }

    private fun markLoading() {
        loading = true
        fileLoaded = false
        eofReached = false
        refreshPlaybackState()
    }

    private fun refreshPlaybackState() {
        val buffering = loading || cacheBuffering
        _isBuffering.value = buffering
        _playbackState.value =
            when {
                eofReached -> PlaybackState.ENDED
                buffering -> PlaybackState.BUFFERING
                fileLoaded -> PlaybackState.READY
                else -> PlaybackState.IDLE
            }
    }

    private fun refreshTracks() {
        val tracks = engine?.getProperty("track-list")?.getOrNull()?.let(MpvTrackParser::parse) ?: return
        _audioTracks.value = tracks.audio
        _subtitleTracks.value = tracks.subtitles
    }

    private fun selectTrack(
        property: String,
        index: Int,
    ) {
        engine?.setProperty(property, if (index < 0) "no" else index.toString())
        refreshTracks()
    }

    override fun command(vararg args: String): Boolean = executeMpvCommand(*args)

    internal fun executeMpvCommand(vararg args: String): Boolean = engine?.command(*args)?.isRight() ?: false
}

private val POSITION_INTERVAL = 250.milliseconds
private const val POSITION_JUMP_MS = 1000L
