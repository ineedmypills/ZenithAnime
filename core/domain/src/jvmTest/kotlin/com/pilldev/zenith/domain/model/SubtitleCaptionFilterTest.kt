package com.pilldev.zenith.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleCaptionFilterTest {
    @Test
    fun filterCaptionsOnly_filtersDialogueAndKeepsSignsAndSongs() {
        val sampleAss =
            """
            [Script Info]
            Title: Horimiya - Piece - 01
            ScriptType: v4.00+

            [V4+ Styles]
            Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding
            Style: Default,Arial,36,&H00FFFFFF,&H000000FF,&H00000000,&H00000000,0,0,0,0,100,100,0,0,1,2,0,2,10,10,10,1
            Style: Sign,Arial,28,&H00FFFFFF,&H000000FF,&H00000000,&H00000000,1,0,0,0,100,100,0,0,1,1,0,8,10,10,10,1
            Style: Song_OP,Arial,32,&H00FFFF00,&H000000FF,&H00000000,&H00000000,0,0,0,0,100,100,0,0,1,2,0,8,10,10,10,1

            [Events]
            Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
            Dialogue: 0,0:01:10.50,0:01:15.00,Song_OP,,0,0,0,,{\fad(200,200)}Shiawase no Katachi
            Dialogue: 0,0:02:00.12,0:02:04.50,Default,Miyamura,0,0,0,,Привет, Хори-сан!
            Dialogue: 0,0:02:05.00,0:02:08.00,Default,Hori,0,0,0,,О, привет, Миямура!
            Dialogue: 0,0:03:15.20,0:03:20.00,Sign,,0,0,0,,{\pos(320,100)}Старшая школа Катагири
            Dialogue: 0,0:04:10.00,0:04:15.00,Default,,0,0,0,,{\pos(100,200)\p1}m 0 0 l 100 0 100 100 0 100{\p0}
            Dialogue: 0,0:05:00.00,0:05:03.00,Default,Teacher,0,0,0,,Садитесь на свои места.
            """.trimIndent()

        val filtered = SubtitleCaptionFilter.filterCaptionsOnly(sampleAss)

        // Script headers and styles must be preserved
        assertTrue(filtered.contains("[Script Info]"))
        assertTrue(filtered.contains("Title: Horimiya - Piece - 01"))
        assertTrue(filtered.contains("[V4+ Styles]"))
        assertTrue(filtered.contains("Style: Default"))
        assertTrue(filtered.contains("Style: Sign"))

        // Dialogue lines must be stripped
        assertFalse(filtered.contains("Привет, Хори-сан!"))
        assertFalse(filtered.contains("О, привет, Миямура!"))
        assertFalse(filtered.contains("Садитесь на свои места."))

        // Signboards, songs, and drawings must be retained
        assertTrue(filtered.contains("Shiawase no Katachi"))
        assertTrue(filtered.contains("Старшая школа Катагири"))
        assertTrue(filtered.contains("{\\pos(100,200)\\p1}"))
    }

    @Test
    fun filterCaptionsOnly_handlesExplicitRussianCaptionMarkers() {
        val sampleAss =
            """
            [V4+ Styles]
            Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding
            Style: Основной,Arial,36,&H00FFFFFF,&H000000FF,&H00000000,&H00000000,0,0,0,0,100,100,0,0,1,2,0,2,10,10,10,1
            Style: Надписи,Arial,28,&H00FFFFFF,&H000000FF,&H00000000,&H00000000,1,0,0,0,100,100,0,0,1,1,0,8,10,10,10,1

            [Events]
            Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
            Dialogue: 0,0:00:10.00,0:00:15.00,Основной,,0,0,0,,Обычная реплика персонажа
            Dialogue: 0,0:00:20.00,0:00:25.00,Надписи,,0,0,0,,Классная доска: Урок 1
            """.trimIndent()

        val filtered = SubtitleCaptionFilter.filterCaptionsOnly(sampleAss)

        assertFalse(filtered.contains("Обычная реплика персонажа"))
        assertTrue(filtered.contains("Классная доска: Урок 1"))
    }

    @Test
    fun filterCaptionsOnly_emptyInput_returnsEmpty() {
        val filtered = SubtitleCaptionFilter.filterCaptionsOnly("")
        assertEquals("", filtered)
    }
}
