package com.pilldev.zenith.ui.compatibility

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.pilldev.zenith.ui.theme.LightColorScheme
import com.pilldev.zenith.ui.theme.StandardDarkColorScheme
import com.pilldev.zenith.ui.theme.ZenithLightColorScheme
import com.pilldev.zenith.ui.theme.ZenithNeonColorScheme
import com.pilldev.zenith.ui.theme.toAmoled
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertTrue

class WcagContrastCompatibilityTest {
    private fun contrastRatio(
        fg: Color,
        bg: Color,
    ): Double {
        val l1 = fg.luminance().toDouble()
        val l2 = bg.luminance().toDouble()
        val bright = max(l1, l2) + 0.05
        val dark = min(l1, l2) + 0.05
        return bright / dark
    }

    @Test
    fun bannerAndBlockNoticeColorsMeetWcagAaInAllThemes() {
        val schemes = listOf(
            "ZenithLight" to ZenithLightColorScheme,
            "StandardLight" to LightColorScheme,
            "ZenithDark" to ZenithNeonColorScheme,
            "StandardDark" to StandardDarkColorScheme,
            "ZenithAmoled" to ZenithNeonColorScheme.toAmoled(),
            "StandardAmoled" to StandardDarkColorScheme.toAmoled(),
        )

        schemes.forEach { (name, scheme) ->
            val blockRatio = contrastRatio(scheme.onSurface, scheme.surfaceContainerHighest)
            assertTrue(
                blockRatio >= 4.5,
                "$name OptionBlockNotice onSurface/surfaceContainerHighest contrast was $blockRatio (< 4.5)",
            )
            val advisoryRatio = contrastRatio(scheme.onSecondaryContainer, scheme.secondaryContainer)
            assertTrue(
                advisoryRatio >= 4.5,
                "$name OptionAdvisoryBanner onSecondaryContainer/secondaryContainer contrast was $advisoryRatio (< 4.5)",
            )
        }
    }
}
