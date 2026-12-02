package com.pilldev.zenith.ui.components

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class AppIconVariantTest {
    @Test
    fun fromId_resolvesAllKnownVariantsCorrectly() {
        assertEquals(AppIconVariant.PRIMARY, AppIconVariant.fromId("primary"))
        assertEquals(AppIconVariant.PRIMARY_INVERTED, AppIconVariant.fromId("primary_inverted"))
        assertEquals(AppIconVariant.SECONDARY, AppIconVariant.fromId("secondary"))
        assertEquals(AppIconVariant.SECONDARY_INVERTED, AppIconVariant.fromId("secondary_inverted"))
    }

    @Test
    fun fromId_fallsBackToPrimaryForUnknownOrBlankIds() {
        assertEquals(AppIconVariant.PRIMARY, AppIconVariant.fromId("unknown"))
        assertEquals(AppIconVariant.PRIMARY, AppIconVariant.fromId(""))
        assertEquals(AppIconVariant.PRIMARY, AppIconVariant.fromId("random_string_123"))
    }

    @Test
    fun allEntriesHaveUniqueIds() {
        val ids = AppIconVariant.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "All icon variant IDs must be strictly unique")
    }

    @Test
    fun zenithIconPainter_initializesProperlyAcrossAllVariants() {
        for (variant in AppIconVariant.entries) {
            val painter = ZenithIconPainter(variant = variant)
            assertNotNull(painter)
            assertEquals(Size(128f, 128f), painter.intrinsicSize)
        }

        val customPainter =
            ZenithIconPainter(
                bgColor = Color.Green,
                boltColor = Color.Black,
            )
        assertNotNull(customPainter)
        assertEquals(Size(128f, 128f), customPainter.intrinsicSize)
    }
}
