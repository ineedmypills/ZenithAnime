package com.pilldev.zenith.feature.details.store

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.AuthRepository
import com.pilldev.zenith.domain.repository.BookmarkRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.usecase.anime.FullDetailsResult
import com.pilldev.zenith.domain.usecase.anime.GetAnimeFullDetailsUseCase
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.ui.theme.PaletteCache
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject

public data class DetailsStoreFactoryDeps
    @Inject
    constructor(
        val getAnimeFullDetailsUseCase: GetAnimeFullDetailsUseCase,
        val bookmarkRepository: BookmarkRepository,
        val providerRegistry: com.pilldev.zenith.domain.repository.ProviderRegistry? = null,
        val animeRepository: AnimeRepository? = null,
    )

public class DetailsStoreFactory
    @Inject
    constructor(
        private val storeFactory: StoreFactory,
        private val deps: DetailsStoreFactoryDeps,
        private val authRepository: AuthRepository,
        private val playerSettings: PlayerSettingsRepository,
        public val paletteCache: PaletteCache,
        private val appDispatchers: AppDispatchers,
    ) {
        public fun create(): DetailsStore =
            object :
                DetailsStore,
                Store<DetailsStore.Intent, DetailsStore.State, DetailsStore.Label> by storeFactory.create(
                    name = "DetailsStore",
                    initialState = DetailsStore.State(),
                    bootstrapper = SimpleBootstrapper(Unit),
                    executorFactory = ::ExecutorImpl,
                    reducer = DetailsReducer,
                ) {}

        private inner class ExecutorImpl :
            CoroutineExecutor<DetailsStore.Intent, Unit, DetailsStore.State, DetailsMessage, DetailsStore.Label>(
                mainContext = appDispatchers.main,
            ) {
            private var observeBookmarkJob: Job? = null
            private var observeSettingsJob: Job? = null
            private var observePlaybackModeJob: Job? = null
            private var loadDetailsJob: Job? = null
            private var loadTorrentsJob: Job? = null

            override fun executeAction(action: Unit) {
                deps.providerRegistry?.let { registry ->
                    scope.launch {
                        combine(
                            registry.providers,
                            playerSettings.playbackMode,
                        ) { providers, mode ->
                            when (mode) {
                                PlaybackMode.STREAMING -> providers.any { com.pilldev.zenith.provider.model.ProviderCapability.MEDIA_SOURCE in it.manifest.capabilities }
                                PlaybackMode.TORRENTS -> providers.any { com.pilldev.zenith.provider.model.ProviderCapability.TORRENT_SOURCE in it.manifest.capabilities }
                            }
                        }.collect { hasVideo ->
                            dispatch(DetailsMessage.SetHasVideoProvider(hasVideo))
                        }
                    }
                }
                observePlaybackModeJob?.cancel()
                observePlaybackModeJob =
                    scope.launch {
                        playerSettings.playbackMode.collect { mode ->
                            dispatch(DetailsMessage.SetPlaybackMode(mode))
                            if (mode == PlaybackMode.TORRENTS) {
                                loadTorrentReleases()
                            }
                        }
                    }
            }

            override fun executeIntent(intent: DetailsStore.Intent) {
                when (intent) {
                    is DetailsStore.Intent.LoadDetails -> {
                        val existingAnime = state().anime
                        if (existingAnime != null && existingAnime.id != intent.animeId) {
                            dispatch(DetailsMessage.ResetForNewAnime)
                        }
                        if (intent.previewAnime != null) {
                            dispatch(DetailsMessage.SetAnime(intent.previewAnime))
                            if (playerSettings.playbackMode.value == PlaybackMode.TORRENTS) {
                                loadTorrentReleases(intent.previewAnime)
                            }
                        }
                        val initialPoster = intent.previewPoster ?: intent.previewAnime?.displayPoster
                        if (!initialPoster.isNullOrBlank()) {
                            dispatch(DetailsMessage.SetResolvedPoster(initialPoster, null))
                            val cachedColor = paletteCache.getColorArgb(null, initialPoster)
                            if (cachedColor != null) {
                                dispatch(DetailsMessage.SetImmersiveColor(cachedColor))
                            } else {
                                scope.launch {
                                    val calculated = paletteCache.getOrCalculateColorArgb(null, initialPoster)
                                    if (calculated != null) {
                                        dispatch(DetailsMessage.SetImmersiveColor(calculated))
                                    }
                                }
                            }
                        }
                        loadDetails(intent.animeId, intent.previewAnime)
                        startObservingBookmark(intent.animeId)
                        startObservingSettings(intent.animeId)
                    }

                    is DetailsStore.Intent.UpdateImmersiveColor -> {
                        paletteCache.setColor(intent.posterUrl, intent.color)
                        if (state().immersiveColor == null) {
                            dispatch(DetailsMessage.SetImmersiveColor(intent.color))
                        }
                    }

                    is DetailsStore.Intent.UpdateBookmarkStatus -> {
                        updateBookmarkStatus(intent.anime, intent.status)
                    }

                    is DetailsStore.Intent.SelectTorrentRelease -> {
                        dispatch(DetailsMessage.SetSelectedTorrentRelease(intent.release))
                    }

                    is DetailsStore.Intent.PlayTorrentEpisode -> {
                        scope.launch {
                            withContext(appDispatchers.io) {
                                authRepository.saveLastPlayer(intent.anime.id, intent.release.name)
                            }
                            publish(
                                DetailsStore.Label.PlayEpisode(
                                    anime = intent.anime,
                                    episodeNumber = intent.episodeNumber,
                                    releaseName = intent.release.name,
                                ),
                            )
                        }
                    }

                    is DetailsStore.Intent.DismissFeedbackPrompt -> {
                        scope.launch(appDispatchers.io) {
                            playerSettings.recordFeedbackPromptDismissed()
                        }
                    }

                    is DetailsStore.Intent.PostponeFeedbackPrompt -> {
                        scope.launch(appDispatchers.io) {
                            playerSettings.postponeFeedback(intent.days)
                        }
                    }

                    is DetailsStore.Intent.DisableFeedbackPrompt -> {
                        scope.launch(appDispatchers.io) {
                            playerSettings.setFeedbackDisabled(true)
                        }
                    }
                }
            }

            private fun startObservingBookmark(animeId: Int) {
                observeBookmarkJob?.cancel()
                observeBookmarkJob =
                    scope.launch {
                        try {
                            deps.bookmarkRepository.observeBookmarks().collect { bookmarks ->
                                val bookmark = bookmarks.find { it.anime.id == animeId }
                                dispatch(
                                    DetailsMessage.SetBookmarkData(
                                        isBookmarked = bookmark != null,
                                        status = bookmark?.status,
                                    ),
                                )
                            }
                        } catch (_: Exception) {
                            loadBookmarkStatusFallback(animeId)
                        }
                    }
            }

            private fun loadBookmarkStatusFallback(animeId: Int) {
                scope.launch {
                    try {
                        val bookmark = withContext(appDispatchers.io) { deps.bookmarkRepository.getBookmark(MediaId(animeId.toString())) }
                        dispatch(
                            DetailsMessage.SetBookmarkData(
                                isBookmarked = bookmark != null,
                                status = bookmark?.status,
                            ),
                        )
                    } catch (_: Exception) {
                        // Ignore bookmark load errors in details screen
                    }
                }
            }

            private fun updateBookmarkStatus(
                anime: Anime,
                status: String?,
            ) {
                scope.launch {
                    try {
                        withContext(appDispatchers.io) {
                            deps.bookmarkRepository.updateBookmark(anime, status)
                        }
                        if (status != null) {
                            val shouldShow = withContext(appDispatchers.io) {
                                playerSettings.recordBookmarkAdded()
                                playerSettings.shouldShowDopamineFeedback()
                            }
                            if (shouldShow) {
                                publish(DetailsStore.Label.ShowFeedbackPrompt)
                                withContext(appDispatchers.io) {
                                    playerSettings.postponeFeedback(14)
                                }
                            }
                        }
                    } catch (_: Exception) {
                        // Ignore bookmark update errors
                    }
                }
            }

            private fun startObservingSettings(animeId: Int) {
                observeSettingsJob?.cancel()
                observeSettingsJob =
                    scope.launch {
                        combine(
                            playerSettings.activePosters,
                            playerSettings.posterFallbackOrder,
                        ) { active, fallback -> active to fallback }
                            .drop(1)
                            .collect {
                                loadDetails(animeId)
                            }
                    }
            }

            private fun loadDetails(
                animeId: Int,
                previewAnime: Anime? = null,
            ) {
                loadDetailsJob?.cancel()
                val activePosters = playerSettings.activePosters.value
                val fallbackOrder = playerSettings.posterFallbackOrder.value
                val activeChain =
                    fallbackOrder.filter { activePosters.contains(it) } +
                        activePosters.filter { !fallbackOrder.contains(it) }
                val referenceAnime = previewAnime ?: state().anime?.takeIf { it.id == animeId }
                val referenceProviderId = sourceCatalogProviderId(referenceAnime)
                val activeMetadataProvider = playerSettings.metadataProvider.value

                if (
                    referenceAnime != null &&
                    referenceProviderId != null &&
                    activeMetadataProvider.isNotBlank() &&
                    !referenceProviderId.equals(activeMetadataProvider, ignoreCase = true)
                ) {
                    // Guard against cross-provider ID collision: keep preview item and only resolve its poster
                    dispatch(DetailsMessage.SetLoading(false))
                    val repo = deps.animeRepository ?: return
                    if (activeChain.isNotEmpty()) {
                        loadDetailsJob =
                            scope.launch {
                                val resolved =
                                    withContext(appDispatchers.io) {
                                        runCatching { repo.resolvePosterWithProvider(referenceAnime, activeChain) }.getOrNull()
                                    }
                                val url = resolved?.url
                                if (!url.isNullOrBlank()) {
                                    dispatch(DetailsMessage.SetResolvedPoster(url, resolved.provider))
                                }
                            }
                    }
                    return
                }

                dispatch(DetailsMessage.SetLoading(true))
                loadDetailsJob =
                    scope.launch {
                        try {
                            deps
                                .getAnimeFullDetailsUseCase(animeId, activeChain)
                                .flowOn(appDispatchers.io)
                                .collect { result ->
                                    when (result) {
                                        is FullDetailsResult.Details -> {
                                            val incomingProvider = sourceCatalogProviderId(result.anime)
                                            if (
                                                referenceProviderId != null &&
                                                incomingProvider != null &&
                                                !referenceProviderId.equals(incomingProvider, ignoreCase = true)
                                            ) {
                                                dispatch(DetailsMessage.SetLoading(false))
                                                return@collect
                                            }
                                            dispatch(DetailsMessage.SetAnime(result.anime))
                                            dispatch(DetailsMessage.SetLoading(false))
                                            if (playerSettings.playbackMode.value == PlaybackMode.TORRENTS) {
                                                loadTorrentReleases(result.anime)
                                            }
                                        }

                                        is FullDetailsResult.MainPoster -> {
                                            val posterUrl = result.url
                                            val provider = result.provider
                                            if (!posterUrl.isNullOrBlank()) {
                                                dispatch(DetailsMessage.SetResolvedPoster(posterUrl, provider))
                                                val cached = paletteCache.getColorArgb(provider, posterUrl)
                                                if (cached != null) {
                                                    dispatch(DetailsMessage.SetImmersiveColor(cached))
                                                } else {
                                                    scope.launch {
                                                        val calculated =
                                                            paletteCache.getOrCalculateColorArgb(provider, posterUrl)
                                                        if (calculated != null) {
                                                            dispatch(DetailsMessage.SetImmersiveColor(calculated))
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        is FullDetailsResult.Related -> {
                                            val filteredRelated =
                                                if (referenceProviderId == null) {
                                                    result.items
                                                } else {
                                                    result.items.filter { relatedItem ->
                                                        val itemProvider = sourceCatalogProviderId(relatedItem.anime)
                                                        itemProvider == null || itemProvider.equals(referenceProviderId, ignoreCase = true)
                                                    }
                                                }
                                            dispatch(DetailsMessage.SetRelated(filteredRelated))
                                        }

                                        is FullDetailsResult.RelatedPosters -> {
                                            dispatch(DetailsMessage.SetRelatedPosters(result.posters))
                                            result.posters.values.forEach { relUrl ->
                                                paletteCache.precalculate(null, relUrl, scope)
                                            }
                                        }

                                        is FullDetailsResult.Error -> {
                                            dispatch(DetailsMessage.SetError(result.message))
                                            dispatch(DetailsMessage.SetLoading(false))
                                        }
                                    }
                                }
                        } catch (e: Exception) {
                            dispatch(DetailsMessage.SetError(e.localizedMessage ?: "Failed to load details"))
                            dispatch(DetailsMessage.SetLoading(false))
                        }
                    }
            }

            private fun loadTorrentReleases(targetAnime: Anime? = null) {
                val anime = targetAnime ?: state().anime ?: return
                val repo = deps.animeRepository ?: return
                loadTorrentsJob?.cancel()
                loadTorrentsJob =
                    scope.launch {
                        dispatch(DetailsMessage.SetTorrentReleases(emptyList(), isLoading = true))
                        try {
                            val result = withContext(appDispatchers.io) {
                                repo.getSources(anime.id, anime.name, anime.russian)
                            }
                            val torrents = result.sources.filter { it.isTorrent }
                            dispatch(DetailsMessage.SetTorrentReleases(torrents, isLoading = false))
                        } catch (e: Exception) {
                            if (e is kotlinx.coroutines.CancellationException) throw e
                            dispatch(DetailsMessage.SetTorrentReleases(emptyList(), isLoading = false))
                        }
                    }
            }
        }

        private companion object {
            private const val SOURCE_CATALOG_PROVIDER_KEY = "zenith:source"

            private fun sourceCatalogProviderId(anime: Anime?): String? =
                anime
                    ?.mediaRef
                    ?.externalIds
                    ?.get(ProviderId(SOURCE_CATALOG_PROVIDER_KEY))
                    ?.takeIf { it.isNotBlank() }
        }
    }
