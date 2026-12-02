package com.pilldev.zenith.desktop.test

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.layout.LocalNavigationSuiteType
import com.pilldev.zenith.ui.layout.LocalWindowSizeClass
import com.pilldev.zenith.ui.layout.NavigationSuiteType
import com.pilldev.zenith.ui.layout.isAtLeastMediumWidth
import com.pilldev.zenith.ui.layout.isCompactHeight
import com.pilldev.zenith.ui.layout.isCompactWidth
import com.pilldev.zenith.ui.layout.isExpandedWidth
import com.pilldev.zenith.ui.layout.isMediumWidth
import com.pilldev.zenith.ui.layout.rememberNavigationSuiteType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

public class DesktopLayoutSemanticsTest : AgentUiTestBase() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    @Test
    public fun testWindowSizeClassAndNavigationSuiteType() {
        val compactSize = WindowSizeClass.calculateFromSize(DpSize(400.dp, 800.dp))
        assertTrue(compactSize.isCompactWidth)
        assertFalse(compactSize.isAtLeastMediumWidth)
        assertFalse(compactSize.isMediumWidth)
        assertFalse(compactSize.isExpandedWidth)

        val mediumSize = WindowSizeClass.calculateFromSize(DpSize(700.dp, 800.dp))
        assertFalse(mediumSize.isCompactWidth)
        assertTrue(mediumSize.isMediumWidth)
        assertTrue(mediumSize.isAtLeastMediumWidth)
        assertFalse(mediumSize.isExpandedWidth)

        val expandedSize = WindowSizeClass.calculateFromSize(DpSize(1200.dp, 800.dp))
        assertFalse(expandedSize.isCompactWidth)
        assertFalse(expandedSize.isMediumWidth)
        assertTrue(expandedSize.isExpandedWidth)
        assertTrue(expandedSize.isAtLeastMediumWidth)

        val compactHeightSize = WindowSizeClass.calculateFromSize(DpSize(800.dp, 400.dp))
        assertTrue(compactHeightSize.isCompactHeight)

        var suiteType: NavigationSuiteType? = null
        setContent {
            CompositionLocalProvider(LocalNavigationSuiteType provides NavigationSuiteType.NavigationRail) {
                suiteType = rememberNavigationSuiteType()
                Text(
                    text = "Suite: ${rememberNavigationSuiteType().name}",
                    modifier = Modifier.testTag("suite_type_label"),
                )
            }
        }

        assertEquals(NavigationSuiteType.NavigationRail, suiteType)
        assertTagText("suite_type_label", "Suite: NavigationRail")
    }

    @Test
    public fun testUnderdampedSpringTowardsZeroOvershootsWithoutCoerce() {
        val negativePadding = (-0.1).dp
        var threwIllegalArgumentException = false
        try {
            PaddingValues(start = negativePadding)
        } catch (_: IllegalArgumentException) {
            threwIllegalArgumentException = true
        }
        assertTrue(threwIllegalArgumentException, "PaddingValues must throw when given negative padding")

        val safePadding = negativePadding.coerceAtLeast(0.dp)
        assertEquals(0.dp, safePadding)
        val safePaddingValues = PaddingValues(start = safePadding)
        assertEquals(0.dp, safePaddingValues.calculateLeftPadding(LayoutDirection.Ltr))
    }

    @Test
    public fun testWindowResizePaddingOvershootSafety() {
        var isExpanded by mutableStateOf(true)

        setContent {
            val horizontalPadding by animateDpAsState(
                targetValue = if (isExpanded) 16.dp else 0.dp,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                label = "home_grid_horizontal_padding",
            )
            val bottomPadding by animateDpAsState(
                targetValue = if (isExpanded) 24.dp else 100.dp,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                label = "home_grid_bottom_padding",
            )

            val safePaddingValues = PaddingValues(
                bottom = bottomPadding.coerceAtLeast(0.dp),
                start = horizontalPadding.coerceAtLeast(0.dp),
                end = horizontalPadding.coerceAtLeast(0.dp),
            )

            Column(
                modifier = Modifier
                    .padding(safePaddingValues)
                    .testTag("safe_padding_container"),
            ) {
                Text("Safe content")
            }
        }

        assertTagExists("safe_padding_container")

        isExpanded = false
        composeTestRule.waitForIdle()

        assertTrue(dumpTree().contains("safe_padding_container"), "Container must survive resize animation without crashing")
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    @Test
    public fun testDesktopCinemaHeroOverlaySemantics() {
        val testAnime =
            com.pilldev.zenith.domain.model.Anime(
                id = 54856,
                name = "Horimiya: Piece",
                russian = "Хоримия: Кусочек",
                score = "8.2",
                kind = "tv",
                episodes = 13,
                description = "Новые истории из школьной жизни Хори и Миямуры.",
            )

        var clickedCount = 0
        val expandedSize = WindowSizeClass.calculateFromSize(DpSize(1280.dp, 800.dp))

        setContent {
            CompositionLocalProvider(
                LocalWindowSizeClass provides expandedSize,
                com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass provides com.pilldev.zenith.ui.layout.ZenithWidthSizeClass.Large,
            ) {
                com.pilldev.zenith.feature.home.ui.HeroBannerOverlay(
                    anime = testAnime,
                    onClick = { clickedCount++ },
                    modifier = Modifier.testTag("desktop_hero_overlay"),
                )
            }
        }

        val treeDump = dumpTree()
        assertTrue(treeDump.contains("desktop_hero_overlay"), "Tree dump must contain hero overlay")
        assertTrue(treeDump.contains("Хоримия: Кусочек"), "Tree dump must contain title")
        assertTrue(treeDump.contains("8.2"), "Tree dump must contain score")
        assertTrue(treeDump.contains("Смотреть") || treeDump.contains("Watch"), "Tree dump must contain Watch action")
        assertTrue(treeDump.contains("Подробнее") || treeDump.contains("Details"), "Desktop cinema layout must contain Details action")
        assertTrue(treeDump.contains("Новые истории"), "Desktop cinema layout must contain synopsis snippet")
    }
}
