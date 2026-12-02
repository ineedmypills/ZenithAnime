package com.pilldev.zenith.feature.player.store

import com.pilldev.zenith.domain.model.TranslationGroup
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.domain.repository.AuthRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class PlayerSelectionHandler(
    private val authManager: AuthRepository,
    private val playerSettingsManager: PlayerSettingsRepository,
    private val ioDispatcher: CoroutineDispatcher,
    private val resolverDelegate: PlayerEpisodeResolverDelegate,
) {
    internal fun selectTranslation(
        translation: TranslationGroup,
        scope: CoroutineScope,
        state: () -> PlayerStore.State,
        dispatch: (PlayerMessage) -> Unit,
        publish: (PlayerStore.Label) -> Unit,
        currentPositionMs: Long = 0L,
    ) {
        val currentEp = state().currentEpisodeNumber
        val players = translation.players
        val currentProviderId = state().selectedPlayer?.providerId
        val preferredPlayer = players.find { it.providerId == currentProviderId && it.episodes.any { ep -> ep.number == currentEp } }
            ?: players.find { it.episodes.any { ep -> ep.number == currentEp } }
            ?: players.firstOrNull()
        val targetEp = preferredPlayer?.episodes?.find { it.number == currentEp }
            ?: preferredPlayer?.episodes?.lastOrNull()
        if (preferredPlayer == null || targetEp == null) {
            dispatch(PlayerMessage.SetError("Серия $currentEp ещё не вышла в озвучке «${translation.name}»", false))
            return
        }

        resolverDelegate.cancel()
        scope.launch {
            withContext(ioDispatcher + NonCancellable) {
                authManager.saveLastVoiceover(state().animeId, translation.name)
                authManager.saveLastPlayer(state().animeId, preferredPlayer.name)
            }
            dispatch(
                PlayerMessage.SetSelectedSource(
                    translation = translation,
                    player = preferredPlayer,
                    episodes = preferredPlayer.episodes,
                    currentEpisodeNumber = targetEp.number,
                ),
            )
            dispatch(
                PlayerMessage.SetResolvedUrl(
                    resolvedUrl = null,
                    resolvedQualities = emptyMap(),
                    resolvedResolution = null,
                    resolvedHeaders = emptyMap(),
                    error = null,
                    isResolving = true,
                    startPositionMs = currentPositionMs,
                ),
            )
            resolverDelegate.resolveEpisodeUrl(
                url = targetEp.url,
                episodeNumber = targetEp.number,
                providerId = preferredPlayer.providerId,
                scope = scope,
                state = state,
                dispatch = dispatch,
                publish = publish,
                startPositionMs = currentPositionMs,
            )
        }
    }

    internal fun selectPlayer(
        player: VideoSource,
        scope: CoroutineScope,
        state: () -> PlayerStore.State,
        dispatch: (PlayerMessage) -> Unit,
        publish: (PlayerStore.Label) -> Unit,
        currentPositionMs: Long = 0L,
    ) {
        val currentEp = state().currentEpisodeNumber
        val targetEp = player.episodes.find { it.number == currentEp } ?: player.episodes.lastOrNull()
        if (targetEp == null) {
            dispatch(PlayerMessage.SetError("Серия $currentEp недоступна в плеере «${player.name}»", false))
            return
        }
        resolverDelegate.cancel()
        scope.launch {
            withContext(ioDispatcher + NonCancellable) {
                authManager.saveLastPlayer(state().animeId, player.name)
            }
            dispatch(
                PlayerMessage.SetSelectedSource(
                    translation = state().selectedTranslation,
                    player = player,
                    episodes = player.episodes,
                    currentEpisodeNumber = targetEp.number,
                ),
            )
            dispatch(
                PlayerMessage.SetResolvedUrl(
                    resolvedUrl = null,
                    resolvedQualities = emptyMap(),
                    resolvedResolution = null,
                    resolvedHeaders = emptyMap(),
                    error = null,
                    isResolving = true,
                    startPositionMs = currentPositionMs,
                ),
            )
            resolverDelegate.resolveEpisodeUrl(
                url = targetEp.url,
                episodeNumber = targetEp.number,
                providerId = player.providerId,
                scope = scope,
                state = state,
                dispatch = dispatch,
                publish = publish,
                startPositionMs = currentPositionMs,
            )
        }
    }

    internal fun preloadEpisode(
        episodeNumber: Int,
        scope: CoroutineScope,
        state: () -> PlayerStore.State,
        dispatch: (PlayerMessage) -> Unit,
    ) {
        resolverDelegate.preloadEpisode(episodeNumber, scope, state, dispatch)
    }

    internal fun selectEpisode(
        episodeNumber: Int,
        scope: CoroutineScope,
        state: () -> PlayerStore.State,
        dispatch: (PlayerMessage) -> Unit,
        publish: (PlayerStore.Label) -> Unit,
    ) {
        val player = state().selectedPlayer ?: return
        val ep = player.episodes.find { it.number == episodeNumber } ?: return
        resolverDelegate.cancel()
        dispatch(
            PlayerMessage.SetSelectedSource(
                translation = state().selectedTranslation,
                player = state().selectedPlayer,
                episodes = state().episodes,
                currentEpisodeNumber = episodeNumber,
            ),
        )
        scope.launch {
            val pos = withContext(ioDispatcher) { playerSettingsManager.getPosition(state().animeId, episodeNumber) }
            val dur = withContext(ioDispatcher) { playerSettingsManager.getDuration(state().animeId, episodeNumber) }
            val isCompleted = dur > 0L && (pos >= dur - 15000L || pos >= (dur * 0.9).toLong())
            val startPos = if (isCompleted) 0L else pos

            val cached = state().resolvedUrlsCache[episodeNumber]
            if (cached != null) {
                dispatch(
                    PlayerMessage.SetResolvedUrl(
                        resolvedUrl = cached.url,
                        resolvedQualities = cached.qualities,
                        resolvedResolution = cached.resolution,
                        resolvedHeaders = cached.headers,
                        error = null,
                        isResolving = false,
                        startPositionMs = startPos,
                    ),
                )
                publish(PlayerStore.Label.PlayUrl(cached.url, state().animeId, episodeNumber))
            } else {
                dispatch(
                    PlayerMessage.SetResolvedUrl(
                        resolvedUrl = null,
                        resolvedQualities = emptyMap(),
                        resolvedResolution = null,
                        resolvedHeaders = emptyMap(),
                        error = null,
                        isResolving = false,
                        startPositionMs = startPos,
                    ),
                )
                resolverDelegate.resolveEpisodeUrl(
                    url = ep.url,
                    episodeNumber = ep.number,
                    providerId = player.providerId,
                    scope = scope,
                    state = state,
                    dispatch = dispatch,
                    publish = publish,
                    startPositionMs = startPos,
                )
            }
        }
    }
}
