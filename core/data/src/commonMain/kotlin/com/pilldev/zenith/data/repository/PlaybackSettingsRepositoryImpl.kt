package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.preferences.PreferencesStore
import com.pilldev.zenith.data.preferences.mapState
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.PlaybackPreferences
import com.pilldev.zenith.domain.repository.PlaybackSettingsRepository
import kotlinx.coroutines.flow.StateFlow

public class PlaybackSettingsRepositoryImpl(
    private val store: PreferencesStore,
) : PlaybackSettingsRepository {
    override val playbackPreferences: StateFlow<PlaybackPreferences> = store.preferences.mapState { it.playback }
    override val playbackMode: StateFlow<PlaybackMode> = store.preferences.mapState { it.playback.playbackMode }
    override val playbackSpeed: StateFlow<Float> = store.preferences.mapState { it.playback.playbackSpeed }
    override val seekStep: StateFlow<Int> = store.preferences.mapState { it.playback.seekStep }
    override val skipStep: StateFlow<Int> = store.preferences.mapState { it.playback.skipStep }
    override val skipType: StateFlow<String> = store.preferences.mapState { it.playback.skipType }
    override val skipOpeningEnabled: StateFlow<Boolean> = store.preferences.mapState { it.playback.skipOpeningEnabled }
    override val skipEndingEnabled: StateFlow<Boolean> = store.preferences.mapState { it.playback.skipEndingEnabled }
    override val showSkipSegmentsOnTimeline: StateFlow<Boolean> = store.preferences.mapState { it.playback.showSkipSegmentsOnTimeline }
    override val preloadNextEpisode: StateFlow<Boolean> = store.preferences.mapState { it.playback.preloadNextEpisode }
    override val isOfflineMode: StateFlow<Boolean> = store.preferences.mapState { it.playback.isOfflineMode }
    override val playerHorizontalOnly: StateFlow<Boolean> = store.preferences.mapState { it.playback.playerHorizontalOnly }
    override val autoPipEnabled: StateFlow<Boolean> = store.preferences.mapState { it.playback.autoPipEnabled }
    override val gestureBrightnessEnabled: StateFlow<Boolean> = store.preferences.mapState { it.playback.gestureBrightnessEnabled }
    override val gestureVolumeEnabled: StateFlow<Boolean> = store.preferences.mapState { it.playback.gestureVolumeEnabled }
    override val gestureSeekEnabled: StateFlow<Boolean> = store.preferences.mapState { it.playback.gestureSeekEnabled }
    override val gestureSeekDragEnabled: StateFlow<Boolean> = store.preferences.mapState { it.playback.gestureSeekDragEnabled }
    override val gestureSeekDoubleTapEnabled: StateFlow<Boolean> = store.preferences.mapState { it.playback.gestureSeekDoubleTapEnabled }
    override val gestureHoldRequired: StateFlow<Boolean> = store.preferences.mapState { it.playback.gestureHoldRequired }
    override val anamorphicCrop: StateFlow<Float> = store.preferences.mapState { it.playback.anamorphicCrop }
    override val anamorphicSafeZone: StateFlow<Float> = store.preferences.mapState { it.playback.anamorphicSafeZone }
    override val anamorphicExponent: StateFlow<Float> = store.preferences.mapState { it.playback.anamorphicExponent }
    override val isFirstLaunch: StateFlow<Boolean> = store.preferences.mapState { it.playback.isFirstLaunch }
    override val isLegalAccepted: StateFlow<Boolean> = store.preferences.mapState { it.playback.isLegalAccepted }
    override val maxRating: StateFlow<String> = store.preferences.mapState { it.playback.maxRating }
    override val showHentai: StateFlow<Boolean> = store.preferences.mapState { it.playback.showHentai }
    override val hideHentai: StateFlow<Boolean> = store.preferences.mapState { !it.playback.showHentai }
    override val isAdultConfirmed: StateFlow<Boolean> = store.preferences.mapState { it.playback.isAdultConfirmed }
    override val defaultBookmarkTab: StateFlow<String> = store.preferences.mapState { it.playback.defaultBookmarkTab }
    override val maxCacheSize: StateFlow<Int> = store.preferences.mapState { it.playback.maxCacheSize }
    override val filterGarbagePlayers: StateFlow<Boolean> = store.preferences.mapState { it.playback.filterGarbagePlayers }

    override fun updatePlayback(transform: (PlaybackPreferences) -> PlaybackPreferences) {
        store.updatePreferences { it.copy(playback = transform(it.playback)) }
    }

    override fun setPlaybackMode(mode: PlaybackMode) = updatePlayback { it.copy(playbackMode = mode) }

    override fun setPlaybackSpeed(speed: Float) = updatePlayback { it.copy(playbackSpeed = speed) }

    override fun setSeekStep(seconds: Int) = updatePlayback { it.copy(seekStep = seconds) }

    override fun setSkipStep(seconds: Int) = updatePlayback { it.copy(skipStep = seconds) }

    override fun setSkipType(type: String) = updatePlayback { it.copy(skipType = type) }

    override fun setSkipOpeningEnabled(enabled: Boolean) = updatePlayback { it.copy(skipOpeningEnabled = enabled) }

    override fun setSkipEndingEnabled(enabled: Boolean) = updatePlayback { it.copy(skipEndingEnabled = enabled) }

    override fun setShowSkipSegmentsOnTimeline(enabled: Boolean) = updatePlayback { it.copy(showSkipSegmentsOnTimeline = enabled) }

    override fun setPreloadNextEpisode(enabled: Boolean) = updatePlayback { it.copy(preloadNextEpisode = enabled) }

    override fun setOfflineMode(active: Boolean) = updatePlayback { it.copy(isOfflineMode = active) }

    override fun setPlayerHorizontalOnly(enabled: Boolean) = updatePlayback { it.copy(playerHorizontalOnly = enabled) }

    override fun setAutoPipEnabled(enabled: Boolean) = updatePlayback { it.copy(autoPipEnabled = enabled) }

    override fun setGestureBrightnessEnabled(enabled: Boolean) = updatePlayback { it.copy(gestureBrightnessEnabled = enabled) }

    override fun setGestureVolumeEnabled(enabled: Boolean) = updatePlayback { it.copy(gestureVolumeEnabled = enabled) }

    override fun setGestureSeekEnabled(enabled: Boolean) = updatePlayback { it.copy(gestureSeekEnabled = enabled) }

    override fun setGestureSeekDragEnabled(enabled: Boolean) = updatePlayback { it.copy(gestureSeekDragEnabled = enabled) }

    override fun setGestureSeekDoubleTapEnabled(enabled: Boolean) = updatePlayback { it.copy(gestureSeekDoubleTapEnabled = enabled) }

    override fun setGestureHoldRequired(enabled: Boolean) = updatePlayback { it.copy(gestureHoldRequired = enabled) }

    override fun setAnamorphicCrop(crop: Float) = updatePlayback { it.copy(anamorphicCrop = crop) }

    override fun setAnamorphicSafeZone(safeZone: Float) = updatePlayback { it.copy(anamorphicSafeZone = safeZone) }

    override fun setAnamorphicExponent(exponent: Float) = updatePlayback { it.copy(anamorphicExponent = exponent) }

    override fun setFirstLaunch(isFirst: Boolean) = updatePlayback { it.copy(isFirstLaunch = isFirst) }

    override fun isFirstLaunchFlow(): kotlinx.coroutines.flow.Flow<Boolean> = isFirstLaunch

    override fun setLegalAccepted(accepted: Boolean) = updatePlayback { it.copy(isLegalAccepted = accepted) }

    override fun setMaxRating(rating: String) = updatePlayback { it.copy(maxRating = rating) }

    override fun setShowHentai(show: Boolean) = updatePlayback { it.copy(showHentai = show) }

    override fun setHideHentai(hide: Boolean) = updatePlayback { it.copy(showHentai = !hide) }

    override fun setAdultConfirmed(confirmed: Boolean) = updatePlayback { it.copy(isAdultConfirmed = confirmed) }

    override fun setDefaultBookmarkTab(tab: String) = updatePlayback { it.copy(defaultBookmarkTab = tab) }

    override fun setMaxCacheSize(gb: Int) = updatePlayback { it.copy(maxCacheSize = gb) }

    override fun setFilterGarbagePlayers(enabled: Boolean) = updatePlayback { it.copy(filterGarbagePlayers = enabled) }
}
