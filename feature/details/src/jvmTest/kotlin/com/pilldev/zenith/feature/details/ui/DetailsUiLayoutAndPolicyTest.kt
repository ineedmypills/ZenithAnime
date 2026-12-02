package com.pilldev.zenith.feature.details.ui

import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.feature.details.ui.components.resolvePreferredVoiceover
import com.pilldev.zenith.feature.details.ui.components.resolveSeasonEpisodeColumns
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.ui.layout.ZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DetailsUiLayoutAndPolicyTest {
    @Test
    fun landscapeExpanded427dpAndTv540dpTriggerShortHeightDetailsLayout() {
        assertTrue(shouldUseShortHeightDetailsLayout(viewportHeight = 427.dp, isCompactHeight = true))
        assertTrue(shouldUseShortHeightDetailsLayout(viewportHeight = 540.dp, isCompactHeight = false))
        assertFalse(shouldUseShortHeightDetailsLayout(viewportHeight = 800.dp, isCompactHeight = false))
    }

    @Test
    fun desktopLeftColumnAndHeroHeaderScaleDownOnShortHeights() {
        val compactLeft = calculateDesktopLeftColumnWidth(viewportHeight = 427.dp, isShortHeight = true)
        assertEquals(170.8f, compactLeft.value, 0.01f)
        assertEquals(300.dp, calculateDesktopLeftColumnWidth(viewportHeight = 800.dp, isShortHeight = false))

        val heroHeight = calculateHeroHeaderHeight(viewportHeight = 427.dp, isShortHeight = true)
        assertEquals(239.12f, heroHeight.value, 0.01f)
        assertEquals(500.dp, calculateHeroHeaderHeight(viewportHeight = 800.dp, isShortHeight = false))

        val posterHeight = calculateHeroPosterHeight(heroHeight = heroHeight, isShortHeight = true)
        assertEquals(167.12f, posterHeight.value, 0.01f)
    }

    @Test
    fun widthSizeClassSeparatesCompactFromMediumAndAdaptiveSeasonColumns() {
        assertEquals(16.dp, ZenithWidthSizeClass.Compact.horizontalMargin)
        assertEquals(24.dp, ZenithWidthSizeClass.Medium.horizontalMargin)
        assertEquals(24.dp, ZenithWidthSizeClass.Expanded.horizontalMargin)

        assertEquals(2, resolveSeasonEpisodeColumns(ZenithWidthSizeClass.Compact))
        assertEquals(3, resolveSeasonEpisodeColumns(ZenithWidthSizeClass.Medium))
        assertEquals(3, resolveSeasonEpisodeColumns(ZenithWidthSizeClass.Expanded))
    }

    @Test
    fun resolveAnimeShareUrlPrefersExternalHttpsUrlAndFallsBackToId() {
        val withExternalUrl =
            Anime(
                id = 42,
                name = "Test",
                mediaRef =
                    MediaRef(
                        id = MediaId("42"),
                        externalIds = mapOf(ProviderId("url") to "https://example.org/anime/42"),
                    ),
            )
        assertEquals("https://example.org/anime/42", resolveAnimeShareUrl(withExternalUrl))

        val withoutExternalUrl = Anime(id = 42, name = "Test")
        assertEquals(null, resolveAnimeShareUrl(withoutExternalUrl))
    }

    @Test
    fun resolvePreferredVoiceoverStrictlyRespectsProviderOrderWithoutHardcoding() {
        val sources =
            listOf(
                VideoSource(name = "provider-a", translationName = "Studio A"),
                VideoSource(name = "crunchyroll", translationName = "Crunchyroll"),
            )
        assertEquals("Studio A", resolvePreferredVoiceover(sources))
        assertNull(resolvePreferredVoiceover(emptyList()))
    }
}
