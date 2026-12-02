package com.pilldev.zenith

import com.pilldev.zenith.domain.model.DarkModeConfig
import com.pilldev.zenith.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeResolutionTest {
    @Test
    fun resolveIsDarkTheme_zenithModeForcesDarkRegardlessOfConfigOrSystem() {
        assertTrue(resolveIsDarkTheme(ThemeMode.ZENITH, DarkModeConfig.LIGHT, isSystemDark = false))
        assertTrue(resolveIsDarkTheme(ThemeMode.ZENITH, DarkModeConfig.SYSTEM, isSystemDark = false))
        assertTrue(resolveIsDarkTheme(ThemeMode.ZENITH, DarkModeConfig.DARK, isSystemDark = false))
    }

    @Test
    fun resolveIsDarkTheme_standardAndExpressiveFollowDarkModeConfigAndSystem() {
        assertTrue(resolveIsDarkTheme(ThemeMode.STANDARD, DarkModeConfig.DARK, isSystemDark = false))
        assertFalse(resolveIsDarkTheme(ThemeMode.STANDARD, DarkModeConfig.LIGHT, isSystemDark = true))
        assertTrue(resolveIsDarkTheme(ThemeMode.EXPRESSIVE, DarkModeConfig.SYSTEM, isSystemDark = true))
        assertFalse(resolveIsDarkTheme(ThemeMode.EXPRESSIVE, DarkModeConfig.SYSTEM, isSystemDark = false))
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
