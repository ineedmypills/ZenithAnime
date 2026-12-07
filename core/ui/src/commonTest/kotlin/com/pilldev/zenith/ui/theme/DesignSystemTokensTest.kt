package com.pilldev.zenith.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesignSystemTokensTest {
    private fun wcagContrast(
        foreground: Color,
        background: Color,
    ): Double {
        val fgLum = foreground.luminance().toDouble()
        val bgLum = background.luminance().toDouble()
        val hi = max(fgLum, bgLum)
        val lo = min(fgLum, bgLum)
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun cornerScaleHasAll10StepsAndNestedRadiusClampsToZero() {
        val shapes = DefaultZenithShapes
        assertEquals(CornerNone, shapes.none)
        assertEquals(CornerExtraSmall, shapes.extraSmall)
        assertEquals(CornerSmall, shapes.small)
        assertEquals(CornerMedium, shapes.medium)
        assertEquals(CornerLarge, shapes.large)
        assertEquals(CornerLargeIncreased, shapes.largeIncreased)
        assertEquals(CornerExtraLarge, shapes.extraLarge)
        assertEquals(CornerExtraLargeIncreased, shapes.extraLargeIncreased)
        assertEquals(CornerExtraExtraLarge, shapes.extraExtraLarge)
        assertEquals(CornerFull, shapes.full)

        assertEquals(12.dp, nestedCornerRadius(outerRadius = 28.dp, padding = 16.dp))
        assertEquals(8.dp, nestedCornerRadius(outerRadius = 20.dp, padding = 12.dp))
        assertEquals(4.dp, nestedCornerRadius(outerRadius = 28.dp, padding = 24.dp))
        assertEquals(0.dp, nestedCornerRadius(outerRadius = 12.dp, padding = 16.dp))
    }

    @Test
    fun amoledColorSchemeKeepsPureBlackSurfaceWithDistinctTonalContainers() {
        val amoledStandard = StandardDarkColorScheme.toAmoled()
        val amoledNeon = ZenithNeonColorScheme.toAmoled()

        listOf(amoledStandard, amoledNeon).forEach { scheme ->
            assertEquals(Color.Black, scheme.background)
            assertEquals(Color.Black, scheme.surface)
            assertEquals(Color.Black, scheme.surfaceDim)
            assertEquals(Color.Black, scheme.surfaceContainerLowest)

            val containerLums =
                listOf(
                    scheme.surfaceContainerLowest.luminance(),
                    scheme.surfaceContainerLow.luminance(),
                    scheme.surfaceContainer.luminance(),
                    scheme.surfaceContainerHigh.luminance(),
                    scheme.surfaceContainerHighest.luminance(),
                    scheme.surfaceBright.luminance(),
                )
            for (i in 0 until containerLums.lastIndex) {
                assertTrue(
                    containerLums[i] < containerLums[i + 1],
                    "Expected strictly increasing luminance at index $i: ${containerLums[i]} vs ${containerLums[i + 1]}",
                )
            }
        }
    }

    @Test
    fun themeAwareSuccessRolesMeetWcagAaContrastInLightAndDark() {
        val schemePairs =
            listOf(
                LightColorScheme to ZenithSemanticColors.Light,
                ZenithLightColorScheme to ZenithSemanticColors.Light,
                StandardDarkColorScheme to ZenithSemanticColors.Dark,
                ZenithNeonColorScheme to ZenithSemanticColors.Dark,
                StandardDarkColorScheme.toAmoled() to ZenithSemanticColors.Dark,
                ZenithNeonColorScheme.toAmoled() to ZenithSemanticColors.Dark,
            )

        schemePairs.forEach { (scheme, semantic) ->
            assertTrue(
                wcagContrast(semantic.success, scheme.surface) >= 4.5,
                "success on surface failed WCAG AA",
            )
            assertTrue(
                wcagContrast(semantic.success, scheme.surfaceContainer) >= 4.5,
                "success on surfaceContainer failed WCAG AA",
            )
            assertTrue(
                wcagContrast(semantic.onSuccess, semantic.success) >= 4.5,
                "onSuccess on success failed WCAG AA",
            )
            assertTrue(
                wcagContrast(semantic.onSuccessContainer, semantic.successContainer) >= 4.5,
                "onSuccessContainer on successContainer failed WCAG AA",
            )
        }
    }

    @Test
    fun zenithLightAndDarkSchemesMeetWcagAaAndStayDistinctFromAmoled() {
        assertFalse(ZenithNeonColorScheme.background == Color.Black)
        assertFalse(ZenithNeonColorScheme.surface == Color.Black)
        assertEquals(Color.Black, ZenithNeonColorScheme.toAmoled().background)

        assertTrue(wcagContrast(ZenithLightColorScheme.primary, ZenithLightColorScheme.surface) >= 4.5)
        assertTrue(wcagContrast(ZenithLightColorScheme.onPrimary, ZenithLightColorScheme.primary) >= 4.5)
        assertTrue(wcagContrast(ZenithLightColorScheme.onSurface, ZenithLightColorScheme.surface) >= 4.5)
        assertTrue(wcagContrast(ZenithLightColorScheme.onSurfaceVariant, ZenithLightColorScheme.surface) >= 4.5)

        assertTrue(wcagContrast(ZenithNeonColorScheme.primary, ZenithNeonColorScheme.surface) >= 4.5)
        assertTrue(wcagContrast(ZenithNeonColorScheme.onPrimary, ZenithNeonColorScheme.primary) >= 4.5)
        assertTrue(wcagContrast(ZenithNeonColorScheme.onSurface, ZenithNeonColorScheme.surface) >= 4.5)
    }

    @Test
    fun brandLogoForegroundPairsMeetWcagAaContrast() {
        assertTrue(wcagContrast(Color.Black, BrandBoosty) >= 4.5)
        assertTrue(wcagContrast(Color.Black, BrandCloudTips) >= 4.5)
        assertTrue(wcagContrast(Color.Black, BrandTelegram) >= 4.5)
        assertTrue(wcagContrast(Color.White, BrandGitHub) >= 4.5)
    }

    @Test
    fun typographyMatchesMaterial3BaselineLetterSpacingAndMotionSchemeModes() {
        assertEquals((-0.25).sp, CustomTypography.displayLarge.letterSpacing)
        assertEquals(0.15.sp, CustomTypography.titleMedium.letterSpacing)
        assertEquals(0.25.sp, CustomTypography.bodyMedium.letterSpacing)

        assertFalse(ZenithMotionScheme.Expressive.isReducedMotion)
        assertTrue(ZenithMotionScheme.Standard.isReducedMotion)
    }
}
