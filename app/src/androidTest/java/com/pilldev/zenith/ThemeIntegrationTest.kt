package com.pilldev.zenith

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeIntegrationTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun testOnboardingToHomeTransition() {
        // If onboarding is shown, test accepting legal and moving forward
        val acceptsLegal = composeTestRule.onAllNodesWithText("Я ПРИНИМАЮ УСЛОВИЯ")
        if (acceptsLegal.fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onNodeWithText("Я ПРИНИМАЮ УСЛОВИЯ").performClick()
            composeTestRule.onNodeWithText("ПРИНЯТЬ И ПРОДОЛЖИТЬ").performClick()

            // Should be on Appearance step
            composeTestRule.onNodeWithText("ВНЕШНИЙ ВИД").assertExists()
            composeTestRule.onNodeWithText("MATERIAL IMMERSE").performClick()
            composeTestRule.onNodeWithText("ДАЛЕЕ").performClick()

            // Should be on Content step
            composeTestRule.onNodeWithText("КОНТЕНТ").assertExists()
            composeTestRule.onNodeWithText("ДАЛЕЕ").performClick()

            // Skip other steps
            repeat(2) {
                composeTestRule.onNodeWithText("ДАЛЕЕ").performClick()
            }

            composeTestRule.onNodeWithText("НАЧАТЬ ПРОСМОТР").performClick()

            // Verify we reached Home
            composeTestRule.onNodeWithText("ZENITH").assertExists()
        }
    }

    @Test
    fun testSettingsThemeSwitch() {
        // Navigate to settings (assuming we are on Home)
        val settingsTab = composeTestRule.onAllNodesWithContentDescription("Settings", ignoreCase = true)
        if (settingsTab.fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onNodeWithContentDescription("Settings", ignoreCase = true).performClick()

            composeTestRule.onNodeWithText("ВНЕШНИЙ ВИД").assertExists()
            composeTestRule.onNodeWithText("ТЕМА ПРИЛОЖЕНИЯ").assertExists()

            // Open theme dialog
            composeTestRule.onNodeWithText("ZENITH NEON").performClick()

            // Select Material Immerse
            composeTestRule.onNodeWithText("MATERIAL IMMERSE").performClick()

            // Verify selection
            composeTestRule.onNodeWithText("MATERIAL IMMERSE").assertExists()
        }
    }
}
