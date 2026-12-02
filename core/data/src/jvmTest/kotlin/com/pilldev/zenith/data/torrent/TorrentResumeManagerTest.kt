package com.pilldev.zenith.data.torrent

import com.pilldev.zenith.data.torrent.engine.impl.TorrentResumeManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TorrentResumeManagerTest {
    @Test
    fun extractInfoHash_standardMagnet_returnsLowercaseHash() {
        val uri = "magnet:?xt=urn:btih:3b53f3e1b7f03565f3f0cf115584102c9de6488d&dn=Bocchi+The+Rock"
        val hash = TorrentResumeManager.extractInfoHash(uri)
        assertEquals("3b53f3e1b7f03565f3f0cf115584102c9de6488d", hash)
    }

    @Test
    fun extractInfoHash_uppercaseMagnet_returnsLowercaseHash() {
        val uri = "magnet:?xt=urn:btih:ABCDEF1234567890ABCDEF1234567890ABCDEF12"
        val hash = TorrentResumeManager.extractInfoHash(uri)
        assertEquals("abcdef1234567890abcdef1234567890abcdef12", hash)
    }

    @Test
    fun extractInfoHash_invalidOrNonMagnet_returnsNullWithoutCrashing() {
        assertNull(TorrentResumeManager.extractInfoHash("https://example.com/file.mp4"))
        assertNull(TorrentResumeManager.extractInfoHash(""))
        assertNull(TorrentResumeManager.extractInfoHash("magnet:?dn=NoHash"))
    }
}
