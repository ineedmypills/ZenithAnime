package com.pilldev.zenith.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TorrentTitleParserTest {
    @Test
    fun parse_canonicalTitle_extractsCleanTitleAndTags() {
        val rawTitle = "[Crunchyroll] Horimiya - Piece - 01-13 (1080p) [x265 HEVC] [WEB-DL].mkv"

        val parsed = TorrentTitleParser.parse(rawTitle)

        assertTrue(parsed.cleanTitle.startsWith("Horimiya - Piece - 01-13"))

        val groupTag = parsed.tags.find { it.type == TorrentTitleParser.TagType.GROUP }
        assertNotNull(groupTag)
        assertEquals("Crunchyroll", groupTag?.name)

        val resTag = parsed.tags.find { it.type == TorrentTitleParser.TagType.RESOLUTION }
        assertNotNull(resTag)
        assertEquals("1080p", resTag?.name)

        val codecTag = parsed.tags.find { it.type == TorrentTitleParser.TagType.CODEC }
        assertNotNull(codecTag)
        assertTrue(codecTag?.name?.contains("x265") == true)

        assertEquals("Crunchyroll", parsed.releaseGroup)
        assertEquals("1080P", parsed.resolution)
        assertEquals(1, parsed.episode)
        assertEquals(13, parsed.episodeEnd)
    }

    @Test
    fun parse_singleEpisodeRelease_extractsEpisodeAndSeason() {
        val rawTitle = "[SubsPlease] Sousou no Frieren - 05 (1080p) [7A1B2C3D].mkv"
        val parsed = TorrentTitleParser.parse(rawTitle)

        assertEquals("SubsPlease", parsed.releaseGroup)
        assertEquals(5, parsed.episode)
        assertEquals("1080P", parsed.resolution)
    }

    @Test
    fun parse_batchSeasonRelease_detectsBatchAndSeason() {
        val rawTitle = "[Judas] Jujutsu Kaisen Season 2 (Batch 01-23) [1080p][HEVC x265 10bit][Dual-Audio]"
        val parsed = TorrentTitleParser.parse(rawTitle)

        assertEquals("Judas", parsed.releaseGroup)
        assertEquals(2, parsed.season)
        assertEquals(1, parsed.episode)
        assertEquals(23, parsed.episodeEnd)
        assertTrue(parsed.isBatch)
    }

    @Test
    fun parse_titleWithDotsAndUnderscores_cleansFormatting() {
        val rawTitle = "Horimiya_Piece.S01E01.1080p.BDRip.x264.mkv"

        val parsed = TorrentTitleParser.parse(rawTitle)

        assertTrue(parsed.cleanTitle.contains("Horimiya Piece S01E01 1080p BDRip x264"))
        assertEquals(1, parsed.season)
        assertEquals(1, parsed.episode)
    }

    @Test
    fun parse_emptyInput_returnsFallbackWithoutCrashing() {
        val parsed = TorrentTitleParser.parse("   ")

        assertTrue(parsed.cleanTitle.isBlank() || parsed.cleanTitle == "   ")
        assertTrue(parsed.tags.isEmpty())
    }
}
