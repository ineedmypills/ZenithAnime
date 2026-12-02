package com.pilldev.zenith.feature.player.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AnimeSkipManager
import com.pilldev.zenith.domain.repository.AuthRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.TorrentClient
import com.pilldev.zenith.domain.usecase.player.GroupSourcesUseCase
import com.pilldev.zenith.domain.usecase.player.ResolveEpisodeUrlUseCase
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet
import me.tatarka.inject.annotations.Inject

public class PlayerStoreFactory
    @Inject
    constructor(
        private val storeFactory: StoreFactory,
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
    ) {
        public fun create(): PlayerStore =
            object :
                PlayerStore,
                Store<PlayerStore.Intent, PlayerStore.State, PlayerStore.Label> by storeFactory.create(
                    name = "PlayerStore",
                    initialState = PlayerStore.State(),
                    bootstrapper = SimpleBootstrapper(Unit),
                    executorFactory = {
                        PlayerExecutor(
                            repository = repository,
                            authManager = authManager,
                            playerSettingsManager = playerSettingsManager,
                            torrentEngine = torrentEngine,
                            groupSourcesUseCase = groupSourcesUseCase,
                            resolveEpisodeUrlUseCase = resolveEpisodeUrlUseCase,
                            animeSkipManager = animeSkipManager,
                            downloadRepository = downloadRepository,
                            appDispatchers = appDispatchers,
                            subtitleRepository = subtitleRepository,
                            providerRegistry = providerRegistry,
                        )
                    },
                    reducer = ReducerImpl,
                ) {}

        private object ReducerImpl : Reducer<PlayerStore.State, PlayerMessage> {
            override fun PlayerStore.State.reduce(msg: PlayerMessage): PlayerStore.State =
                when (msg) {
                    is PlayerMessage.SetMetadata ->
                        copy(
                            animeId = msg.animeId,
                            animeName = msg.animeName,
                            russianName = msg.russianName,
                            kind = msg.kind,
                            status = msg.status,
                            totalEpisodes = msg.totalEpisodes,
                            episodesAired = msg.episodesAired,
                            isTestMode = msg.isTestMode,
                            videoUrl = msg.videoUrl,
                        )
                    is PlayerMessage.SetLoading -> copy(isLoading = msg.isLoading)
                    is PlayerMessage.SetMalId -> copy(malId = msg.malId)
                    is PlayerMessage.SetSources ->
                        copy(
                            playbackMode = msg.playbackMode,
                            translationGroups = msg.translationGroups.toImmutableList(),
                            torrentSources = msg.torrentSources.toImmutableList(),
                            isLoading = msg.isLoading,
                        )
                    is PlayerMessage.SetTorrentMetrics ->
                        copy(
                            torrentPhase = msg.phase,
                            torrentProgress = msg.progress,
                            torrentDownloadSpeed = msg.downloadSpeed,
                            torrentActivePeers = msg.activePeers,
                            torrentPieceMap = msg.pieceMap.toImmutableMap(),
                        )
                    is PlayerMessage.SetSelectedSource -> {
                        val clearCache = msg.translation != selectedTranslation || msg.player != selectedPlayer
                        copy(
                            selectedTranslation = msg.translation,
                            selectedPlayer = msg.player,
                            episodes = msg.episodes.toImmutableList(),
                            currentEpisodeNumber = msg.currentEpisodeNumber,
                            resolvedUrlsCache = if (clearCache) persistentMapOf() else resolvedUrlsCache,
                            preloadingEpisodes = if (clearCache) persistentSetOf() else preloadingEpisodes,
                            failedPreloads = if (clearCache) persistentSetOf() else failedPreloads,
                        )
                    }
                    is PlayerMessage.SetResolvedUrl ->
                        copy(
                            resolvedUrl = msg.resolvedUrl,
                            resolvedQualities = msg.resolvedQualities.toImmutableMap(),
                            resolvedResolution = msg.resolvedResolution,
                            resolvedHeaders = msg.resolvedHeaders.toImmutableMap(),
                            error = msg.error,
                            isResolving = msg.isResolving,
                            startPositionMs = msg.startPositionMs,
                        )
                    is PlayerMessage.SetResolving -> copy(isResolving = msg.isResolving)
                    is PlayerMessage.SetError -> copy(error = msg.error, isResolving = msg.isResolving)
                    is PlayerMessage.SetSkipTimes -> copy(skipTimes = msg.skipTimes.toImmutableList())
                    is PlayerMessage.SetPreloading ->
                        copy(
                            preloadingEpisodes =
                                if (msg.isPreloading) {
                                    (preloadingEpisodes + msg.episodeNumber).toImmutableSet()
                                } else {
                                    (preloadingEpisodes - msg.episodeNumber).toImmutableSet()
                                },
                        )
                    is PlayerMessage.AddResolvedUrlToCache ->
                        copy(
                            resolvedUrlsCache = (resolvedUrlsCache + (msg.episodeNumber to msg.preloadedUrl)).toImmutableMap(),
                        )
                    is PlayerMessage.AddPreloadFailure ->
                        copy(
                            failedPreloads = (failedPreloads + msg.episodeNumber).toImmutableSet(),
                        )
                    is PlayerMessage.SetExternalSubtitles ->
                        copy(
                            externalSubtitles = msg.subtitles.toImmutableList(),
                            isSearchingSubtitles = msg.isSearching,
                        )
                    is PlayerMessage.SetLoadingExternalSubtitle ->
                        copy(
                            loadingSubtitleFileId = msg.fileId,
                        )
                    is PlayerMessage.SetWatchedProgress ->
                        copy(
                            watchedPositions = msg.watchedPositions.toImmutableMap(),
                            episodeDurations = msg.episodeDurations.toImmutableMap(),
                        )
                    is PlayerMessage.SetAnimeCompleted ->
                        copy(
                            isAnimeCompleted = msg.isCompleted,
                        )
                    is PlayerMessage.SetAnime4kConfig ->
                        copy(
                            anime4kConfig = msg.config,
                        )
                    is PlayerMessage.SetProviderAvailability ->
                        copy(
                            hasSubtitleProvider = msg.hasSubtitles,
                            hasSkipTimingsProvider = msg.hasSkipTimings,
                        )
                }
        }
    }
