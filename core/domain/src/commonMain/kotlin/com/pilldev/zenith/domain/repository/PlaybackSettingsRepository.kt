package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.PlaybackPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

public interface PlaybackSettingsRepository {
    public val playbackPreferences: StateFlow<PlaybackPreferences>

    public val playbackMode: StateFlow<PlaybackMode>
    public val playbackSpeed: StateFlow<Float>
    public val seekStep: StateFlow<Int>
    public val skipStep: StateFlow<Int>
    public val skipType: StateFlow<String>
    public val skipOpeningEnabled: StateFlow<Boolean>
    public val skipEndingEnabled: StateFlow<Boolean>
    public val showSkipSegmentsOnTimeline: StateFlow<Boolean>
    public val preloadNextEpisode: StateFlow<Boolean>
    public val isOfflineMode: StateFlow<Boolean>
    public val playerHorizontalOnly: StateFlow<Boolean>
    public val autoPipEnabled: StateFlow<Boolean>
    public val gestureBrightnessEnabled: StateFlow<Boolean>
    public val gestureVolumeEnabled: StateFlow<Boolean>
    public val gestureSeekEnabled: StateFlow<Boolean>
    public val gestureSeekDragEnabled: StateFlow<Boolean>
    public val gestureSeekDoubleTapEnabled: StateFlow<Boolean>
    public val gestureHoldRequired: StateFlow<Boolean>
    public val anamorphicCrop: StateFlow<Float>
    public val anamorphicSafeZone: StateFlow<Float>
    public val anamorphicExponent: StateFlow<Float>
    public val isFirstLaunch: StateFlow<Boolean>
    public val isLegalAccepted: StateFlow<Boolean>
    public val maxRating: StateFlow<String>
    public val showHentai: StateFlow<Boolean>
    public val hideHentai: StateFlow<Boolean>
    public val isAdultConfirmed: StateFlow<Boolean>
    public val defaultBookmarkTab: StateFlow<String>
    public val maxCacheSize: StateFlow<Int>
    public val filterGarbagePlayers: StateFlow<Boolean>

    public fun updatePlayback(transform: (PlaybackPreferences) -> PlaybackPreferences)

    public fun setPlaybackMode(mode: PlaybackMode)

    public fun setPlaybackSpeed(speed: Float)

    public fun setSeekStep(seconds: Int)

    public fun setSkipStep(seconds: Int)

    public fun setSkipType(type: String)

    public fun setSkipOpeningEnabled(enabled: Boolean)

    public fun setSkipEndingEnabled(enabled: Boolean)

    public fun setShowSkipSegmentsOnTimeline(enabled: Boolean)

    public fun setPreloadNextEpisode(enabled: Boolean)

    public fun setOfflineMode(active: Boolean)

    public fun setPlayerHorizontalOnly(enabled: Boolean)

    public fun setAutoPipEnabled(enabled: Boolean)

    public fun setGestureBrightnessEnabled(enabled: Boolean)

    public fun setGestureVolumeEnabled(enabled: Boolean)

    public fun setGestureSeekEnabled(enabled: Boolean)

    public fun setGestureSeekDragEnabled(enabled: Boolean)

    public fun setGestureSeekDoubleTapEnabled(enabled: Boolean)

    public fun setGestureHoldRequired(enabled: Boolean)

    public fun setAnamorphicCrop(crop: Float)

    public fun setAnamorphicSafeZone(safeZone: Float)

    public fun setAnamorphicExponent(exponent: Float)

    public fun setFirstLaunch(isFirst: Boolean)

    public fun isFirstLaunchFlow(): Flow<Boolean>

    public fun setLegalAccepted(accepted: Boolean)

    public fun setMaxRating(rating: String)

    public fun setShowHentai(show: Boolean)

    public fun setHideHentai(hide: Boolean)

    public fun setAdultConfirmed(confirmed: Boolean)

    public fun setDefaultBookmarkTab(tab: String)

    public fun setMaxCacheSize(gb: Int)

    public fun setFilterGarbagePlayers(enabled: Boolean)
}
