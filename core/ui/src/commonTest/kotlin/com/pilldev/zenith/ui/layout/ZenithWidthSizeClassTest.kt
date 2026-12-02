package com.pilldev.zenith.ui.layout

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ZenithWidthSizeClassTest {
    @Test
    fun breakpointsClassifyAllFiveMaterial3ExpressiveWidthTiers() {
        assertEquals(ZenithWidthSizeClass.Compact, ZenithWidthSizeClass.fromWidth(0.dp))
        assertEquals(ZenithWidthSizeClass.Compact, ZenithWidthSizeClass.fromWidth(599.dp))

        assertEquals(ZenithWidthSizeClass.Medium, ZenithWidthSizeClass.fromWidth(600.dp))
        assertEquals(ZenithWidthSizeClass.Medium, ZenithWidthSizeClass.fromWidth(839.dp))

        assertEquals(ZenithWidthSizeClass.Expanded, ZenithWidthSizeClass.fromWidth(840.dp))
        assertEquals(ZenithWidthSizeClass.Expanded, ZenithWidthSizeClass.fromWidth(1199.dp))

        assertEquals(ZenithWidthSizeClass.Large, ZenithWidthSizeClass.fromWidth(1200.dp))
        assertEquals(ZenithWidthSizeClass.Large, ZenithWidthSizeClass.fromWidth(1599.dp))

        assertEquals(ZenithWidthSizeClass.ExtraLarge, ZenithWidthSizeClass.fromWidth(1600.dp))
        assertEquals(ZenithWidthSizeClass.ExtraLarge, ZenithWidthSizeClass.fromWidth(2560.dp))
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    @Test
    fun horizontalMarginMatchesCanonical16DpAnd24DpRules() {
        assertEquals(16.dp, ZenithWidthSizeClass.Compact.horizontalMargin)
        assertEquals(24.dp, ZenithWidthSizeClass.Medium.horizontalMargin)
        assertEquals(24.dp, ZenithWidthSizeClass.Expanded.horizontalMargin)
        assertEquals(24.dp, ZenithWidthSizeClass.Large.horizontalMargin)
        assertEquals(24.dp, ZenithWidthSizeClass.ExtraLarge.horizontalMargin)

        val compactWindow = WindowSizeClass.calculateFromSize(DpSize(400.dp, 800.dp))
        val mediumWindow = WindowSizeClass.calculateFromSize(DpSize(700.dp, 800.dp))
        val expandedWindow = WindowSizeClass.calculateFromSize(DpSize(1280.dp, 800.dp))
        assertEquals(16.dp, compactWindow.horizontalMargin)
        assertEquals(24.dp, mediumWindow.horizontalMargin)
        assertEquals(24.dp, expandedWindow.horizontalMargin)
    }

    @Test
    fun widthTierPredicateHelpersReflectHierarchy() {
        assertTrue(ZenithWidthSizeClass.Compact.isCompactWidth)
        assertFalse(ZenithWidthSizeClass.Compact.isAtLeastMediumWidth)

        assertTrue(ZenithWidthSizeClass.Large.isLargeWidth)
        assertTrue(ZenithWidthSizeClass.Large.isAtLeastMediumWidth)
        assertTrue(ZenithWidthSizeClass.Large.isAtLeastExpandedWidth)
        assertTrue(ZenithWidthSizeClass.Large.isAtLeastLargeWidth)

        assertTrue(ZenithWidthSizeClass.ExtraLarge.isExtraLargeWidth)
        assertTrue(ZenithWidthSizeClass.ExtraLarge.isAtLeastLargeWidth)
    }
}
