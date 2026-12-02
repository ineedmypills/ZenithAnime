package com.pilldev.zenith.feature.player.session

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import android.media.session.PlaybackState as AndroidPlaybackState

class AndroidMediaSessionMapperTest {
    @Test
    fun toAndroidStateCode_mapsBufferingPlayingAndPaused() {
        val buffering = MediaSessionPlaybackState(true, true, 0L, 100L, 1f, false, false)
        val playing = MediaSessionPlaybackState(true, false, 0L, 100L, 1f, false, false)
        val paused = MediaSessionPlaybackState(false, false, 0L, 100L, 1f, false, false)

        assertEquals(AndroidPlaybackState.STATE_BUFFERING, AndroidMediaSessionMapper.toAndroidStateCode(buffering))
        assertEquals(AndroidPlaybackState.STATE_PLAYING, AndroidMediaSessionMapper.toAndroidStateCode(playing))
        assertEquals(AndroidPlaybackState.STATE_PAUSED, AndroidMediaSessionMapper.toAndroidStateCode(paused))
    }

    @Test
    fun toSupportedActions_includesSkipFlagsOnlyWhenAvailable() {
        val noSkip = MediaSessionPlaybackState(true, false, 0L, 100L, 1f, canGoPrevious = false, canGoNext = false)
        val actionsNoSkip = AndroidMediaSessionMapper.toSupportedActions(noSkip)
        assertFalse((actionsNoSkip and AndroidPlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L)
        assertFalse((actionsNoSkip and AndroidPlaybackState.ACTION_SKIP_TO_NEXT) != 0L)
        assertTrue((actionsNoSkip and AndroidPlaybackState.ACTION_PLAY_PAUSE) != 0L)

        val withSkip = noSkip.copy(canGoPrevious = true, canGoNext = true)
        val actionsWithSkip = AndroidMediaSessionMapper.toSupportedActions(withSkip)
        assertTrue((actionsWithSkip and AndroidPlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L)
        assertTrue((actionsWithSkip and AndroidPlaybackState.ACTION_SKIP_TO_NEXT) != 0L)
    }

    @Test
    fun mapMediaKeyCode_mapsHardwareMediaButtons() {
        assertEquals(MediaSessionCommand.Play, AndroidMediaSessionMapper.mapMediaKeyCode(KeyEvent.KEYCODE_MEDIA_PLAY))
        assertEquals(MediaSessionCommand.Pause, AndroidMediaSessionMapper.mapMediaKeyCode(KeyEvent.KEYCODE_MEDIA_PAUSE))
        assertEquals(MediaSessionCommand.TogglePlayPause, AndroidMediaSessionMapper.mapMediaKeyCode(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        assertEquals(MediaSessionCommand.TogglePlayPause, AndroidMediaSessionMapper.mapMediaKeyCode(KeyEvent.KEYCODE_HEADSETHOOK))
        assertEquals(MediaSessionCommand.Stop, AndroidMediaSessionMapper.mapMediaKeyCode(KeyEvent.KEYCODE_MEDIA_STOP))
        assertEquals(MediaSessionCommand.NextEpisode, AndroidMediaSessionMapper.mapMediaKeyCode(KeyEvent.KEYCODE_MEDIA_NEXT))
        assertEquals(MediaSessionCommand.PreviousEpisode, AndroidMediaSessionMapper.mapMediaKeyCode(KeyEvent.KEYCODE_MEDIA_PREVIOUS))
        assertEquals(MediaSessionCommand.SeekBy(10_000L), AndroidMediaSessionMapper.mapMediaKeyCode(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD))
        assertEquals(MediaSessionCommand.SeekBy(-10_000L), AndroidMediaSessionMapper.mapMediaKeyCode(KeyEvent.KEYCODE_MEDIA_REWIND))
        assertNull(AndroidMediaSessionMapper.mapMediaKeyCode(KeyEvent.KEYCODE_VOLUME_UP))
    }
}
