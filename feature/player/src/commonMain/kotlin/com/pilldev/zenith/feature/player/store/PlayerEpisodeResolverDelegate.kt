package com.pilldev.zenith.feature.player.store

import com.pilldev.zenith.domain.model.ResolutionResult
import com.pilldev.zenith.domain.usecase.player.ResolveEpisodeUrlUseCase
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class PlayerEpisodeResolverDelegate(
    private val resolveEpisodeUrlUseCase: ResolveEpisodeUrlUseCase,
    private val ioDispatcher: CoroutineDispatcher,
    private val torrentHandler: PlayerTorrentHandler,
) {
    private var resolveJob: Job? = null

    internal fun cancel() {
        resolveJob?.cancel()
    }

    internal fun preloadEpisode(
        episodeNumber: Int,
        scope: CoroutineScope,
        state: () -> PlayerStore.State,
        dispatch: (PlayerMessage) -> Unit,
    ) {
        val player = state().selectedPlayer ?: return
        val ep = player.episodes.find { it.number == episodeNumber } ?: return
        if (state().resolvedUrlsCache.containsKey(episodeNumber) ||
            state().preloadingEpisodes.contains(episodeNumber) ||
            state().failedPreloads.contains(episodeNumber)
        ) {
            return
        }
        dispatch(PlayerMessage.SetPreloading(episodeNumber, true))
        scope.launch {
            try {
                val result =
                    withContext(ioDispatcher) {
                        resolveEpisodeUrlUseCase(MediaId(state().animeId.toString()), ep.url, ep.number, player.providerId)
                    }
                if (result is ResolutionResult.Success) {
                    dispatch(
                        PlayerMessage.AddResolvedUrlToCache(
                            episodeNumber = episodeNumber,
                            preloadedUrl =
                                PreloadedUrl(
                                    url = result.url,
                                    qualities = result.qualities.toImmutableMap(),
                                    headers = result.headers.toImmutableMap(),
                                    resolution = result.resolution,
                                ),
                        ),
                    )
                } else {
                    dispatch(PlayerMessage.AddPreloadFailure(episodeNumber))
                }
            } catch (e: Exception) {
                co.touchlab.kermit.Logger
                    .withTag("PlayerPreload")
                    .e(e) { "Failed to preload episode $episodeNumber" }
                dispatch(PlayerMessage.AddPreloadFailure(episodeNumber))
            } finally {
                dispatch(PlayerMessage.SetPreloading(episodeNumber, false))
            }
        }
    }

    internal fun resolveEpisodeUrl(
        url: String,
        episodeNumber: Int,
        providerId: ProviderId,
        scope: CoroutineScope,
        state: () -> PlayerStore.State,
        dispatch: (PlayerMessage) -> Unit,
        publish: (PlayerStore.Label) -> Unit,
        startPositionMs: Long = 0L,
    ) {
        resolveJob?.cancel()
        resolveJob =
            scope.launch {
                dispatch(PlayerMessage.SetResolving(true))
                try {
                    val result =
                        withContext(ioDispatcher) {
                            resolveEpisodeUrlUseCase(MediaId(state().animeId.toString()), url, episodeNumber, providerId)
                        }
                    when (result) {
                        is ResolutionResult.Success -> {
                            val qualities =
                                if (result.qualities.isNotEmpty()) {
                                    result.qualities
                                } else {
                                    state().episodes.find { it.number == episodeNumber }?.quality ?: emptyMap()
                                }
                            dispatch(
                                PlayerMessage.SetResolvedUrl(
                                    resolvedUrl = result.url,
                                    resolvedQualities = qualities.toImmutableMap(),
                                    resolvedResolution = result.resolution,
                                    resolvedHeaders = result.headers,
                                    error = null,
                                    isResolving = false,
                                    startPositionMs = startPositionMs,
                                ),
                            )
                            publish(PlayerStore.Label.PlayUrl(result.url, state().animeId, episodeNumber))
                        }
                        is ResolutionResult.Error -> {
                            dispatch(PlayerMessage.SetError(result.message, false))
                        }
                        is ResolutionResult.Torrent,
                        ResolutionResult.TorrentStarted -> {
                            torrentHandler.handleTorrentStarted(
                                dispatch = dispatch,
                                publish = publish,
                                animeId = state().animeId,
                                episodeNumber = episodeNumber,
                            )
                        }
                    }
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    co.touchlab.kermit.Logger
                        .withTag("PlayerResolver")
                        .e(e) { "Failed to resolve episode URL" }
                    dispatch(PlayerMessage.SetError(e.message ?: "Failed to resolve episode", false))
                }
            }
    }
}
