package com.pilldev.zenith.feature.player.session

import android.view.KeyEvent
import android.media.session.PlaybackState as AndroidPlaybackState

/** Pure mapping helpers between [MediaSessionPlaybackState] / [KeyEvent] and Android MediaSession primitives. */
internal object AndroidMediaSessionMapper {
    fun toAndroidStateCode(state: MediaSessionPlaybackState): Int =
        when {
            state.isBuffering -> AndroidPlaybackState.STATE_BUFFERING
            state.isPlaying -> AndroidPlaybackState.STATE_PLAYING
            else -> AndroidPlaybackState.STATE_PAUSED
        }

    fun toSupportedActions(state: MediaSessionPlaybackState): Long {
        var actions =
            AndroidPlaybackState.ACTION_PLAY or
                AndroidPlaybackState.ACTION_PAUSE or
                AndroidPlaybackState.ACTION_PLAY_PAUSE or
                AndroidPlaybackState.ACTION_STOP or
                AndroidPlaybackState.ACTION_SEEK_TO or
                AndroidPlaybackState.ACTION_FAST_FORWARD or
                AndroidPlaybackState.ACTION_REWIND
        if (state.canGoPrevious) {
            actions = actions or AndroidPlaybackState.ACTION_SKIP_TO_PREVIOUS
        }
        if (state.canGoNext) {
            actions = actions or AndroidPlaybackState.ACTION_SKIP_TO_NEXT
        }
        return actions
    }

    fun mapMediaKeyCode(keyCode: Int): MediaSessionCommand? =
        when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY -> MediaSessionCommand.Play
            KeyEvent.KEYCODE_MEDIA_PAUSE -> MediaSessionCommand.Pause
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_HEADSETHOOK -> MediaSessionCommand.TogglePlayPause
            KeyEvent.KEYCODE_MEDIA_STOP -> MediaSessionCommand.Stop
            KeyEvent.KEYCODE_MEDIA_NEXT -> MediaSessionCommand.NextEpisode
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> MediaSessionCommand.PreviousEpisode
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> MediaSessionCommand.SeekBy(10_000L)
            KeyEvent.KEYCODE_MEDIA_REWIND -> MediaSessionCommand.SeekBy(-10_000L)
            else -> null
        }
}
