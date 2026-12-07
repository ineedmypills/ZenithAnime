package com.pilldev.zenith

import com.pilldev.zenith.domain.model.DarkModeConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeResolutionTest {
    @Test
    fun resolveIsDarkTheme_followsDarkModeConfigAndSystem() {
        assertTrue(resolveIsDarkTheme(DarkModeConfig.DARK, isSystemDark = false))
        assertTrue(resolveIsDarkTheme(DarkModeConfig.DARK, isSystemDark = true))
        assertFalse(resolveIsDarkTheme(DarkModeConfig.LIGHT, isSystemDark = true))
        assertFalse(resolveIsDarkTheme(DarkModeConfig.LIGHT, isSystemDark = false))
        assertTrue(resolveIsDarkTheme(DarkModeConfig.SYSTEM, isSystemDark = true))
        assertFalse(resolveIsDarkTheme(DarkModeConfig.SYSTEM, isSystemDark = false))
    }

    @Test
    fun resolveSystemBarAppearance_usesLightIconsInDarkThemeAndDarkIconsInLightTheme() {
        val darkAppearance = resolveSystemBarAppearance(isDarkTheme = true)
        assertEquals(
            SystemBarAppearance(useLightStatusBars = false, useLightNavigationBars = false),
            darkAppearance,
        )

        val lightAppearance = resolveSystemBarAppearance(isDarkTheme = false)
        assertEquals(
            SystemBarAppearance(useLightStatusBars = true, useLightNavigationBars = true),
            lightAppearance,
        )
    }
}
