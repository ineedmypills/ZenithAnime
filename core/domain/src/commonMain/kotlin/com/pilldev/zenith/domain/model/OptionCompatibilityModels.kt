package com.pilldev.zenith.domain.model

import com.pilldev.zenith.provider.model.CatalogContentPolicy

/**
 * Exhaustive identifiers for user-facing options and feature gates checked for compatibility.
 */
public enum class AppOptionId {
    THEME_EXPRESSIVE,
    AMOLED_DARK,
    IMMERSIVE_THEME,
    BLUR_GLASS,
    APP_ICON,
    MPV_ENGINE_SECTION,
    HWDEC_POST_PROCESSING,
    SHARPNESS_SLIDER,
    ANIME4K_SHADERS,
    INTERPOLATION_VAPOURSYNTH,
    INTERPOLATION_SHADERS,
    SKIP_OPENING_SMART,
    SHOW_SKIP_SEGMENTS_TIMELINE,
    AUTO_PIP,
    PLAYER_HORIZONTAL_ONLY,
    PRELOAD_NEXT_EPISODE,
    GESTURE_BRIGHTNESS,
    GESTURE_VOLUME,
    GESTURE_SEEK_DOUBLE_TAP,
    GESTURE_SEEK_DRAG,
    GESTURE_HOLD_REQUIRED,
    HAPTIC_FEEDBACK,
    NOTIFICATIONS_SECTION,
    NOTIFICATION_CHANNELS,
    GOOGLE_DRIVE_SYNC,
    STREAMING_PLAYBACK,
    TORRENT_PLAYBACK,
    DOWNLOAD_START,
    CATALOG_AGE_RATING,
    CATALOG_ADULT_TOGGLE,
    AMBIENT_ANAMORPHIC,
    SUBTITLE_SCALE,
}

/**
 * Structured reason explaining why an option is blocked or carries an advisory.
 */
public sealed interface OptionBlockReason {
    public data class RequiresAndroidApi(
        val minSdk: Int
    ) : OptionBlockReason

    public data object DesktopAccentUnavailable : OptionBlockReason

    public data object RequiresDarkTheme : OptionBlockReason

    public data object PowerSaveModeActive : OptionBlockReason

    public data object MpvEngineMissing : OptionBlockReason

    public data object DirectHwdecActive : OptionBlockReason

    public data object GpuNextRendererActive : OptionBlockReason

    public data object VulkanHardwareMissing : OptionBlockReason

    public data object VulkanSoftwareOnly : OptionBlockReason

    public data class VapourSynthMissing(
        val detail: String? = null
    ) : OptionBlockReason

    public data object MissingSkipTimingsProvider : OptionBlockReason

    public data object FixedSkipModeActive : OptionBlockReason

    public data object NoSwipeGesturesEnabled : OptionBlockReason

    public data object OfflineActive : OptionBlockReason

    public data object NotificationPermissionDenied : OptionBlockReason

    public data class NotificationChannelBlocked(
        val channelId: String
    ) : OptionBlockReason

    public data object MissingStreamingProvider : OptionBlockReason

    public data object MissingTorrentProvider : OptionBlockReason

    public data object LowDiskSpace : OptionBlockReason

    public data object ThermalThrottling : OptionBlockReason

    public data object LowRamDevice : OptionBlockReason

    public data object MeteredNetwork : OptionBlockReason

    public data object NarrowViewportOrPip : OptionBlockReason

    public data object OversizedSubtitlesOnNarrowScreen : OptionBlockReason

    public data class ProviderPolicyUnsupported(
        val customMessage: String? = null
    ) : OptionBlockReason
}

/**
 * Concrete one-click in-app or system action that resolves an option block or advisory.
 */
public sealed interface OptionResolution {
    public data object EnableDarkTheme : OptionResolution

    public data object SwitchHwdecCopy : OptionResolution

    public data object SwitchRendererGpu : OptionResolution

    public data object OpenProvidersCatalog : OptionResolution

    public data object SwitchSkipModeSmart : OptionResolution

    public data object EnableAnySwipeGesture : OptionResolution

    public data object DisableOfflineMode : OptionResolution

    public data object RequestNotificationPermission : OptionResolution

    public data object OpenSystemNotificationSettings : OptionResolution

    public data object OpenMemoryManagement : OptionResolution

    public data object ReduceSubtitleScale : OptionResolution

    public data class SwitchProviderApiMode(
        val providerId: String
    ) : OptionResolution
}

/**
 * Non-blocking warning attached to an available option (Tier 2).
 */
public data class OptionAdvisory(
    val reason: OptionBlockReason,
    val resolution: OptionResolution? = null,
)

/**
 * Three-tier availability state for any user-facing option.
 */
public sealed interface OptionAvailability {
    public data object Hidden : OptionAvailability

    public data class Available(
        val advisories: List<OptionAdvisory> = emptyList(),
    ) : OptionAvailability

    public data class Blocked(
        val reason: OptionBlockReason,
        val resolution: OptionResolution? = null,
        val isTemporaryFallback: Boolean = false,
    ) : OptionAvailability
}

/**
 * Snapshot of stored user preferences relevant to compatibility evaluation.
 */
public data class OptionCompatibilityInput(
    val themeMode: ThemeMode = ThemeMode.STANDARD,
    val darkModeConfig: DarkModeConfig = DarkModeConfig.SYSTEM,
    val systemDarkTheme: Boolean = true,
    val isAmoledEnabled: Boolean = false,
    val isImmersiveEnabled: Boolean = false,
    val isBlurEnabled: Boolean = true,
    val hwdec: String = "mediacodec-copy",
    val videoRenderer: String = "gpu",
    val debanding: Boolean = false,
    val toneMapping: String = "clip",
    val sharpnessVal: Float = 0f,
    val anime4kMode: String = "OFF",
    val interpolationEngine: InterpolationEngine = InterpolationEngine.OFF,
    val skipOpeningMode: String = "smart",
    val showSkipSegmentsOnTimeline: Boolean = true,
    val autoPipEnabled: Boolean = false,
    val preloadNextEpisode: Boolean = true,
    val gestureBrightness: Boolean = true,
    val gestureVolume: Boolean = true,
    val gestureSeekDoubleTap: Boolean = true,
    val gestureSeekDrag: Boolean = true,
    val gestureHoldRequired: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val ambientAnamorphicEnabled: Boolean = false,
    val subtitleScale: Float = 1.0f,
    val maxRating: String = "r_plus",
    val showHentai: Boolean = false,
    val activeCatalogProviderId: String? = null,
    val activeCatalogIsScraping: Boolean = false,
    val catalogContentPolicy: CatalogContentPolicy? = null,
)

/**
 * Runtime-effective setting values computed without overwriting persisted user preferences.
 */
public data class EffectiveAppSettings(
    val effectiveThemeMode: ThemeMode,
    val effectiveAmoled: Boolean,
    val effectiveImmersive: Boolean,
    val effectiveBlur: Boolean,
    val effectiveDebanding: Boolean,
    val effectiveSharpness: Float,
    val effectiveSkipOpeningMode: String,
    val effectiveShowSkipTimeline: Boolean,
    val effectivePreloadNextEpisode: Boolean,
    val effectiveAutoPip: Boolean,
    val effectiveHapticFeedback: Boolean,
    val effectiveShowHentai: Boolean,
)
