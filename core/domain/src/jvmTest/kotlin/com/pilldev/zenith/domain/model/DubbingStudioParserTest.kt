package com.pilldev.zenith.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DubbingStudioParserTest {
    @Test
    fun parse_singleCanonicalStudios_recognizedCorrectly() {
        val voiceA = DubbingStudioParser.parse("VoiceA (озвучка)")
        assertEquals(1, voiceA.size)
        assertEquals("custom_voicea", voiceA[0].id)
        assertEquals("VoiceA", voiceA[0].name)
        assertEquals("VO", voiceA[0].shortName)

        val studioBand = DubbingStudioParser.parse("Студийная Группа")
        assertEquals(1, studioBand.size)
        assertEquals("custom_студийная_группа", studioBand[0].id)
        assertEquals("Студийная Группа", studioBand[0].name)
        assertEquals("СГ", studioBand[0].shortName)

        val subs = DubbingStudioParser.parse("Субтитры (SUB)")
        assertEquals(1, subs.size)
        assertEquals("subtitles", subs[0].id)

        val dub = DubbingStudioParser.parse("Дубляж")
        assertEquals(1, dub.size)
        assertEquals("dubbing", dub[0].id)
    }

    @Test
    fun parse_collaborationsWithVariousSeparators_splitsIntoMultipleStudios() {
        // Ampersand
        val ampCollab = DubbingStudioParser.parse("VoiceA & Studio B")
        assertEquals(2, ampCollab.size)
        assertEquals("custom_voicea", ampCollab[0].id)
        assertEquals("custom_studio_b", ampCollab[1].id)

        // feat.
        val featCollab = DubbingStudioParser.parse("Studio B feat. Dream Team")
        assertEquals(2, featCollab.size)
        assertEquals("custom_studio_b", featCollab[0].id)
        assertEquals("custom_dream_team", featCollab[1].id)

        // and
        val andCollab = DubbingStudioParser.parse("VoiceA and VoiceB")
        assertEquals(2, andCollab.size)
        assertEquals("custom_voicea", andCollab[0].id)
        assertEquals("custom_voiceb", andCollab[1].id)

        // x
        val xCollab = DubbingStudioParser.parse("Alpha x Beta")
        assertEquals(2, xCollab.size)
        assertEquals("custom_alpha", xCollab[0].id)
        assertEquals("custom_beta", xCollab[1].id)

        // Plus
        val plusCollab = DubbingStudioParser.parse("Gamma + Delta Films")
        assertEquals(2, plusCollab.size)
        assertEquals("custom_gamma", plusCollab[0].id)
        assertEquals("custom_delta_films", plusCollab[1].id)

        // Russian 'и'
        val ruAndCollab = DubbingStudioParser.parse("Студийная Группа и VoiceA")
        assertEquals(2, ruAndCollab.size)
        assertEquals("custom_студийная_группа", ruAndCollab[0].id)
        assertEquals("custom_voicea", ruAndCollab[1].id)

        // Comma
        val commaCollab = DubbingStudioParser.parse("StudioOne, StudioTwo")
        assertEquals(2, commaCollab.size)
        assertEquals("custom_studioone", commaCollab[0].id)
        assertEquals("custom_studiotwo", commaCollab[1].id)

        // Slash
        val slashCollab = DubbingStudioParser.parse("VoiceGroup / AudioTeam")
        assertEquals(2, slashCollab.size)
        assertEquals("custom_voicegroup", slashCollab[0].id)
        assertEquals("custom_audioteam", slashCollab[1].id)

        // Trio collaboration
        val trio = DubbingStudioParser.parse("VoiceA ft. Dream Team & Studio B")
        assertEquals(3, trio.size)
        assertEquals("custom_voicea", trio[0].id)
        assertEquals("custom_dream_team", trio[1].id)
        assertEquals("custom_studio_b", trio[2].id)
    }

    @Test
    fun parse_customUnknownStudios_createsConsistentMonograms() {
        val customMultiWord = DubbingStudioParser.parse("Неизвестная Команда Дубляжа")
        assertEquals(1, customMultiWord.size)
        assertTrue(customMultiWord[0].id.startsWith("custom_"))
        assertEquals("НК", customMultiWord[0].shortName)

        val customSingleWord = DubbingStudioParser.parse("SoloVoice")
        assertEquals(1, customSingleWord.size)
        assertEquals("SO", customSingleWord[0].shortName)
    }

    @Test
    fun parse_duplicatesAndEmptyInputs_handlesGracefully() {
        // Duplicate mentions
        val dupes = DubbingStudioParser.parse("VoiceA & VoiceA")
        assertEquals(1, dupes.size)
        assertEquals("custom_voicea", dupes[0].id)

        // Blank input
        val blank = DubbingStudioParser.parse("   ")
        assertEquals(1, blank.size)
        assertEquals("Озвучка", blank[0].name)
        assertEquals("VO", blank[0].shortName)
    }
}
