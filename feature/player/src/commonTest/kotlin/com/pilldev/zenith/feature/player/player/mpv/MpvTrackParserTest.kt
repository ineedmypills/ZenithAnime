package com.pilldev.zenith.feature.player.player.mpv

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MpvTrackParserTest {
    @Test
    fun parse_validTrackList_returnsAudioAndSubtitles() {
        val json =
            """
            [
              {"id": 1, "type": "video", "selected": true},
              {"id": 1, "type": "audio", "title": "Japanese", "lang": "ja", "selected": true},
              {"id": 2, "type": "audio", "title": "English", "lang": "en", "selected": false},
              {"id": 1, "type": "sub", "title": "Full Subtitles", "lang": "ru", "selected": true}
            ]
            """.trimIndent()

        val result = MpvTrackParser.parse(json)
        assertEquals(2, result.audio.size)
        assertEquals(1, result.subtitles.size)

        assertEquals("Japanese", result.audio[0].name)
        assertEquals("ja", result.audio[0].language)
        assertTrue(result.audio[0].isSelected)

        assertEquals("English", result.audio[1].name)
        assertFalse(result.audio[1].isSelected)

        assertEquals("Full Subtitles", result.subtitles[0].name)
        assertTrue(result.subtitles[0].isSelected)
    }

    @Test
    fun parse_tracksWithoutTitle_fallsBackToLanguageOrId() {
        val json =
            """
            [
              {"id": 1, "type": "audio", "lang": "ja", "selected": true},
              {"id": 2, "type": "audio", "selected": false}
            ]
            """.trimIndent()
        val result = MpvTrackParser.parse(json)
        assertEquals("Track 1 (ja)", result.audio[0].name)
        assertEquals("Track 2", result.audio[1].name)
    }

    @Test
    fun parse_emptyOrMalformedJson_returnsEmptyTracks() {
        assertEquals(MpvTracks.EMPTY, MpvTrackParser.parse(""))
        assertEquals(MpvTracks.EMPTY, MpvTrackParser.parse("null"))
        assertEquals(MpvTracks.EMPTY, MpvTrackParser.parse("not json"))
        assertEquals(MpvTracks.EMPTY, MpvTrackParser.parse("{}"))
        assertEquals(MpvTracks.EMPTY, MpvTrackParser.parse("[]"))
    }
}
