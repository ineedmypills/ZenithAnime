package com.pilldev.zenith.feature.player.session

import com.pilldev.zenith.feature.player.player.PlaybackState
import com.pilldev.zenith.feature.player.player.ZenithPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Bridges [ZenithPlayer] and episode queue state to [PlatformMediaSession],
 * throttling routine position ticks while publishing state transitions immediately.
 */
internal class PlayerMediaSessionController(
    private val player: ZenithPlayer,
    private val platformSession: PlatformMediaSession,
    private val scope: CoroutineScope,
    private val onSelectEpisode: (Int) -> Unit,
) {
    private data class EpisodeContext(
        val animeId: Int = 0,
        val title: String = "",
        val subtitle: String = "",
        val episodeNumber: Int = 1,
        val canGoPrevious: Boolean = false,
        val canGoNext: Boolean = false,
        val posterUrl: String? = null,
    )

    private val episodeContext = MutableStateFlow(EpisodeContext())
    private var lastMetadata: MediaSessionMetadata? = null
    private var lastPublishedState: MediaSessionPlaybackState? = null
    private var lastPublishMark: TimeMark? = null
    private var observeJob: Job? = null
    private var active = false

    fun start() {
        if (active) return
        active = true
        platformSession.activate(::handleCommand)
        observeJob =
            scope.launch {
                val playerStateFlow =
                    combine(
                        player.isPlaying,
                        player.isBuffering,
                        player.currentPosition,
                        player.duration,
                        player.playbackSpeed,
                    ) { isPlaying, isBuffering, pos, dur, speed ->
                        PlaybackTuple(isPlaying, isBuffering, pos, dur, speed)
                    }
                combine(
                    episodeContext,
                    playerStateFlow,
                    player.playbackState,
                ) { ep, tuple, state ->
                    Triple(ep, tuple, state)
                }.collect { (ep, tuple, state) ->
                    publishIfNeeded(ep, tuple, state)
                }
            }
    }

    fun updateEpisodeContext(
        animeId: Int,
        title: String,
        subtitle: String,
        episodeNumber: Int,
        canGoPrevious: Boolean,
        canGoNext: Boolean,
        posterUrl: String? = null,
    ) {
        episodeContext.value =
            EpisodeContext(
                animeId = animeId,
                title = title,
                subtitle = subtitle,
                episodeNumber = episodeNumber,
                canGoPrevious = canGoPrevious,
                canGoNext = canGoNext,
                posterUrl = posterUrl,
            )
    }

    fun close() {
        if (!active) return
        active = false
        observeJob?.cancel()
        observeJob = null
        lastMetadata = null
        lastPublishedState = null
        lastPublishMark = null
        platformSession.deactivate()
    }

    private fun publishIfNeeded(
        ep: EpisodeContext,
        tuple: PlaybackTuple,
        playbackState: PlaybackState,
    ) {
        if (ep.title.isNotBlank()) {
            val metadata =
                MediaSessionMetadata(
                    animeId = ep.animeId,
                    title = ep.title,
                    subtitle = ep.subtitle,
                    episodeNumber = ep.episodeNumber,
                    posterUrl = ep.posterUrl,
                )
            if (metadata != lastMetadata) {
                lastMetadata = metadata
                platformSession.updateMetadata(metadata)
            }
        }

        val effectivePlaying = tuple.isPlaying && playbackState != PlaybackState.ENDED
        val nextState =
            MediaSessionPlaybackState(
                isPlaying = effectivePlaying,
                isBuffering = tuple.isBuffering,
                positionMs = tuple.positionMs.coerceAtLeast(0L),
                durationMs = tuple.durationMs.coerceAtLeast(0L),
                speed = tuple.speed,
                canGoPrevious = ep.canGoPrevious,
                canGoNext = ep.canGoNext,
            )

        if (shouldPublish(nextState)) {
            lastPublishedState = nextState
            lastPublishMark = TimeSource.Monotonic.markNow()
            platformSession.updatePlaybackState(nextState)
        }
    }

    private fun shouldPublish(next: MediaSessionPlaybackState): Boolean {
        val prev = lastPublishedState ?: return true
        if (
            prev.isPlaying != next.isPlaying ||
            prev.isBuffering != next.isBuffering ||
            prev.durationMs != next.durationMs ||
            prev.speed != next.speed ||
            prev.canGoPrevious != next.canGoPrevious ||
            prev.canGoNext != next.canGoNext
        ) {
            return true
        }
        if (abs(next.positionMs - prev.positionMs) >= POSITION_JUMP_MS) return true
        val mark = lastPublishMark ?: return true
        return mark.elapsedNow() >= POSITION_PUBLISH_INTERVAL
    }

    internal fun handleCommand(command: MediaSessionCommand) {
        when (command) {
            MediaSessionCommand.Play -> player.play()
            MediaSessionCommand.Pause -> player.pause()
            MediaSessionCommand.TogglePlayPause ->
                if (player.isPlaying.value) player.pause() else player.play()
            MediaSessionCommand.Stop -> player.stop()
            is MediaSessionCommand.SeekTo -> {
                val dur = player.duration.value
                val target = if (dur > 0L) command.positionMs.coerceIn(0L, dur) else command.positionMs.coerceAtLeast(0L)
                player.seekTo(target)
            }
            is MediaSessionCommand.SeekBy -> {
                val dur = player.duration.value
                val maxBound = if (dur > 0L) dur else Long.MAX_VALUE
                val target = (player.currentPosition.value + command.deltaMs).coerceIn(0L, maxBound)
                player.seekTo(target)
            }
            MediaSessionCommand.PreviousEpisode -> {
                val ctx = episodeContext.value
                if (ctx.canGoPrevious && ctx.episodeNumber > 1) {
                    onSelectEpisode(ctx.episodeNumber - 1)
                }
            }
            MediaSessionCommand.NextEpisode -> {
                val ctx = episodeContext.value
                if (ctx.canGoNext) {
                    onSelectEpisode(ctx.episodeNumber + 1)
                }
            }
        }
    }

    private data class PlaybackTuple(
        val isPlaying: Boolean,
        val isBuffering: Boolean,
        val positionMs: Long,
        val durationMs: Long,
        val speed: Float,
    )

    private companion object {
        val POSITION_PUBLISH_INTERVAL = 1.seconds
        const val POSITION_JUMP_MS = 1500L
    }
}
