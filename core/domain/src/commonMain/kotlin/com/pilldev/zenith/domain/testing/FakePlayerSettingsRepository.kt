package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.model.AppearancePreferences
import com.pilldev.zenith.domain.model.AudioPreferences
import com.pilldev.zenith.domain.model.InterpolationEngine
import com.pilldev.zenith.domain.model.MpvTemporalConfig
import com.pilldev.zenith.domain.model.MvToolsConfig
import com.pilldev.zenith.domain.model.NetworkPreferences
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.PlaybackPreferences
import com.pilldev.zenith.domain.model.RifeConfig
import com.pilldev.zenith.domain.model.SettingsDto
import com.pilldev.zenith.domain.model.SourcePreferences
import com.pilldev.zenith.domain.model.SubtitlePreferences
import com.pilldev.zenith.domain.model.VapourSynthStatus
import com.pilldev.zenith.domain.model.VideoQualityPreferences
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf

public class FakePlayerSettingsRepository : PlayerSettingsRepository {
    // ── Preference Aggregates ───────────────────────────────────────────────
    public val _playbackPreferences: MutableStateFlow<PlaybackPreferences> = MutableStateFlow(PlaybackPreferences())
    override val playbackPreferences: StateFlow<PlaybackPreferences> = _playbackPreferences.asStateFlow()

    public val _videoQualityPreferences: MutableStateFlow<VideoQualityPreferences> = MutableStateFlow(VideoQualityPreferences())
    override val videoQualityPreferences: StateFlow<VideoQualityPreferences> = _videoQualityPreferences.asStateFlow()

    public val _audioPreferences: MutableStateFlow<AudioPreferences> = MutableStateFlow(AudioPreferences())
    override val audioPreferences: StateFlow<AudioPreferences> = _audioPreferences.asStateFlow()

    public val _subtitlePreferences: MutableStateFlow<SubtitlePreferences> = MutableStateFlow(SubtitlePreferences())
    override val subtitlePreferences: StateFlow<SubtitlePreferences> = _subtitlePreferences.asStateFlow()

    public val _networkPreferences: MutableStateFlow<NetworkPreferences> = MutableStateFlow(NetworkPreferences())
    override val networkPreferences: StateFlow<NetworkPreferences> = _networkPreferences.asStateFlow()

    public val _appearancePreferences: MutableStateFlow<AppearancePreferences> = MutableStateFlow(AppearancePreferences())
    override val appearancePreferences: StateFlow<AppearancePreferences> = _appearancePreferences.asStateFlow()

    public val _sourcePreferences: MutableStateFlow<SourcePreferences> = MutableStateFlow(SourcePreferences())
    override val sourcePreferences: StateFlow<SourcePreferences> = _sourcePreferences.asStateFlow()

    // ── Granular Playback StateFlows ────────────────────────────────────────
    public val _playbackMode: MutableStateFlow<PlaybackMode> = MutableStateFlow(PlaybackMode.STREAMING)
    override val playbackMode: StateFlow<PlaybackMode> = _playbackMode.asStateFlow()

    public val _playbackSpeed: MutableStateFlow<Float> = MutableStateFlow(1.0f)
    override val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    public val _seekStep: MutableStateFlow<Int> = MutableStateFlow(10)
    override val seekStep: StateFlow<Int> = _seekStep.asStateFlow()

    public val _skipStep: MutableStateFlow<Int> = MutableStateFlow(85)
    override val skipStep: StateFlow<Int> = _skipStep.asStateFlow()

    public val _skipType: MutableStateFlow<String> = MutableStateFlow("auto")
    override val skipType: StateFlow<String> = _skipType.asStateFlow()

    public val _skipOpeningEnabled: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val skipOpeningEnabled: StateFlow<Boolean> = _skipOpeningEnabled.asStateFlow()

    public val _skipEndingEnabled: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val skipEndingEnabled: StateFlow<Boolean> = _skipEndingEnabled.asStateFlow()

    public val _showSkipSegmentsOnTimeline: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val showSkipSegmentsOnTimeline: StateFlow<Boolean> = _showSkipSegmentsOnTimeline.asStateFlow()

    public val _preloadNextEpisode: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val preloadNextEpisode: StateFlow<Boolean> = _preloadNextEpisode.asStateFlow()

    public val _isOfflineMode: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isOfflineMode: StateFlow<Boolean> = _isOfflineMode.asStateFlow()

    public val _playerHorizontalOnly: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val playerHorizontalOnly: StateFlow<Boolean> = _playerHorizontalOnly.asStateFlow()

    public val _autoPipEnabled: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val autoPipEnabled: StateFlow<Boolean> = _autoPipEnabled.asStateFlow()

    public val _gestureBrightnessEnabled: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val gestureBrightnessEnabled: StateFlow<Boolean> = _gestureBrightnessEnabled.asStateFlow()

    public val _gestureVolumeEnabled: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val gestureVolumeEnabled: StateFlow<Boolean> = _gestureVolumeEnabled.asStateFlow()

    public val _gestureSeekEnabled: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val gestureSeekEnabled: StateFlow<Boolean> = _gestureSeekEnabled.asStateFlow()

    public val _gestureSeekDragEnabled: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val gestureSeekDragEnabled: StateFlow<Boolean> = _gestureSeekDragEnabled.asStateFlow()

    public val _gestureSeekDoubleTapEnabled: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val gestureSeekDoubleTapEnabled: StateFlow<Boolean> = _gestureSeekDoubleTapEnabled.asStateFlow()

    public val _gestureHoldRequired: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val gestureHoldRequired: StateFlow<Boolean> = _gestureHoldRequired.asStateFlow()

    public val _anamorphicCrop: MutableStateFlow<Float> = MutableStateFlow(0.04f)
    override val anamorphicCrop: StateFlow<Float> = _anamorphicCrop.asStateFlow()

    public val _anamorphicSafeZone: MutableStateFlow<Float> = MutableStateFlow(0.70f)
    override val anamorphicSafeZone: StateFlow<Float> = _anamorphicSafeZone.asStateFlow()

    public val _anamorphicExponent: MutableStateFlow<Float> = MutableStateFlow(2.0f)
    override val anamorphicExponent: StateFlow<Float> = _anamorphicExponent.asStateFlow()

    public val _isFirstLaunch: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isFirstLaunch: StateFlow<Boolean> = _isFirstLaunch.asStateFlow()

    public val _isLegalAccepted: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val isLegalAccepted: StateFlow<Boolean> = _isLegalAccepted.asStateFlow()

    public val _maxRating: MutableStateFlow<String> = MutableStateFlow("r_plus")
    override val maxRating: StateFlow<String> = _maxRating.asStateFlow()

    public val _showHentai: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val showHentai: StateFlow<Boolean> = _showHentai.asStateFlow()

    public val _hideHentai: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val hideHentai: StateFlow<Boolean> = _hideHentai.asStateFlow()

    public val _isAdultConfirmed: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isAdultConfirmed: StateFlow<Boolean> = _isAdultConfirmed.asStateFlow()

    public val _defaultBookmarkTab: MutableStateFlow<String> = MutableStateFlow("all")
    override val defaultBookmarkTab: StateFlow<String> = _defaultBookmarkTab.asStateFlow()

    public val _maxCacheSize: MutableStateFlow<Int> = MutableStateFlow(10)
    override val maxCacheSize: StateFlow<Int> = _maxCacheSize.asStateFlow()

    public val _filterGarbagePlayers: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val filterGarbagePlayers: StateFlow<Boolean> = _filterGarbagePlayers.asStateFlow()

    // ── Granular Video Quality StateFlows ───────────────────────────────────
    public val _decoderType: MutableStateFlow<String> = MutableStateFlow("auto-safe")
    override val decoderType: StateFlow<String> = _decoderType.asStateFlow()

    public val _defaultShaders: MutableStateFlow<Set<String>> = MutableStateFlow(emptySet())
    override val defaultShaders: StateFlow<Set<String>> = _defaultShaders.asStateFlow()

    public val _anime4kType: MutableStateFlow<String> = MutableStateFlow("mode_a")
    override val anime4kType: StateFlow<String> = _anime4kType.asStateFlow()

    public val _anime4kMode: MutableStateFlow<String> = MutableStateFlow("auto")
    override val anime4kMode: StateFlow<String> = _anime4kMode.asStateFlow()

    public val _anime4kStrength: MutableStateFlow<Float> = MutableStateFlow(1.0f)
    override val anime4kStrength: StateFlow<Float> = _anime4kStrength.asStateFlow()

    public val _anime4kDarken: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val anime4kDarken: StateFlow<Boolean> = _anime4kDarken.asStateFlow()

    public val _anime4kThin: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val anime4kThin: StateFlow<Boolean> = _anime4kThin.asStateFlow()

    public val _anime4kDeblur: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val anime4kDeblur: StateFlow<Boolean> = _anime4kDeblur.asStateFlow()

    public val _debandingEnabled: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val debandingEnabled: StateFlow<Boolean> = _debandingEnabled.asStateFlow()

    public val _mpvHighQualityScaling: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val mpvHighQualityScaling: StateFlow<Boolean> = _mpvHighQualityScaling.asStateFlow()

    public val _mpvAntiRinging: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val mpvAntiRinging: StateFlow<Boolean> = _mpvAntiRinging.asStateFlow()

    public val _useGpuNext: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val useGpuNext: StateFlow<Boolean> = _useGpuNext.asStateFlow()

    public val _useVulkan: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val useVulkan: StateFlow<Boolean> = _useVulkan.asStateFlow()

    public val _krigBilateralEnabled: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val krigBilateralEnabled: StateFlow<Boolean> = _krigBilateralEnabled.asStateFlow()

    public val _casSharpenEnabled: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val casSharpenEnabled: StateFlow<Boolean> = _casSharpenEnabled.asStateFlow()

    public val _hdrExposure: MutableStateFlow<Float> = MutableStateFlow(1.0f)
    override val hdrExposure: StateFlow<Float> = _hdrExposure.asStateFlow()

    public val _hdrContrast: MutableStateFlow<Float> = MutableStateFlow(1.0f)
    override val hdrContrast: StateFlow<Float> = _hdrContrast.asStateFlow()

    public val _brightnessVal: MutableStateFlow<Int> = MutableStateFlow(0)
    override val brightnessVal: StateFlow<Int> = _brightnessVal.asStateFlow()

    public val _saturationVal: MutableStateFlow<Int> = MutableStateFlow(0)
    override val saturationVal: StateFlow<Int> = _saturationVal.asStateFlow()

    public val _contrastVal: MutableStateFlow<Int> = MutableStateFlow(0)
    override val contrastVal: StateFlow<Int> = _contrastVal.asStateFlow()

    public val _gammaVal: MutableStateFlow<Int> = MutableStateFlow(0)
    override val gammaVal: StateFlow<Int> = _gammaVal.asStateFlow()

    public val _hueVal: MutableStateFlow<Int> = MutableStateFlow(0)
    override val hueVal: StateFlow<Int> = _hueVal.asStateFlow()

    public val _sharpnessVal: MutableStateFlow<Int> = MutableStateFlow(0)
    override val sharpnessVal: StateFlow<Int> = _sharpnessVal.asStateFlow()

    public val _colorPreset: MutableStateFlow<String> = MutableStateFlow("default")
    override val colorPreset: StateFlow<String> = _colorPreset.asStateFlow()

    public val _activeInterpolationEngine: MutableStateFlow<InterpolationEngine> = MutableStateFlow(InterpolationEngine.OFF)
    override val activeInterpolationEngine: StateFlow<InterpolationEngine> = _activeInterpolationEngine.asStateFlow()

    public val _mpvTemporalConfig: MutableStateFlow<MpvTemporalConfig> = MutableStateFlow(MpvTemporalConfig())
    override val mpvTemporalConfig: StateFlow<MpvTemporalConfig> = _mpvTemporalConfig.asStateFlow()

    public val _mvToolsConfig: MutableStateFlow<MvToolsConfig> = MutableStateFlow(MvToolsConfig())
    override val mvToolsConfig: StateFlow<MvToolsConfig> = _mvToolsConfig.asStateFlow()

    public val _rifeConfig: MutableStateFlow<RifeConfig> = MutableStateFlow(RifeConfig())
    override val rifeConfig: StateFlow<RifeConfig> = _rifeConfig.asStateFlow()

    public val _vapourSynthStatus: MutableStateFlow<VapourSynthStatus> =
        MutableStateFlow(VapourSynthStatus(isVapourSynthInstalled = false, isRifePluginFound = false))
    override val vapourSynthStatus: StateFlow<VapourSynthStatus> = _vapourSynthStatus.asStateFlow()

    // ── Granular Audio StateFlows ───────────────────────────────────────────
    public val _volumeNormalization: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val volumeNormalization: StateFlow<Boolean> = _volumeNormalization.asStateFlow()

    // ── Granular Subtitle StateFlows ────────────────────────────────────────
    public val _subtitleFontScale: MutableStateFlow<Float> = MutableStateFlow(1.0f)
    override val subtitleFontScale: StateFlow<Float> = _subtitleFontScale.asStateFlow()

    public val _subtitleDelay: MutableStateFlow<Double> = MutableStateFlow(0.0)
    override val subtitleDelay: StateFlow<Double> = _subtitleDelay.asStateFlow()

    public val _preferredSubtitleLanguage: MutableStateFlow<String> = MutableStateFlow("rus")
    override val preferredSubtitleLanguage: StateFlow<String> = _preferredSubtitleLanguage.asStateFlow()

    public val _activeSubtitleProviders: MutableStateFlow<Set<String>> = MutableStateFlow(emptySet())
    override val activeSubtitleProviders: StateFlow<Set<String>> = _activeSubtitleProviders.asStateFlow()

    public val _subtitleFallbackOrder: MutableStateFlow<List<String>> = MutableStateFlow(emptyList())
    override val subtitleFallbackOrder: StateFlow<List<String>> = _subtitleFallbackOrder.asStateFlow()

    // ── Granular Network StateFlows ─────────────────────────────────────────
    public val _userAgent: MutableStateFlow<String> = MutableStateFlow("Mozilla/5.0")
    override val userAgent: StateFlow<String> = _userAgent.asStateFlow()

    public val _proxyEnabled: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val proxyEnabled: StateFlow<Boolean> = _proxyEnabled.asStateFlow()

    public val _proxyHost: MutableStateFlow<String> = MutableStateFlow("")
    override val proxyHost: StateFlow<String> = _proxyHost.asStateFlow()

    public val _proxyPort: MutableStateFlow<Int> = MutableStateFlow(8080)
    override val proxyPort: StateFlow<Int> = _proxyPort.asStateFlow()

    public val _proxyUsername: MutableStateFlow<String> = MutableStateFlow("")
    override val proxyUsername: StateFlow<String> = _proxyUsername.asStateFlow()

    public val _proxyPassword: MutableStateFlow<String> = MutableStateFlow("")
    override val proxyPassword: StateFlow<String> = _proxyPassword.asStateFlow()

    public val _proxyType: MutableStateFlow<String> = MutableStateFlow("HTTP")
    override val proxyType: StateFlow<String> = _proxyType.asStateFlow()

    // ── Granular Appearance StateFlows ──────────────────────────────────────
    public val _ambientModeEnabled: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val ambientModeEnabled: StateFlow<Boolean> = _ambientModeEnabled.asStateFlow()

    public val _ambientModeIntensity: MutableStateFlow<Float> = MutableStateFlow(1.0f)
    override val ambientModeIntensity: StateFlow<Float> = _ambientModeIntensity.asStateFlow()

    public val _ambientModeType: MutableStateFlow<String> = MutableStateFlow("BLOB")
    override val ambientModeType: StateFlow<String> = _ambientModeType.asStateFlow()

    // ── Granular Source StateFlows ──────────────────────────────────────────
    public val _skipProvider: MutableStateFlow<String> = MutableStateFlow("")
    override val skipProvider: StateFlow<String> = _skipProvider.asStateFlow()

    public val _skipFallbackOrder: MutableStateFlow<List<String>> = MutableStateFlow(emptyList())
    override val skipFallbackOrder: StateFlow<List<String>> = _skipFallbackOrder.asStateFlow()

    public val _activeSkipProviders: MutableStateFlow<Set<String>> = MutableStateFlow(emptySet())
    override val activeSkipProviders: StateFlow<Set<String>> = _activeSkipProviders.asStateFlow()

    public val _posterProvider: MutableStateFlow<String> = MutableStateFlow("")
    override val posterProvider: StateFlow<String> = _posterProvider.asStateFlow()

    public val _posterFallbackOrder: MutableStateFlow<List<String>> = MutableStateFlow(emptyList())
    override val posterFallbackOrder: StateFlow<List<String>> = _posterFallbackOrder.asStateFlow()

    public val _activePosters: MutableStateFlow<Set<String>> = MutableStateFlow(emptySet())
    override val activePosters: StateFlow<Set<String>> = _activePosters.asStateFlow()

    public val _sourceProvider: MutableStateFlow<String> = MutableStateFlow("")
    override val sourceProvider: StateFlow<String> = _sourceProvider.asStateFlow()

    public val _sourceFallbackOrder: MutableStateFlow<List<String>> = MutableStateFlow(emptyList())
    override val sourceFallbackOrder: StateFlow<List<String>> = _sourceFallbackOrder.asStateFlow()

    public val _activeStreamingSources: MutableStateFlow<Set<String>> = MutableStateFlow(emptySet())
    override val activeStreamingSources: StateFlow<Set<String>> = _activeStreamingSources.asStateFlow()

    public val _activeTorrentSources: MutableStateFlow<Set<String>> = MutableStateFlow(emptySet())
    override val activeTorrentSources: StateFlow<Set<String>> = _activeTorrentSources.asStateFlow()

    public val _metadataProvider: MutableStateFlow<String> = MutableStateFlow("")
    override val metadataProvider: StateFlow<String> = _metadataProvider.asStateFlow()
    public val _balancerProvider: MutableStateFlow<String> = MutableStateFlow("")
    override val balancerProvider: StateFlow<String> = _balancerProvider.asStateFlow()

    public val _torrentTrackers: MutableStateFlow<Set<String>> get() = _activeTorrentSources

    // ── Aggregates update methods ───────────────────────────────────────────
    override fun updatePlayback(transform: (PlaybackPreferences) -> PlaybackPreferences) {
        val next = transform(_playbackPreferences.value)
        _playbackPreferences.value = next
        _playbackMode.value = next.playbackMode
        _playbackSpeed.value = next.playbackSpeed
        _seekStep.value = next.seekStep
        _skipStep.value = next.skipStep
        _skipType.value = next.skipType
        _skipOpeningEnabled.value = next.skipOpeningEnabled
        _skipEndingEnabled.value = next.skipEndingEnabled
        _showSkipSegmentsOnTimeline.value = next.showSkipSegmentsOnTimeline
        _preloadNextEpisode.value = next.preloadNextEpisode
        _isOfflineMode.value = next.isOfflineMode
        _playerHorizontalOnly.value = next.playerHorizontalOnly
        _autoPipEnabled.value = next.autoPipEnabled
        _gestureBrightnessEnabled.value = next.gestureBrightnessEnabled
        _gestureVolumeEnabled.value = next.gestureVolumeEnabled
        _gestureSeekEnabled.value = next.gestureSeekEnabled
        _gestureSeekDragEnabled.value = next.gestureSeekDragEnabled
        _gestureSeekDoubleTapEnabled.value = next.gestureSeekDoubleTapEnabled
        _gestureHoldRequired.value = next.gestureHoldRequired
        _anamorphicCrop.value = next.anamorphicCrop
        _anamorphicSafeZone.value = next.anamorphicSafeZone
        _anamorphicExponent.value = next.anamorphicExponent
        _isFirstLaunch.value = next.isFirstLaunch
        _isLegalAccepted.value = next.isLegalAccepted
        _maxRating.value = next.maxRating
        _showHentai.value = next.showHentai
        _hideHentai.value = !next.showHentai
        _isAdultConfirmed.value = next.isAdultConfirmed
        _defaultBookmarkTab.value = next.defaultBookmarkTab
        _maxCacheSize.value = next.maxCacheSize
        _filterGarbagePlayers.value = next.filterGarbagePlayers
    }

    override fun updateVideoQuality(transform: (VideoQualityPreferences) -> VideoQualityPreferences) {
        val next = transform(_videoQualityPreferences.value)
        _videoQualityPreferences.value = next
        _decoderType.value = next.decoderType
        _defaultShaders.value = next.defaultShaders
        _anime4kType.value = next.anime4kType
        _anime4kMode.value = next.anime4kMode
        _anime4kStrength.value = next.anime4kStrength
        _anime4kDarken.value = next.anime4kDarken
        _anime4kThin.value = next.anime4kThin
        _anime4kDeblur.value = next.anime4kDeblur
        _debandingEnabled.value = next.debandingEnabled
        _mpvHighQualityScaling.value = next.mpvHighQualityScaling
        _mpvAntiRinging.value = next.mpvAntiRinging
        _useGpuNext.value = next.useGpuNext
        _useVulkan.value = next.useVulkan
        _krigBilateralEnabled.value = next.krigBilateralEnabled
        _casSharpenEnabled.value = next.casSharpenEnabled
        _hdrExposure.value = next.hdrExposure
        _hdrContrast.value = next.hdrContrast
        _brightnessVal.value = next.brightnessVal
        _saturationVal.value = next.saturationVal
        _contrastVal.value = next.contrastVal
        _gammaVal.value = next.gammaVal
        _hueVal.value = next.hueVal
        _sharpnessVal.value = next.sharpnessVal
        _colorPreset.value = next.colorPreset
        _activeInterpolationEngine.value = next.activeInterpolationEngine
        _mpvTemporalConfig.value = next.mpvTemporalConfig
        _mvToolsConfig.value = next.mvToolsConfig
        _rifeConfig.value = next.rifeConfig
    }

    override fun updateAudio(transform: (AudioPreferences) -> AudioPreferences) {
        val next = transform(_audioPreferences.value)
        _audioPreferences.value = next
        _volumeNormalization.value = next.volumeNormalization
    }

    override fun updateSubtitles(transform: (SubtitlePreferences) -> SubtitlePreferences) {
        val next = transform(_subtitlePreferences.value)
        _subtitlePreferences.value = next
        _subtitleFontScale.value = next.subtitleFontScale
        _subtitleDelay.value = next.subtitleDelay
        _preferredSubtitleLanguage.value = next.preferredSubtitleLanguage
        _activeSubtitleProviders.value = next.activeSubtitleProviders
        _subtitleFallbackOrder.value = next.subtitleFallbackOrder
    }

    override fun updateNetwork(transform: (NetworkPreferences) -> NetworkPreferences) {
        val next = transform(_networkPreferences.value)
        _networkPreferences.value = next
        _userAgent.value = next.userAgent
        _proxyEnabled.value = next.proxyEnabled
        _proxyHost.value = next.proxyHost
        _proxyPort.value = next.proxyPort
        _proxyUsername.value = next.proxyUsername
        _proxyPassword.value = next.proxyPassword
        _proxyType.value = next.proxyType
    }

    override fun updateAppearance(transform: (AppearancePreferences) -> AppearancePreferences) {
        val next = transform(_appearancePreferences.value)
        _appearancePreferences.value = next
        _ambientModeEnabled.value = next.ambientModeEnabled
        _ambientModeIntensity.value = next.ambientModeIntensity
        _ambientModeType.value = next.ambientModeType
    }

    override fun updateSources(transform: (SourcePreferences) -> SourcePreferences) {
        val next = transform(_sourcePreferences.value)
        _sourcePreferences.value = next
        _skipProvider.value = next.skipProvider
        _skipFallbackOrder.value = next.skipFallbackOrder
        _activeSkipProviders.value = next.activeSkipProviders
        _posterProvider.value = next.posterProvider
        _posterFallbackOrder.value = next.posterFallbackOrder
        _activePosters.value = next.activePosters
        _sourceProvider.value = next.sourceProvider
        _sourceFallbackOrder.value = next.sourceFallbackOrder
        _activeStreamingSources.value = next.activeStreamingSources
        _activeTorrentSources.value = next.activeTorrentSources
        _metadataProvider.value = next.metadataProvider
        _balancerProvider.value = next.balancerProvider
    }

    // ── Playback Setters ────────────────────────────────────────────────────
    override fun setPlaybackMode(mode: PlaybackMode) {
        _playbackMode.value = mode
        updatePlayback { it.copy(playbackMode = mode) }
    }

    override fun setPlaybackSpeed(speed: Float) {
        _playbackSpeed.value = speed
        updatePlayback { it.copy(playbackSpeed = speed) }
    }

    override fun setSeekStep(seconds: Int) {
        _seekStep.value = seconds
        updatePlayback { it.copy(seekStep = seconds) }
    }

    override fun setSkipStep(seconds: Int) {
        _skipStep.value = seconds
        updatePlayback { it.copy(skipStep = seconds) }
    }

    override fun setSkipType(type: String) {
        _skipType.value = type
        updatePlayback { it.copy(skipType = type) }
    }

    override fun setSkipOpeningEnabled(enabled: Boolean) {
        _skipOpeningEnabled.value = enabled
        updatePlayback { it.copy(skipOpeningEnabled = enabled) }
    }

    override fun setSkipEndingEnabled(enabled: Boolean) {
        _skipEndingEnabled.value = enabled
        updatePlayback { it.copy(skipEndingEnabled = enabled) }
    }

    override fun setShowSkipSegmentsOnTimeline(enabled: Boolean) {
        _showSkipSegmentsOnTimeline.value = enabled
        updatePlayback { it.copy(showSkipSegmentsOnTimeline = enabled) }
    }

    override fun setPreloadNextEpisode(enabled: Boolean) {
        _preloadNextEpisode.value = enabled
        updatePlayback { it.copy(preloadNextEpisode = enabled) }
    }

    override fun setOfflineMode(active: Boolean) {
        _isOfflineMode.value = active
        updatePlayback { it.copy(isOfflineMode = active) }
    }

    override fun setPlayerHorizontalOnly(enabled: Boolean) {
        _playerHorizontalOnly.value = enabled
        updatePlayback { it.copy(playerHorizontalOnly = enabled) }
    }

    override fun setAutoPipEnabled(enabled: Boolean) {
        _autoPipEnabled.value = enabled
        updatePlayback { it.copy(autoPipEnabled = enabled) }
    }

    override fun setGestureBrightnessEnabled(enabled: Boolean) {
        _gestureBrightnessEnabled.value = enabled
        updatePlayback { it.copy(gestureBrightnessEnabled = enabled) }
    }

    override fun setGestureVolumeEnabled(enabled: Boolean) {
        _gestureVolumeEnabled.value = enabled
        updatePlayback { it.copy(gestureVolumeEnabled = enabled) }
    }

    override fun setGestureSeekEnabled(enabled: Boolean) {
        _gestureSeekEnabled.value = enabled
        updatePlayback { it.copy(gestureSeekEnabled = enabled) }
    }

    override fun setGestureSeekDragEnabled(enabled: Boolean) {
        _gestureSeekDragEnabled.value = enabled
        updatePlayback { it.copy(gestureSeekDragEnabled = enabled) }
    }

    override fun setGestureSeekDoubleTapEnabled(enabled: Boolean) {
        _gestureSeekDoubleTapEnabled.value = enabled
        updatePlayback { it.copy(gestureSeekDoubleTapEnabled = enabled) }
    }

    override fun setGestureHoldRequired(enabled: Boolean) {
        _gestureHoldRequired.value = enabled
        updatePlayback { it.copy(gestureHoldRequired = enabled) }
    }

    override fun setAnamorphicCrop(crop: Float) {
        _anamorphicCrop.value = crop
        updatePlayback { it.copy(anamorphicCrop = crop) }
    }

    override fun setAnamorphicSafeZone(safeZone: Float) {
        _anamorphicSafeZone.value = safeZone
        updatePlayback { it.copy(anamorphicSafeZone = safeZone) }
    }

    override fun setAnamorphicExponent(exponent: Float) {
        _anamorphicExponent.value = exponent
        updatePlayback { it.copy(anamorphicExponent = exponent) }
    }

    override fun setFirstLaunch(isFirst: Boolean) {
        _isFirstLaunch.value = isFirst
        updatePlayback { it.copy(isFirstLaunch = isFirst) }
    }

    override fun isFirstLaunchFlow(): Flow<Boolean> = _isFirstLaunch

    override fun setLegalAccepted(accepted: Boolean) {
        _isLegalAccepted.value = accepted
        updatePlayback { it.copy(isLegalAccepted = accepted) }
    }

    override fun setMaxRating(rating: String) {
        _maxRating.value = rating
        updatePlayback { it.copy(maxRating = rating) }
    }

    override fun setShowHentai(show: Boolean) {
        _showHentai.value = show
        _hideHentai.value = !show
        updatePlayback { it.copy(showHentai = show) }
    }

    override fun setHideHentai(hide: Boolean) {
        setShowHentai(!hide)
    }

    override fun setAdultConfirmed(confirmed: Boolean) {
        _isAdultConfirmed.value = confirmed
        updatePlayback { it.copy(isAdultConfirmed = confirmed) }
    }

    override fun setDefaultBookmarkTab(tab: String) {
        _defaultBookmarkTab.value = tab
        updatePlayback { it.copy(defaultBookmarkTab = tab) }
    }

    override fun setMaxCacheSize(gb: Int) {
        _maxCacheSize.value = gb
        updatePlayback { it.copy(maxCacheSize = gb) }
    }

    override fun setFilterGarbagePlayers(enabled: Boolean) {
        _filterGarbagePlayers.value = enabled
        updatePlayback { it.copy(filterGarbagePlayers = enabled) }
    }

    // ── Video Quality Setters ───────────────────────────────────────────────
    override fun setDecoderType(value: String) {
        _decoderType.value = value
        updateVideoQuality { it.copy(decoderType = value) }
    }

    override fun toggleDefaultShader(
        shader: String,
        active: Boolean
    ) {
        val cur = _defaultShaders.value.toMutableSet()
        if (active) cur.add(shader) else cur.remove(shader)
        _defaultShaders.value = cur
        updateVideoQuality { it.copy(defaultShaders = cur) }
    }

    override fun setAnime4kType(value: String) {
        _anime4kType.value = value
        updateVideoQuality { it.copy(anime4kType = value) }
    }

    override fun setAnime4kMode(value: String) {
        _anime4kMode.value = value
        updateVideoQuality { it.copy(anime4kMode = value) }
    }

    override fun setAnime4kStrength(strength: Float) {
        _anime4kStrength.value = strength
        updateVideoQuality { it.copy(anime4kStrength = strength) }
    }

    override fun setAnime4kDarken(value: Boolean) {
        _anime4kDarken.value = value
        updateVideoQuality { it.copy(anime4kDarken = value) }
    }

    override fun setAnime4kThin(value: Boolean) {
        _anime4kThin.value = value
        updateVideoQuality { it.copy(anime4kThin = value) }
    }

    override fun setAnime4kDeblur(value: Boolean) {
        _anime4kDeblur.value = value
        updateVideoQuality { it.copy(anime4kDeblur = value) }
    }

    override fun setDebandingEnabled(value: Boolean) {
        _debandingEnabled.value = value
        updateVideoQuality { it.copy(debandingEnabled = value) }
    }

    override fun setMpvHighQualityScaling(value: Boolean) {
        _mpvHighQualityScaling.value = value
        updateVideoQuality { it.copy(mpvHighQualityScaling = value) }
    }

    override fun setMpvAntiRinging(value: Boolean) {
        _mpvAntiRinging.value = value
        updateVideoQuality { it.copy(mpvAntiRinging = value) }
    }

    override fun setUseGpuNext(value: Boolean) {
        _useGpuNext.value = value
        updateVideoQuality { it.copy(useGpuNext = value) }
    }

    override fun setUseVulkan(value: Boolean) {
        _useVulkan.value = value
        updateVideoQuality { it.copy(useVulkan = value) }
    }

    override fun setKrigBilateralEnabled(value: Boolean) {
        _krigBilateralEnabled.value = value
        updateVideoQuality { it.copy(krigBilateralEnabled = value) }
    }

    override fun setCasSharpenEnabled(value: Boolean) {
        _casSharpenEnabled.value = value
        updateVideoQuality { it.copy(casSharpenEnabled = value) }
    }

    override fun setHdrExposure(exposure: Float) {
        _hdrExposure.value = exposure
        updateVideoQuality { it.copy(hdrExposure = exposure) }
    }

    override fun setHdrContrast(contrast: Float) {
        _hdrContrast.value = contrast
        updateVideoQuality { it.copy(hdrContrast = contrast) }
    }

    override fun setBrightnessVal(value: Int) {
        _brightnessVal.value = value
        updateVideoQuality { it.copy(brightnessVal = value) }
    }

    override fun setSaturationVal(value: Int) {
        _saturationVal.value = value
        updateVideoQuality { it.copy(saturationVal = value) }
    }

    override fun setContrastVal(value: Int) {
        _contrastVal.value = value
        updateVideoQuality { it.copy(contrastVal = value) }
    }

    override fun setGammaVal(value: Int) {
        _gammaVal.value = value
        updateVideoQuality { it.copy(gammaVal = value) }
    }

    override fun setHueVal(value: Int) {
        _hueVal.value = value
        updateVideoQuality { it.copy(hueVal = value) }
    }

    override fun setSharpnessVal(value: Int) {
        _sharpnessVal.value = value
        updateVideoQuality { it.copy(sharpnessVal = value) }
    }

    override fun setColorPreset(value: String) {
        _colorPreset.value = value
        updateVideoQuality { it.copy(colorPreset = value) }
    }

    override fun setInterpolationEngine(engine: InterpolationEngine) {
        _activeInterpolationEngine.value = engine
        updateVideoQuality { it.copy(activeInterpolationEngine = engine) }
    }

    override fun setMpvTemporalConfig(config: MpvTemporalConfig) {
        _mpvTemporalConfig.value = config
        updateVideoQuality { it.copy(mpvTemporalConfig = config) }
    }

    override fun setMvToolsConfig(config: MvToolsConfig) {
        _mvToolsConfig.value = config
        updateVideoQuality { it.copy(mvToolsConfig = config) }
    }

    override fun setRifeConfig(config: RifeConfig) {
        _rifeConfig.value = config
        updateVideoQuality { it.copy(rifeConfig = config) }
    }

    override fun checkVapourSynthEnvironment() {}

    // ── Audio Setters ───────────────────────────────────────────────────────
    override fun setVolumeNormalization(value: Boolean) {
        _volumeNormalization.value = value
        updateAudio { it.copy(volumeNormalization = value) }
    }

    // ── Subtitle Setters ────────────────────────────────────────────────────
    override fun setSubtitleFontScale(scale: Float) {
        _subtitleFontScale.value = scale
        updateSubtitles { it.copy(subtitleFontScale = scale) }
    }

    override fun setSubtitleDelay(delay: Double) {
        _subtitleDelay.value = delay
        updateSubtitles { it.copy(subtitleDelay = delay) }
    }

    override fun setPreferredSubtitleLanguage(lang: String) {
        _preferredSubtitleLanguage.value = lang
        updateSubtitles { it.copy(preferredSubtitleLanguage = lang) }
    }

    override fun setActiveSubtitleProviders(providers: Set<String>) {
        _activeSubtitleProviders.value = providers
        updateSubtitles { it.copy(activeSubtitleProviders = providers) }
    }

    override fun toggleSubtitleProvider(
        provider: String,
        active: Boolean
    ) {
        val cur = _activeSubtitleProviders.value.toMutableSet()
        if (active) cur.add(provider) else cur.remove(provider)
        _activeSubtitleProviders.value = cur
        updateSubtitles { it.copy(activeSubtitleProviders = cur) }
    }

    override fun setSubtitleFallbackOrder(order: List<String>) {
        _subtitleFallbackOrder.value = order
        updateSubtitles { it.copy(subtitleFallbackOrder = order) }
    }

    // ── Network Setters ─────────────────────────────────────────────────────
    override fun setUserAgent(ua: String) {
        _userAgent.value = ua
        updateNetwork { it.copy(userAgent = ua) }
    }

    override fun setProxyEnabled(enabled: Boolean) {
        _proxyEnabled.value = enabled
        updateNetwork { it.copy(proxyEnabled = enabled) }
    }

    override fun setProxyHost(host: String) {
        _proxyHost.value = host
        updateNetwork { it.copy(proxyHost = host) }
    }

    override fun setProxyPort(port: Int) {
        _proxyPort.value = port
        updateNetwork { it.copy(proxyPort = port) }
    }

    override fun setProxyCredentials(
        username: String,
        password: String
    ) {
        _proxyUsername.value = username
        _proxyPassword.value = password
        updateNetwork { it.copy(proxyUsername = username, proxyPassword = password) }
    }

    override fun setProxyType(type: String) {
        _proxyType.value = type
        updateNetwork { it.copy(proxyType = type) }
    }

    // ── Appearance Setters ──────────────────────────────────────────────────
    override fun setAmbientModeEnabled(enabled: Boolean) {
        _ambientModeEnabled.value = enabled
        updateAppearance { it.copy(ambientModeEnabled = enabled) }
    }

    override fun setAmbientModeIntensity(intensity: Float) {
        _ambientModeIntensity.value = intensity
        updateAppearance { it.copy(ambientModeIntensity = intensity) }
    }

    override fun setAmbientModeType(type: String) {
        _ambientModeType.value = type
        updateAppearance { it.copy(ambientModeType = type) }
    }

    // ── Source Setters ──────────────────────────────────────────────────────
    override fun setSkipProvider(provider: String) {
        _skipProvider.value = provider
        updateSources { it.copy(skipProvider = provider) }
    }

    override fun setSkipFallbackOrder(order: List<String>) {
        _skipFallbackOrder.value = order
        updateSources { it.copy(skipFallbackOrder = order) }
    }

    override fun toggleSkip(
        provider: String,
        active: Boolean
    ) {
        val cur = _activeSkipProviders.value.toMutableSet()
        if (active) cur.add(provider) else cur.remove(provider)
        _activeSkipProviders.value = cur
        updateSources { it.copy(activeSkipProviders = cur) }
    }

    override fun setActiveSkipProviders(providers: Set<String>) {
        _activeSkipProviders.value = providers
        updateSources { it.copy(activeSkipProviders = providers) }
    }

    override fun setPosterProvider(provider: String) {
        _posterProvider.value = provider
        updateSources { it.copy(posterProvider = provider) }
    }

    override fun setPosterFallbackOrder(order: List<String>) {
        _posterFallbackOrder.value = order
        updateSources { it.copy(posterFallbackOrder = order) }
    }

    override fun togglePoster(
        poster: String,
        active: Boolean
    ) {
        val cur = _activePosters.value.toMutableSet()
        if (active) cur.add(poster) else cur.remove(poster)
        _activePosters.value = cur
        updateSources { it.copy(activePosters = cur) }
    }

    override fun setActivePosters(posters: Set<String>) {
        _activePosters.value = posters
        updateSources { it.copy(activePosters = posters) }
    }

    override fun setSourceProvider(provider: String) {
        _sourceProvider.value = provider
        updateSources { it.copy(sourceProvider = provider) }
    }

    override fun setSourceFallbackOrder(order: List<String>) {
        _sourceFallbackOrder.value = order
        updateSources { it.copy(sourceFallbackOrder = order) }
    }

    override fun toggleStreamingSource(
        source: String,
        active: Boolean
    ) {
        val cur = _activeStreamingSources.value.toMutableSet()
        if (active) cur.add(source) else cur.remove(source)
        _activeStreamingSources.value = cur
        updateSources { it.copy(activeStreamingSources = cur) }
    }

    override fun toggleTorrentSource(
        tracker: String,
        active: Boolean
    ) {
        val cur = _activeTorrentSources.value.toMutableSet()
        if (active) cur.add(tracker) else cur.remove(tracker)
        _activeTorrentSources.value = cur
        updateSources { it.copy(activeTorrentSources = cur) }
    }

    override fun setActiveStreamingSources(sources: Set<String>) {
        _activeStreamingSources.value = sources
        updateSources { it.copy(activeStreamingSources = sources) }
    }

    public fun updateActiveStreamingSources(sources: Set<String>) {
        setActiveStreamingSources(sources)
    }

    override fun setActiveTorrentSources(sources: Set<String>) {
        _activeTorrentSources.value = sources
        updateSources { it.copy(activeTorrentSources = sources) }
    }

    override fun setMetadataProvider(provider: String) {
        _metadataProvider.value = provider
        updateSources { it.copy(metadataProvider = provider) }
    }

    override fun setBalancerProvider(provider: String) {
        _balancerProvider.value = provider
        updateSources { it.copy(balancerProvider = provider) }
    }

    // ── Watch History & Sync ────────────────────────────────────────────────
    public var triggerSyncCalls: Int = 0

    override fun triggerSync() {
        triggerSyncCalls++
    }

    public val positions: MutableMap<Pair<Int, Int>, Long> = mutableMapOf()
    public val durations: MutableMap<Pair<Int, Int>, Long> = mutableMapOf()

    override suspend fun savePosition(
        animeId: Int,
        episodeNumber: Int,
        position: Long
    ) {
        positions[animeId to episodeNumber] = position
    }

    override suspend fun getPosition(
        animeId: Int,
        episodeNumber: Int
    ): Long = positions[animeId to episodeNumber] ?: 0L

    override suspend fun saveDuration(
        animeId: Int,
        episodeNumber: Int,
        duration: Long
    ) {
        durations[animeId to episodeNumber] = duration
    }

    override suspend fun getDuration(
        animeId: Int,
        episodeNumber: Int
    ): Long = durations[animeId to episodeNumber] ?: 0L

    override fun savePositionAsync(
        animeId: Int,
        episodeNumber: Int,
        position: Long
    ) {
        positions[animeId to episodeNumber] = position
    }

    override fun savePositionAsync(
        animeId: Int,
        episodeNumber: Int,
        position: Long,
        duration: Long
    ) {
        positions[animeId to episodeNumber] = position
        durations[animeId to episodeNumber] = duration
    }

    public val customLastWatchedEpisodes: MutableMap<Int, Int> = mutableMapOf()

    override suspend fun getLastWatchedEpisode(animeId: Int): Int? =
        customLastWatchedEpisodes[animeId] ?: positions.keys
            .filter { it.first == animeId }
            .maxByOrNull { it.second }
            ?.second

    override fun getAllWatchedPositions(animeId: Int): Flow<Map<Int, Long>> = flowOf(positions.filterKeys { it.first == animeId }.mapKeys { it.key.second })

    override fun getAllEpisodeDurations(animeId: Int): Flow<Map<Int, Long>> = flowOf(durations.filterKeys { it.first == animeId }.mapKeys { it.key.second })

    public var customSettingsDto: SettingsDto? = null
    public var updatedDto: SettingsDto? = null

    override suspend fun getSettingsAsDto(): SettingsDto =
        customSettingsDto ?: SettingsDto(
            playbackMode = _playbackMode.value.name,
            skipType = _skipType.value,
            skipProvider = _skipProvider.value,
            skipStep = _skipStep.value,
            seekStep = _seekStep.value,
            skipOpeningEnabled = _skipOpeningEnabled.value,
            skipEndingEnabled = _skipEndingEnabled.value,
            posterProvider = _posterProvider.value,
            sourceProvider = _sourceProvider.value,
            activeStreamingSources = _activeStreamingSources.value,
            filterGarbagePlayers = _filterGarbagePlayers.value,
            userAgent = _userAgent.value,
            isLegalAccepted = _isLegalAccepted.value,
            maxRating = _maxRating.value,
            showHentai = _showHentai.value,
            isAdultConfirmed = _isAdultConfirmed.value,
            playerHorizontalOnly = _playerHorizontalOnly.value,
            gestureBrightnessEnabled = _gestureBrightnessEnabled.value,
            gestureVolumeEnabled = _gestureVolumeEnabled.value,
            gestureSeekEnabled = _gestureSeekEnabled.value,
            showSkipSegmentsOnTimeline = _showSkipSegmentsOnTimeline.value,
            playbackSpeed = _playbackSpeed.value,
            proxyEnabled = _proxyEnabled.value,
            proxyHost = _proxyHost.value,
            proxyPort = _proxyPort.value,
            proxyUsername = _proxyUsername.value,
            proxyPassword = _proxyPassword.value,
            proxyType = _proxyType.value,
            activeTorrentSources = _activeTorrentSources.value,
            maxCacheSize = _maxCacheSize.value,
            updatedAt = 0L,
        )

    override suspend fun updateFromDto(dto: SettingsDto) {
        updatedDto = dto
        updatePlayback {
            it.copy(
                maxRating = dto.maxRating,
                showHentai = dto.showHentai,
                skipType = dto.skipType,
                skipStep = dto.skipStep,
                seekStep = dto.seekStep,
                skipOpeningEnabled = dto.skipOpeningEnabled,
                skipEndingEnabled = dto.skipEndingEnabled,
                filterGarbagePlayers = dto.filterGarbagePlayers,
                isLegalAccepted = dto.isLegalAccepted,
                playerHorizontalOnly = dto.playerHorizontalOnly,
                autoPipEnabled = dto.autoPipEnabled,
                gestureBrightnessEnabled = dto.gestureBrightnessEnabled,
                gestureVolumeEnabled = dto.gestureVolumeEnabled,
                gestureSeekEnabled = dto.gestureSeekEnabled,
                gestureSeekDragEnabled = dto.gestureSeekDragEnabled,
                gestureSeekDoubleTapEnabled = dto.gestureSeekDoubleTapEnabled,
                gestureHoldRequired = dto.gestureHoldRequired,
                showSkipSegmentsOnTimeline = dto.showSkipSegmentsOnTimeline,
                playbackSpeed = dto.playbackSpeed,
                maxCacheSize = dto.maxCacheSize,
                preloadNextEpisode = dto.preloadNextEpisode,
                defaultBookmarkTab = dto.defaultBookmarkTab,
            )
        }
        updateVideoQuality {
            it.copy(
                decoderType = dto.decoderType,
                defaultShaders = dto.defaultShaders,
                anime4kType = dto.anime4kType,
                anime4kMode = dto.anime4kMode,
                anime4kStrength = dto.anime4kStrength,
                anime4kDarken = dto.anime4kDarken,
                anime4kThin = dto.anime4kThin,
                anime4kDeblur = dto.anime4kDeblur,
                debandingEnabled = dto.debandingEnabled,
                krigBilateralEnabled = dto.krigBilateralEnabled,
                casSharpenEnabled = dto.casSharpenEnabled,
                hdrExposure = dto.hdrExposure,
                hdrContrast = dto.hdrContrast,
                brightnessVal = dto.brightnessVal,
                saturationVal = dto.saturationVal,
                contrastVal = dto.contrastVal,
                gammaVal = dto.gammaVal,
                hueVal = dto.hueVal,
                sharpnessVal = dto.sharpnessVal,
                colorPreset = dto.colorPreset,
            )
        }
        updateSubtitles {
            it.copy(
                activeSubtitleProviders = dto.activeSubtitleProviders,
                subtitleFallbackOrder = dto.subtitleFallbackOrder,
            )
        }
        updateNetwork {
            it.copy(
                userAgent = dto.userAgent,
                proxyEnabled = dto.proxyEnabled,
                proxyHost = dto.proxyHost,
                proxyPort = dto.proxyPort,
                proxyUsername = dto.proxyUsername,
                proxyPassword = dto.proxyPassword,
                proxyType = dto.proxyType,
            )
        }
        updateSources {
            it.copy(
                skipProvider = dto.skipProvider,
                posterProvider = dto.posterProvider,
                sourceProvider = dto.sourceProvider,
                activeStreamingSources = dto.activeStreamingSources,
                activePosters = dto.activePosters,
                activeSkipProviders = dto.activeSkipProviders,
                posterFallbackOrder = dto.posterFallbackOrder,
                skipFallbackOrder = dto.skipFallbackOrder,
                sourceFallbackOrder = dto.sourceFallbackOrder,
                activeTorrentSources = dto.activeTorrentSources,
                metadataProvider = dto.metadataProvider,
                balancerProvider = dto.balancerProvider,
            )
        }
    }

    // ── Feedback Settings ───────────────────────────────────────────────────
    public var isFeedbackDisabledValue: Boolean = false
    public var isFeedbackPostponedValue: Boolean = false
    public var shouldShowDopamineFeedbackValue: Boolean = false
    public var recordBookmarkAddedResult: Int = 0
    public var recordBookmarkAddedCalls: Int = 0
    public var postponeFeedbackDays: Int? = null

    override fun isFeedbackDisabled(): Boolean = isFeedbackDisabledValue

    override fun setFeedbackDisabled(disabled: Boolean) {
        isFeedbackDisabledValue = disabled
    }

    override fun isFeedbackPostponed(): Boolean = isFeedbackPostponedValue

    override fun shouldShowDopamineFeedback(): Boolean = shouldShowDopamineFeedbackValue

    override fun recordBookmarkAdded(): Int {
        recordBookmarkAddedCalls++
        return recordBookmarkAddedResult
    }

    override fun postponeFeedback(days: Int) {
        postponeFeedbackDays = days
    }
}
