package com.pilldev.zenith.feature.player.ui

import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.TorrentPhase
import com.pilldev.zenith.feature.player.store.PlayerStore
import kotlinx.collections.immutable.persistentMapOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TorrentPlayerHudTest {
    @Test
    fun testTorrentPieceProgressCalculation() {
        // Empty piece map
        val emptyMap = persistentMapOf<Int, Boolean>()
        val emptyCount = emptyMap.values.count { it }
        val emptyProgress = if (emptyMap.isNotEmpty()) emptyCount.toFloat() / emptyMap.size else 0f
        assertEquals(0f, emptyProgress)

        // 5 of 10 pieces downloaded
        val halfMap = persistentMapOf(
            0 to true, 1 to false, 2 to true, 3 to false, 4 to true,
            5 to false, 6 to true, 7 to false, 8 to true, 9 to false,
        )
        val halfCount = halfMap.values.count { it }
        val halfProgress = halfCount.toFloat() / halfMap.size
        val halfPercent = (halfProgress * 100).toInt()
        assertEquals(0.5f, halfProgress)
        assertEquals(50, halfPercent)

        // All 10 pieces downloaded
        val fullMap = persistentMapOf(
            0 to true, 1 to true, 2 to true, 3 to true, 4 to true,
            5 to true, 6 to true, 7 to true, 8 to true, 9 to true,
        )
        val fullCount = fullMap.values.count { it }
        val fullProgress = fullCount.toFloat() / fullMap.size
        val fullPercent = (fullProgress * 100).toInt()
        assertEquals(1.0f, fullProgress)
        assertEquals(100, fullPercent)
    }

    @Test
    fun testTorrentSpeedFormatting() {
        val speedBytes = 5_242_880L // 5 MB/s
        val speedMb = speedBytes.toDouble() / 1024.0 / 1024.0
        val formatted = "${((speedMb * 10).toInt() / 10.0)} МБ/с"
        assertEquals("5.0 МБ/с", formatted)

        val speedBytesFraction = 2_621_440L // 2.5 MB/s
        val speedMbFraction = speedBytesFraction.toDouble() / 1024.0 / 1024.0
        val formattedFraction = "${((speedMbFraction * 10).toInt() / 10.0)} МБ/с"
        assertEquals("2.5 МБ/с", formattedFraction)
    }

    @Test
    fun testTorrentHudVisibilityConditions() {
        val onlineState = PlayerStore.State(
            playbackMode = PlaybackMode.STREAMING,
            torrentPhase = TorrentPhase.DOWNLOADING,
        )
        val isOnlineVisible = onlineState.playbackMode == PlaybackMode.TORRENTS && onlineState.torrentPhase != TorrentPhase.IDLE
        assertFalse(isOnlineVisible)

        val idleTorrentState = PlayerStore.State(
            playbackMode = PlaybackMode.TORRENTS,
            torrentPhase = TorrentPhase.IDLE,
        )
        val isIdleVisible = idleTorrentState.playbackMode == PlaybackMode.TORRENTS && idleTorrentState.torrentPhase != TorrentPhase.IDLE
        assertFalse(isIdleVisible)

        val activeTorrentState = PlayerStore.State(
            playbackMode = PlaybackMode.TORRENTS,
            torrentPhase = TorrentPhase.DOWNLOADING,
        )
        val isActiveVisible = activeTorrentState.playbackMode == PlaybackMode.TORRENTS && activeTorrentState.torrentPhase != TorrentPhase.IDLE
        assertTrue(isActiveVisible)
    }

    @Test
    fun testTorrentPhasesCompleteness() {
        val phases = TorrentPhase.entries
        assertTrue(phases.contains(TorrentPhase.IDLE))
        assertTrue(phases.contains(TorrentPhase.RESOLVING_METADATA))
        assertTrue(phases.contains(TorrentPhase.CONNECTING_PEERS))
        assertTrue(phases.contains(TorrentPhase.DOWNLOADING))
        assertTrue(phases.contains(TorrentPhase.PAUSED))
        assertTrue(phases.contains(TorrentPhase.FINISHED))
        assertTrue(phases.contains(TorrentPhase.ERROR))
    }
}
