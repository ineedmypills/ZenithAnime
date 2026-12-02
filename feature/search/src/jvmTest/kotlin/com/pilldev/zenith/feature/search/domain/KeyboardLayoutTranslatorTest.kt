package com.pilldev.zenith.feature.search.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class KeyboardLayoutTranslatorTest {
    @Test
    fun translate_enToRu_correctlySwapsCharacters() {
        assertEquals("наруто", KeyboardLayoutTranslator.translate("yfhenj"))
        assertEquals("хоримия", KeyboardLayoutTranslator.translate("[jhbvbz"))
        assertEquals("клинок", KeyboardLayoutTranslator.translate("rkbyjr"))
    }

    @Test
    fun translate_ruToEn_correctlySwapsCharacters() {
        assertEquals("yfhenj", KeyboardLayoutTranslator.translate("наруто"))
        assertEquals("[jhbvbz", KeyboardLayoutTranslator.translate("хоримия"))
        assertEquals("naruto", KeyboardLayoutTranslator.translate("тфкгещ"))
    }

    @Test
    fun translate_emptyOrSpecialChars_preservesNonAlphabetic() {
        assertEquals("", KeyboardLayoutTranslator.translate(""))
        assertEquals("12345! @#", KeyboardLayoutTranslator.translate("12345! @#"))
    }

    @Test
    fun translate_mixedCase_preservesCasing() {
        assertEquals("Наруто", KeyboardLayoutTranslator.translate("Yfhenj"))
        assertEquals("Yfhenj", KeyboardLayoutTranslator.translate("Наруто"))
    }
}
