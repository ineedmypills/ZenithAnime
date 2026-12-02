package com.pilldev.zenith.feature.player.store

import com.pilldev.zenith.domain.repository.TorrentClient
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class PlayerTorrentHandler(
    private val torrentEngine: TorrentClient,
    private val ioDispatcher: CoroutineDispatcher,
) {
    internal fun observeTorrentMetrics(
        scope: CoroutineScope,
        dispatch: (PlayerMessage) -> Unit,
    ) {
        scope.launch {
            torrentEngine.metrics.collect { metrics ->
                dispatch(
                    PlayerMessage.SetTorrentMetrics(
                        phase = metrics.phase,
                        progress = metrics.progress,
                        downloadSpeed = metrics.downloadSpeedBytesPerSec,
                        activePeers = metrics.activePeers,
                        pieceMap = metrics.pieceMap,
                    ),
                )
            }
        }
    }

    internal suspend fun handleTorrentStarted(
        dispatch: (PlayerMessage) -> Unit,
        publish: (PlayerStore.Label) -> Unit,
        animeId: Int,
        episodeNumber: Int,
    ) {
        val proxyUrl =
            withContext(ioDispatcher) {
                torrentEngine.proxyUrl.filterNotNull().first()
            }
        dispatch(
            PlayerMessage.SetResolvedUrl(
                resolvedUrl = proxyUrl,
                resolvedQualities = emptyMap(),
                resolvedResolution = null,
                resolvedHeaders = emptyMap(),
                error = null,
                isResolving = false,
            ),
        )
        publish(PlayerStore.Label.PlayUrl(proxyUrl, animeId, episodeNumber))
    }
}
