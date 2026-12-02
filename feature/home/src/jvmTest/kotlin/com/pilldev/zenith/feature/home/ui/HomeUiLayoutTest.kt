package com.pilldev.zenith.feature.home.ui

import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.layout.ZenithWidthSizeClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeUiLayoutTest {
    @Test
    fun homeGridColumnCount_adaptsByWidthSizeClassAndMinCardWidth() {
        assertEquals(2, homeGridColumnCount(412.dp, ZenithWidthSizeClass.Compact))
        assertEquals(3, homeGridColumnCount(640.dp, ZenithWidthSizeClass.Medium))
        assertEquals(4, homeGridColumnCount(720.dp, ZenithWidthSizeClass.Medium))
        assertEquals(4, homeGridColumnCount(900.dp, ZenithWidthSizeClass.Expanded))
        assertEquals(5, homeGridColumnCount(1040.dp, ZenithWidthSizeClass.Expanded))
        assertEquals(6, homeGridColumnCount(1280.dp, ZenithWidthSizeClass.Large))
        assertEquals(7, homeGridColumnCount(1680.dp, ZenithWidthSizeClass.ExtraLarge))
    }

    @Test
    fun heroBannerHeight_scalesAcrossCompactHeightAndWidthClasses() {
        assertEquals(240.dp, heroBannerHeight(isCompactHeight = true, widthSizeClass = ZenithWidthSizeClass.Compact))
        assertEquals(480.dp, heroBannerHeight(isCompactHeight = false, widthSizeClass = ZenithWidthSizeClass.Compact))
        assertEquals(420.dp, heroBannerHeight(isCompactHeight = false, widthSizeClass = ZenithWidthSizeClass.Medium))
        assertEquals(410.dp, heroBannerHeight(isCompactHeight = false, widthSizeClass = ZenithWidthSizeClass.Expanded))
        assertEquals(410.dp, heroBannerHeight(isCompactHeight = false, widthSizeClass = ZenithWidthSizeClass.Large))
    }

    @Test
    fun shouldShowLightHeroStatusScrim_activeOnlyInLightThemeWhileHeroIsAtTop() {
        assertTrue(shouldShowLightHeroStatusScrim(isDarkTheme = false, hasHero = true, firstVisibleItemIndex = 0))
        assertFalse(shouldShowLightHeroStatusScrim(isDarkTheme = true, hasHero = true, firstVisibleItemIndex = 0))
        assertFalse(shouldShowLightHeroStatusScrim(isDarkTheme = false, hasHero = false, firstVisibleItemIndex = 0))
        assertFalse(shouldShowLightHeroStatusScrim(isDarkTheme = false, hasHero = true, firstVisibleItemIndex = 1))
    }
}
