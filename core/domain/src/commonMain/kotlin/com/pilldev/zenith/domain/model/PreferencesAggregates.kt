package com.pilldev.zenith.domain.model

import kotlinx.serialization.Serializable

@Serializable
public data class PlaybackPreferences(
    val playbackMode: PlaybackMode = PlaybackMode.STREAMING,
    val playbackSpeed: Float = 1.0f,
    val seekStep: Int = 5,
    val skipStep: Int = 85,
    val skipType: String = "fixed",
    val skipOpeningEnabled: Boolean = true,
    val skipEndingEnabled: Boolean = true,
    val showSkipSegmentsOnTimeline: Boolean = false,
    val preloadNextEpisode: Boolean = true,
    val isOfflineMode: Boolean = false,
    val playerHorizontalOnly: Boolean = true,
    val autoPipEnabled: Boolean = false,
    val gestureBrightnessEnabled: Boolean = true,
    val gestureVolumeEnabled: Boolean = true,
    val gestureSeekEnabled: Boolean = true,
    val gestureSeekDragEnabled: Boolean = true,
    val gestureSeekDoubleTapEnabled: Boolean = true,
    val gestureHoldRequired: Boolean = false,
    val anamorphicCrop: Float = 0.04f,
    val anamorphicSafeZone: Float = 0.70f,
    val anamorphicExponent: Float = 2.0f,
    val isFirstLaunch: Boolean = true,
    val isLegalAccepted: Boolean = false,
    val maxRating: String = "r_plus",
    val showHentai: Boolean = false,
    val isAdultConfirmed: Boolean = false,
    val defaultBookmarkTab: String = "all",
    val maxCacheSize: Int = 3,
    val filterGarbagePlayers: Boolean = true,
)

@Serializable
public data class VideoQualityPreferences(
    val decoderType: String = "auto",
    val defaultShaders: Set<String> = emptySet(),
    val anime4kType: String = "off",
    val anime4kMode: String = "Легко",
    val anime4kStrength: Float = 1.5f,
    val anime4kDarken: Boolean = false,
    val anime4kThin: Boolean = false,
    val anime4kDeblur: Boolean = false,
    val debandingEnabled: Boolean = false,
    val mpvHighQualityScaling: Boolean = true,
    val mpvAntiRinging: Boolean = false,
    val useGpuNext: Boolean = false,
    val useVulkan: Boolean = false,
    val krigBilateralEnabled: Boolean = false,
    val casSharpenEnabled: Boolean = false,
    val hdrExposure: Float = 1.2f,
    val hdrContrast: Float = 1.05f,
    val brightnessVal: Int = 0,
    val saturationVal: Int = 0,
    val contrastVal: Int = 0,
    val gammaVal: Int = 0,
    val hueVal: Int = 0,
    val sharpnessVal: Int = 0,
    val colorPreset: String = "Выкл",
    val activeInterpolationEngine: InterpolationEngine = InterpolationEngine.OFF,
    val mpvTemporalConfig: MpvTemporalConfig = MpvTemporalConfig(),
    val mvToolsConfig: MvToolsConfig = MvToolsConfig(),
    val rifeConfig: RifeConfig = RifeConfig(),
)

@Serializable
public data class AudioPreferences(
    val volumeNormalization: Boolean = false,
)

@Serializable
public data class SubtitlePreferences(
    val subtitleFontScale: Float = 1.0f,
    val subtitleDelay: Double = 0.0,
    val preferredSubtitleLanguage: String = "rus",
    val activeSubtitleProviders: Set<String> = emptySet(),
    val subtitleFallbackOrder: List<String> = emptyList(),
)

@Serializable
public data class NetworkPreferences(
    val userAgent: String = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
    val proxyEnabled: Boolean = false,
    val proxyHost: String = "",
    val proxyPort: Int = 8080,
    val proxyUsername: String = "",
    val proxyPassword: String = "",
    val proxyType: String = "HTTP",
)

@Serializable
public data class AppearancePreferences(
    val ambientModeEnabled: Boolean = true,
    val ambientModeIntensity: Float = 1.0f,
    val ambientModeType: String = "BLOB",
)

@Serializable
public data class SourcePreferences(
    val skipProvider: String = "",
    val skipFallbackOrder: List<String> = emptyList(),
    val activeSkipProviders: Set<String> = emptySet(),
    val posterProvider: String = "",
    val posterFallbackOrder: List<String> = emptyList(),
    val activePosters: Set<String> = emptySet(),
    val sourceProvider: String = "",
    val sourceFallbackOrder: List<String> = emptyList(),
    val activeStreamingSources: Set<String> = emptySet(),
    val activeTorrentSources: Set<String> = emptySet(),
    val metadataProvider: String = "",
    val balancerProvider: String = "",
)

@Serializable
public data class FeedbackPreferences(
    val isFeedbackDisabled: Boolean = false,
    val feedbackPostponedUntilEpochMs: Long = 0L,
    val episodesWatchedCount: Int = 0,
    val bookmarksAddedCount: Int = 0,
)

@Serializable
public data class AppPreferences(
    val playback: PlaybackPreferences = PlaybackPreferences(),
    val videoQuality: VideoQualityPreferences = VideoQualityPreferences(),
    val audio: AudioPreferences = AudioPreferences(),
    val subtitles: SubtitlePreferences = SubtitlePreferences(),
    val network: NetworkPreferences = NetworkPreferences(),
    val appearance: AppearancePreferences = AppearancePreferences(),
    val sources: SourcePreferences = SourcePreferences(),
    val feedback: FeedbackPreferences = FeedbackPreferences(),
)
