package com.pilldev.zenith.data.repository

import androidx.datastore.core.DataStore
import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.GoogleDriveManager
import com.pilldev.zenith.data.local.dao.ZenithWatchHistoryDao
import com.pilldev.zenith.data.local.entity.WatchHistoryEntity
import com.pilldev.zenith.data.preferences.DataStorePreferencesStore
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.AppPreferences
import com.pilldev.zenith.domain.model.DarkModeConfig
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.SettingsDto
import com.pilldev.zenith.domain.model.ThemeMode
import com.pilldev.zenith.domain.model.ThemeSettingsDelegate
import com.pilldev.zenith.domain.model.VapourSynthEnvironmentProber
import com.pilldev.zenith.domain.model.WatchHistoryDto
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.AppearanceSettingsRepository
import com.pilldev.zenith.domain.repository.AudioSettingsRepository
import com.pilldev.zenith.domain.repository.FeedbackSettingsRepository
import com.pilldev.zenith.domain.repository.NetworkSettingsRepository
import com.pilldev.zenith.domain.repository.PlaybackSettingsRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.SourceSettingsRepository
import com.pilldev.zenith.domain.repository.SubtitleSettingsRepository
import com.pilldev.zenith.domain.repository.VideoQualitySettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import me.tatarka.inject.annotations.Inject
import kotlin.time.Clock

@AppScope
@Inject
public open class PlayerSettingsRepositoryImpl(
    public val dataStore: DataStore<AppPreferences>,
    public val watchHistoryDao: ZenithWatchHistoryDao,
    public val themeSettingsDelegateLazy: () -> ThemeSettingsDelegate,
    private val googleDriveManagerLazy: () -> GoogleDriveManager,
    public val applicationScope: CoroutineScope,
    public val appDispatchers: AppDispatchers,
    public val vapourSynthProber: VapourSynthEnvironmentProber? = null,
    public val preferencesStore: DataStorePreferencesStore = DataStorePreferencesStore(dataStore, applicationScope, appDispatchers),
    private val playbackDelegate: PlaybackSettingsRepository = PlaybackSettingsRepositoryImpl(preferencesStore),
    private val videoQualityDelegate: VideoQualitySettingsRepository = VideoQualitySettingsRepositoryImpl(
        preferencesStore,
        vapourSynthProber,
        applicationScope,
        appDispatchers,
    ),
    private val audioDelegate: AudioSettingsRepository = AudioSettingsRepositoryImpl(preferencesStore),
    private val subtitleDelegate: SubtitleSettingsRepository = SubtitleSettingsRepositoryImpl(preferencesStore),
    private val networkDelegate: NetworkSettingsRepository = NetworkSettingsRepositoryImpl(preferencesStore),
    private val appearanceDelegate: AppearanceSettingsRepository = AppearanceSettingsRepositoryImpl(preferencesStore),
    private val sourceDelegate: SourceSettingsRepository = SourceSettingsRepositoryImpl(preferencesStore),
    private val feedbackDelegate: FeedbackSettingsRepository = FeedbackSettingsRepositoryImpl(preferencesStore),
) : PlayerSettingsRepository,
    PlaybackSettingsRepository by playbackDelegate,
    VideoQualitySettingsRepository by videoQualityDelegate,
    AudioSettingsRepository by audioDelegate,
    SubtitleSettingsRepository by subtitleDelegate,
    NetworkSettingsRepository by networkDelegate,
    AppearanceSettingsRepository by appearanceDelegate,
    SourceSettingsRepository by sourceDelegate,
    FeedbackSettingsRepository by feedbackDelegate {
    private val logger = Logger.withTag("PlayerSettingsRepositoryImpl")
    public val preferences: StateFlow<AppPreferences> get() = preferencesStore.preferences
    private var isRestoring: Boolean = false
    private var syncJob: Job? = null

    init {
        preferencesStore.onMutated = { triggerSync() }
        applicationScope.launch(appDispatchers.io) {
            runCatching {
                googleDriveManagerLazy().setPlayerSettingsRepository { this@PlayerSettingsRepositoryImpl }
            }.let { }
        }
        checkVapourSynthEnvironment()
    }

    override suspend fun savePosition(
        animeId: Int,
        episodeNumber: Int,
        position: Long,
    ) {
        if (position <= 0) return
        val now = Clock.System.now().toEpochMilliseconds()
        val entity = watchHistoryDao.getWatchHistory(animeId.toString(), episodeNumber)
        if (entity != null) {
            watchHistoryDao.insertWatchHistory(entity.copy(position = position, timestamp = now))
        } else {
            watchHistoryDao.insertWatchHistory(
                WatchHistoryEntity(
                    animeId = animeId,
                    episodeNumber = episodeNumber,
                    position = position,
                    duration = 0,
                    timestamp = now,
                ),
            )
        }
    }

    override suspend fun getPosition(
        animeId: Int,
        episodeNumber: Int,
    ): Long = watchHistoryDao.getWatchHistory(animeId.toString(), episodeNumber)?.position ?: 0L

    override suspend fun saveDuration(
        animeId: Int,
        episodeNumber: Int,
        duration: Long,
    ) {
        if (duration <= 0) return
        val now = Clock.System.now().toEpochMilliseconds()
        val entity = watchHistoryDao.getWatchHistory(animeId.toString(), episodeNumber)
        if (entity != null) {
            watchHistoryDao.insertWatchHistory(entity.copy(duration = duration, timestamp = now))
        } else {
            watchHistoryDao.insertWatchHistory(
                WatchHistoryEntity(
                    animeId = animeId,
                    episodeNumber = episodeNumber,
                    position = 0,
                    duration = duration,
                    timestamp = now,
                ),
            )
        }
    }

    override suspend fun getDuration(
        animeId: Int,
        episodeNumber: Int,
    ): Long = watchHistoryDao.getWatchHistory(animeId.toString(), episodeNumber)?.duration ?: 0L

    override fun savePositionAsync(
        animeId: Int,
        episodeNumber: Int,
        position: Long,
    ) {
        applicationScope.launch(appDispatchers.io) { savePosition(animeId, episodeNumber, position) }
    }

    override fun savePositionAsync(
        animeId: Int,
        episodeNumber: Int,
        position: Long,
        duration: Long,
    ) {
        if (position <= 0) return
        applicationScope.launch(appDispatchers.io) {
            val now = Clock.System.now().toEpochMilliseconds()
            val entity = watchHistoryDao.getWatchHistory(animeId.toString(), episodeNumber)
            if (entity != null) {
                watchHistoryDao.insertWatchHistory(entity.copy(position = position, duration = duration, timestamp = now))
            } else {
                watchHistoryDao.insertWatchHistory(
                    WatchHistoryEntity(
                        animeId = animeId,
                        episodeNumber = episodeNumber,
                        position = position,
                        duration = duration,
                        timestamp = now,
                    ),
                )
            }
        }
    }

    override suspend fun getLastWatchedEpisode(animeId: Int): Int? = watchHistoryDao.getLastWatchedEpisode(animeId.toString())

    override fun getAllWatchedPositions(animeId: Int): Flow<Map<Int, Long>> =
        watchHistoryDao.getAllWatchHistoryForAnime(animeId.toString()).map { list ->
            list.associate { it.episodeNumber to it.position }
        }

    override fun getAllEpisodeDurations(animeId: Int): Flow<Map<Int, Long>> =
        watchHistoryDao.getAllWatchHistoryForAnime(animeId.toString()).map { list ->
            list.associate { it.episodeNumber to it.duration }
        }

    override fun triggerSync() {
        if (isRestoring) return
        syncJob?.cancel()
        syncJob = applicationScope.launch(appDispatchers.io) {
            delay(1500L)
            val driveManager = googleDriveManagerLazy()
            try {
                driveManager.syncBookmarks()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.w(e) { "PlayerSettingsRepositoryImpl: auto-sync bookmarks failed" }
            }
            try {
                driveManager.uploadSettings(getSettingsAsDto())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.w(e) { "PlayerSettingsRepositoryImpl: auto-sync upload settings failed" }
            }
        }
    }

    override suspend fun getSettingsAsDto(): SettingsDto {
        val prefs = preferencesStore.preferences.value
        val theme = themeSettingsDelegateLazy()
        val allHistory = watchHistoryDao.getAllWatchHistory().firstOrNull().orEmpty()
        return SettingsDto(
            themeMode = theme.themeMode.value.name,
            amoledMode = theme.isAmoledMode.value,
            darkModeConfig = theme.darkModeConfig.value.name,
            immersiveMode = theme.isImmersiveModeEnabled.value,
            playbackMode = prefs.playback.playbackMode.name,
            skipType = prefs.playback.skipType,
            skipProvider = prefs.sources.skipProvider,
            skipStep = prefs.playback.skipStep,
            seekStep = prefs.playback.seekStep,
            skipOpeningEnabled = prefs.playback.skipOpeningEnabled,
            skipEndingEnabled = prefs.playback.skipEndingEnabled,
            posterProvider = prefs.sources.posterProvider,
            sourceProvider = prefs.sources.sourceProvider,
            activeStreamingSources = prefs.sources.activeStreamingSources,
            activePosters = prefs.sources.activePosters,
            activeSkipProviders = prefs.sources.activeSkipProviders,
            activeSubtitleProviders = prefs.subtitles.activeSubtitleProviders,
            posterFallbackOrder = prefs.sources.posterFallbackOrder,
            skipFallbackOrder = prefs.sources.skipFallbackOrder,
            subtitleFallbackOrder = prefs.subtitles.subtitleFallbackOrder,
            sourceFallbackOrder = prefs.sources.sourceFallbackOrder,
            metadataProvider = prefs.sources.metadataProvider,
            balancerProvider = prefs.sources.balancerProvider,
            filterGarbagePlayers = prefs.playback.filterGarbagePlayers,
            userAgent = prefs.network.userAgent,
            isLegalAccepted = prefs.playback.isLegalAccepted,
            maxRating = prefs.playback.maxRating,
            showHentai = prefs.playback.showHentai,
            isAdultConfirmed = prefs.playback.isAdultConfirmed,
            playerHorizontalOnly = prefs.playback.playerHorizontalOnly,
            autoPipEnabled = prefs.playback.autoPipEnabled,
            gestureBrightnessEnabled = prefs.playback.gestureBrightnessEnabled,
            gestureVolumeEnabled = prefs.playback.gestureVolumeEnabled,
            gestureSeekEnabled = prefs.playback.gestureSeekEnabled,
            gestureSeekDragEnabled = prefs.playback.gestureSeekDragEnabled,
            gestureSeekDoubleTapEnabled = prefs.playback.gestureSeekDoubleTapEnabled,
            gestureHoldRequired = prefs.playback.gestureHoldRequired,
            appIcon = theme.appIcon.value,
            isDynamicIconColorEnabled = theme.isDynamicIconColorEnabled.value,
            showSkipSegmentsOnTimeline = prefs.playback.showSkipSegmentsOnTimeline,
            playbackSpeed = prefs.playback.playbackSpeed,
            proxyEnabled = prefs.network.proxyEnabled,
            proxyHost = prefs.network.proxyHost,
            proxyPort = prefs.network.proxyPort,
            proxyUsername = prefs.network.proxyUsername,
            proxyPassword = prefs.network.proxyPassword,
            proxyType = prefs.network.proxyType,
            activeTorrentSources = prefs.sources.activeTorrentSources,
            maxCacheSize = prefs.playback.maxCacheSize,
            preloadNextEpisode = prefs.playback.preloadNextEpisode,
            defaultShaders = prefs.videoQuality.defaultShaders,
            anime4kStrength = prefs.videoQuality.anime4kStrength,
            hdrExposure = prefs.videoQuality.hdrExposure,
            hdrContrast = prefs.videoQuality.hdrContrast,
            anime4kType = prefs.videoQuality.anime4kType,
            anime4kMode = prefs.videoQuality.anime4kMode,
            anime4kDarken = prefs.videoQuality.anime4kDarken,
            anime4kThin = prefs.videoQuality.anime4kThin,
            anime4kDeblur = prefs.videoQuality.anime4kDeblur,
            krigBilateralEnabled = prefs.videoQuality.krigBilateralEnabled,
            casSharpenEnabled = prefs.videoQuality.casSharpenEnabled,
            debandingEnabled = prefs.videoQuality.debandingEnabled,
            decoderType = prefs.videoQuality.decoderType,
            brightnessVal = prefs.videoQuality.brightnessVal,
            saturationVal = prefs.videoQuality.saturationVal,
            contrastVal = prefs.videoQuality.contrastVal,
            gammaVal = prefs.videoQuality.gammaVal,
            hueVal = prefs.videoQuality.hueVal,
            sharpnessVal = prefs.videoQuality.sharpnessVal,
            colorPreset = prefs.videoQuality.colorPreset,
            defaultBookmarkTab = prefs.playback.defaultBookmarkTab,
            watchHistory = allHistory.map {
                WatchHistoryDto(
                    animeId = it.animeId,
                    episodeNumber = it.episodeNumber,
                    position = it.position,
                    duration = it.duration,
                    timestamp = it.timestamp,
                )
            },
            updatedAt = Clock.System.now().toEpochMilliseconds(),
        )
    }

    override suspend fun updateFromDto(dto: SettingsDto) {
        isRestoring = true
        try {
            val theme = themeSettingsDelegateLazy()
            val parsedTheme = runCatching { ThemeMode.valueOf(dto.themeMode) }.getOrNull()
            if (parsedTheme != null) theme.setThemeMode(parsedTheme)
            theme.setAmoledMode(dto.amoledMode)
            val parsedDarkMode = runCatching { DarkModeConfig.valueOf(dto.darkModeConfig) }.getOrNull()
            if (parsedDarkMode != null) theme.setDarkModeConfig(parsedDarkMode)
            theme.setImmersiveModeEnabled(dto.immersiveMode)
            if (dto.appIcon.isNotBlank()) theme.setAppIcon(dto.appIcon)
            theme.setDynamicIconColorEnabled(dto.isDynamicIconColorEnabled)

            val parsedPlaybackMode = runCatching { PlaybackMode.valueOf(dto.playbackMode) }.getOrDefault(PlaybackMode.STREAMING)

            preferencesStore.updatePreferences { current ->
                current.copy(
                    playback = current.playback.copy(
                        playbackMode = parsedPlaybackMode,
                        skipType = dto.skipType,
                        skipStep = dto.skipStep,
                        seekStep = dto.seekStep,
                        skipOpeningEnabled = dto.skipOpeningEnabled,
                        skipEndingEnabled = dto.skipEndingEnabled,
                        filterGarbagePlayers = dto.filterGarbagePlayers,
                        isLegalAccepted = dto.isLegalAccepted,
                        maxRating = dto.maxRating,
                        showHentai = dto.showHentai,
                        isAdultConfirmed = dto.isAdultConfirmed,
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
                    ),
                    videoQuality = current.videoQuality.copy(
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
                    ),
                    subtitles = current.subtitles.copy(
                        activeSubtitleProviders = dto.activeSubtitleProviders,
                        subtitleFallbackOrder = dto.subtitleFallbackOrder,
                    ),
                    network = current.network.copy(
                        userAgent = dto.userAgent,
                        proxyEnabled = dto.proxyEnabled,
                        proxyHost = dto.proxyHost,
                        proxyPort = dto.proxyPort,
                        proxyUsername = dto.proxyUsername,
                        proxyPassword = dto.proxyPassword,
                        proxyType = dto.proxyType,
                    ),
                    sources = current.sources.copy(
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
                    ),
                )
            }

            if (dto.watchHistory.isNotEmpty()) {
                dto.watchHistory.forEach { item ->
                    watchHistoryDao.insertWatchHistory(
                        WatchHistoryEntity(
                            animeId = item.animeId,
                            episodeNumber = item.episodeNumber,
                            position = item.position,
                            duration = item.duration,
                            timestamp = item.timestamp,
                        ),
                    )
                }
            }
        } finally {
            isRestoring = false
        }
    }
}
