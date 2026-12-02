package com.pilldev.zenith.feature.player.store

import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AnimeSkipManager
import com.pilldev.zenith.domain.repository.AuthRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.TorrentClient
import com.pilldev.zenith.domain.usecase.player.GroupSourcesUseCase
import com.pilldev.zenith.domain.usecase.player.ResolveEpisodeUrlUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

internal class PlayerExecutor(
    private val repository: AnimeRepository,
    private val authManager: AuthRepository,
    private val playerSettingsManager: PlayerSettingsRepository,
    private val torrentEngine: TorrentClient,
    private val groupSourcesUseCase: GroupSourcesUseCase,
    private val resolveEpisodeUrlUseCase: ResolveEpisodeUrlUseCase,
    private val animeSkipManager: AnimeSkipManager,
    private val downloadRepository: com.pilldev.zenith.domain.repository.DownloadRepository,
    private val appDispatchers: com.pilldev.zenith.domain.repository.AppDispatchers,
    private val subtitleRepository: com.pilldev.zenith.domain.repository.SubtitleRepository? = null,
    private val providerRegistry: com.pilldev.zenith.domain.repository.ProviderRegistry? = null,
) : CoroutineExecutor<PlayerStore.Intent, Unit, PlayerStore.State, PlayerMessage, PlayerStore.Label>(
        mainContext = appDispatchers.main,
    ) {
    private val torrentHandler = PlayerTorrentHandler(torrentEngine, appDispatchers.io)
    private val sourceLoader =
        PlayerSourceLoader(
            repository = repository,
            authManager = authManager,
            playerSettingsManager = playerSettingsManager,
            groupSourcesUseCase = groupSourcesUseCase,
            resolveEpisodeUrlUseCase = resolveEpisodeUrlUseCase,
            downloadRepository = downloadRepository,
            ioDispatcher = appDispatchers.io,
            torrentHandler = torrentHandler,
        )

    private val activeAnimeIdFlow = MutableStateFlow<Int?>(null)
    private var lastSavedMark = TimeSource.Monotonic.markNow() - 10.seconds

    override fun executeAction(action: Unit) {
        torrentHandler.observeTorrentMetrics(scope, ::dispatch)
        providerRegistry?.let { registry ->
            scope.launch {
                registry.availability.collect { avail ->
                    dispatch(
                        PlayerMessage.SetProviderAvailability(
                            hasSubtitles = avail.hasSubtitles,
                            hasSkipTimings = avail.hasSkipTimings,
                        ),
                    )
                }
            }
        }
        scope.launch {
            activeAnimeIdFlow
                .filterNotNull()
                .distinctUntilChanged()
                .collectLatest { animeId ->
                    combine(
                        playerSettingsManager.getAllWatchedPositions(animeId),
                        playerSettingsManager.getAllEpisodeDurations(animeId),
                    ) { positions, durations ->
                        PlayerMessage.SetWatchedProgress(positions, durations)
                    }.collect { msg ->
                        dispatch(msg)
                    }
                }
        }
    }

    override fun executeIntent(intent: PlayerStore.Intent) {
        when (intent) {
            is PlayerStore.Intent.PreloadEpisode ->
                sourceLoader.preloadEpisode(intent.episodeNumber, scope, ::state, ::dispatch)
            is PlayerStore.Intent.LoadSources -> {
                observeWatchProgress(intent.animeId)
                sourceLoader.loadSources(intent, scope, ::state, ::dispatch, ::publish)
            }
            is PlayerStore.Intent.SelectTranslation ->
                sourceLoader.selectTranslation(intent.translation, scope, ::state, ::dispatch, ::publish, intent.currentPositionMs)
            is PlayerStore.Intent.SelectPlayer ->
                sourceLoader.selectPlayer(intent.player, scope, ::state, ::dispatch, ::publish, intent.currentPositionMs)
            is PlayerStore.Intent.SelectEpisode -> {
                dispatch(PlayerMessage.SetAnimeCompleted(false))
                sourceLoader.selectEpisode(intent.episodeNumber, scope, ::state, ::dispatch, ::publish)
            }
            is PlayerStore.Intent.ChangeQuality ->
                changeQuality(intent.resolution, intent.url, intent.currentPositionMs)
            is PlayerStore.Intent.ReplayCurrentEpisode ->
                replayCurrentEpisode()
            is PlayerStore.Intent.DismissCompletionOverlay ->
                dispatch(PlayerMessage.SetAnimeCompleted(false))
            is PlayerStore.Intent.CompleteAnime ->
                dispatch(PlayerMessage.SetAnimeCompleted(true))
            is PlayerStore.Intent.SelectTorrent ->
                sourceLoader.selectPlayer(intent.source, scope, ::state, ::dispatch, ::publish)
            is PlayerStore.Intent.OnUrlHandled ->
                dispatch(
                    PlayerMessage.SetResolvedUrl(
                        resolvedUrl = null,
                        resolvedQualities = state().resolvedQualities,
                        resolvedResolution = state().resolvedResolution,
                        resolvedHeaders = state().resolvedHeaders,
                        error = state().error,
                        isResolving = state().isResolving,
                        startPositionMs = 0L,
                    ),
                )
            is PlayerStore.Intent.OnError ->
                dispatch(PlayerMessage.SetError(intent.message, false))
            is PlayerStore.Intent.Retry ->
                retryLastResolution()
            is PlayerStore.Intent.DismissError ->
                dispatch(PlayerMessage.SetError(null, state().isResolving))
            is PlayerStore.Intent.FetchSkipTimes ->
                fetchSkipTimes(intent.durationMs)
            is PlayerStore.Intent.UpdatePosition -> updatePosition(intent)
            is PlayerStore.Intent.UpdateAnime4kConfig -> dispatch(PlayerMessage.SetAnime4kConfig(intent.config))
            is PlayerStore.Intent.SaveWatchedPosition ->
                saveWatchedPosition(intent.animeId, intent.episodeNumber, intent.position, intent.duration)
            is PlayerStore.Intent.SearchExternalSubtitles ->
                searchExternalSubtitles(intent.query, intent.languages)
            is PlayerStore.Intent.LoadExternalSubtitle ->
                loadExternalSubtitle(intent.fileId, intent.releaseName)
        }
    }

    private fun saveWatchedPosition(
        animeId: Int,
        episodeNumber: Int,
        position: Long,
        duration: Long,
    ) {
        if (animeId <= 0) return
        scope.launch {
            withContext(appDispatchers.io) {
                playerSettingsManager.savePosition(animeId, episodeNumber, position)
                if (duration > 0) {
                    playerSettingsManager.saveDuration(animeId, episodeNumber, duration)
                }
            }
        }
    }

    private fun updatePosition(intent: PlayerStore.Intent.UpdatePosition) {
        val st = state()
        val elapsed = lastSavedMark.elapsedNow()

        // Throttling: Save every 5 seconds, or immediately if paused/ended
        if (st.animeId > 0 && (intent.isPausedOrEnded || elapsed >= 5.seconds)) {
            lastSavedMark = TimeSource.Monotonic.markNow()
            scope.launch {
                withContext(appDispatchers.io) {
                    playerSettingsManager.savePosition(st.animeId, st.currentEpisodeNumber, intent.position)
                    if (intent.duration > 0) {
                        playerSettingsManager.saveDuration(st.animeId, st.currentEpisodeNumber, intent.duration)
                    }
                }
            }
        }

        if (playerSettingsManager.preloadNextEpisode.value &&
            intent.duration > 0L &&
            intent.position >= (intent.duration * 3L) / 4L
        ) {
            val nextEp = st.episodes.find { it.number == st.currentEpisodeNumber + 1 }
            if (nextEp != null &&
                !st.resolvedUrlsCache.containsKey(nextEp.number) &&
                !st.preloadingEpisodes.contains(nextEp.number)
            ) {
                sourceLoader.preloadEpisode(nextEp.number, scope, ::state, ::dispatch)
            }
        }

        // Handle auto-next episode if ended
        if (intent.isPausedOrEnded && intent.duration > 0 && intent.position > 0) {
            val isAutoSkipEnabled = playerSettingsManager.skipType.value == "smart"
            val endingSkip =
                if (isAutoSkipEnabled) {
                    st.skipTimes.find { it.skipType == "ed" || it.skipType == "mixed-ed" }
                } else {
                    null
                }

            val endingStartTimeMs = endingSkip?.interval?.startTime?.let { (it * 1000).toLong() } ?: 0L
            val isRealEnd =
                if (endingStartTimeMs > 0) {
                    intent.position >= endingStartTimeMs
                } else {
                    intent.position >= (intent.duration - 15000L)
                }

            if (isRealEnd) {
                val nextEp = st.episodes.find { it.number == st.currentEpisodeNumber + 1 }
                if (nextEp != null) {
                    dispatch(PlayerMessage.SetAnimeCompleted(false))
                    sourceLoader.selectEpisode(nextEp.number, scope, ::state, ::dispatch, ::publish)
                } else {
                    dispatch(PlayerMessage.SetAnimeCompleted(true))
                }
            }
        }
    }

    private fun fetchSkipTimes(durationMs: Long) {
        val malId = state().malId ?: 0
        val animeId = state().animeId
        if (animeId <= 0) return
        val ep = state().currentEpisodeNumber
        scope.launch {
            val skipTimes =
                withContext(appDispatchers.io) {
                    animeSkipManager.getSkipTimes(
                        malId = malId,
                        episodeNumber = ep,
                        episodeLength = durationMs / 1000.0,
                        animeId = animeId,
                        translationName = state().selectedTranslation?.name,
                    )
                }
            dispatch(PlayerMessage.SetSkipTimes(skipTimes))
        }
    }

    private fun changeQuality(
        resolution: String,
        url: String,
        currentPositionMs: Long,
    ) {
        val targetPos = if (currentPositionMs > 0L) currentPositionMs else state().startPositionMs
        dispatch(
            PlayerMessage.SetResolvedUrl(
                resolvedUrl = url,
                resolvedQualities = state().resolvedQualities,
                resolvedResolution = resolution,
                resolvedHeaders = state().resolvedHeaders,
                error = state().error,
                isResolving = state().isResolving,
                startPositionMs = targetPos,
            ),
        )
        publish(PlayerStore.Label.PlayUrl(url, state().animeId, state().currentEpisodeNumber))
    }

    private fun replayCurrentEpisode() {
        val currentUrl = state().resolvedUrl ?: return
        dispatch(
            PlayerMessage.SetResolvedUrl(
                resolvedUrl = currentUrl,
                resolvedQualities = state().resolvedQualities,
                resolvedResolution = state().resolvedResolution,
                resolvedHeaders = state().resolvedHeaders,
                error = state().error,
                isResolving = false,
                startPositionMs = 0L,
            ),
        )
    }

    private fun observeWatchProgress(animeId: Int) {
        activeAnimeIdFlow.value = animeId
    }

    private fun retryLastResolution() {
        val st = state()
        val player = st.selectedPlayer
        if (player == null || !st.videoUrl.isNullOrBlank()) {
            sourceLoader.loadSources(
                PlayerStore.Intent.LoadSources(
                    animeId = st.animeId,
                    animeName = st.animeName,
                    russianName = st.russianName,
                    initialEpisode = st.currentEpisodeNumber,
                    kind = st.kind,
                    status = st.status,
                    totalEpisodes = st.totalEpisodes,
                    episodesAired = st.episodesAired,
                    isTestMode = st.isTestMode,
                    videoUrl = st.videoUrl,
                ),
                scope = scope,
                state = ::state,
                dispatch = ::dispatch,
                publish = ::publish,
            )
            return
        }
        val episode = player.episodes.find { it.number == st.currentEpisodeNumber } ?: return
        dispatch(
            PlayerMessage.SetResolvedUrl(
                resolvedUrl = null,
                resolvedQualities = st.resolvedQualities,
                resolvedResolution = st.resolvedResolution,
                resolvedHeaders = st.resolvedHeaders,
                error = null,
                isResolving = st.isResolving,
            ),
        )
        sourceLoader.resolveEpisodeUrl(
            url = episode.url,
            episodeNumber = episode.number,
            providerId = player.providerId,
            scope = scope,
            state = ::state,
            dispatch = ::dispatch,
            publish = ::publish,
        )
    }

    private fun searchExternalSubtitles(
        query: String?,
        languages: String
    ) {
        val subRepo = subtitleRepository ?: return
        val effectiveQuery = query ?: state().animeName.ifBlank { state().russianName ?: "" }
        if (effectiveQuery.isBlank()) return
        val ep = state().currentEpisodeNumber
        dispatch(PlayerMessage.SetExternalSubtitles(emptyList(), isSearching = true))
        scope.launch {
            val results = withContext(appDispatchers.io) {
                subRepo.searchSubtitles(
                    query = effectiveQuery,
                    languages = languages,
                    episodeNumber = ep,
                )
            }
            dispatch(PlayerMessage.SetExternalSubtitles(results, isSearching = false))
        }
    }

    private fun loadExternalSubtitle(
        fileId: Long,
        releaseName: String
    ) {
        val subRepo = subtitleRepository ?: return
        dispatch(PlayerMessage.SetLoadingExternalSubtitle(fileId))
        scope.launch {
            val link = withContext(appDispatchers.io) {
                subRepo.getDownloadLink(fileId)
            }
            dispatch(PlayerMessage.SetLoadingExternalSubtitle(null))
            if (link != null) {
                publish(PlayerStore.Label.AddExternalSubtitle(url = link, title = releaseName))
            }
        }
    }

    override fun dispose() {
        sourceLoader.cancelAll()
        super.dispose()
    }
}
