package com.pilldev.zenith.desktop.test

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Rule

/**
 * Base test harness for autonomous AI agent Compose UI verification.
 * Provides direct access to Semantics Tree dumping and UI interaction APIs.
 */
public abstract class AgentUiTestBase {
    @get:Rule
    public val composeTestRule: ComposeContentTestRule = createComposeRule()

    /**
     * Sets the root composable content for testing.
     */
    protected fun setContent(composable: @Composable () -> Unit) {
        composeTestRule.setContent(composable)
    }

    /**
     * Dumps the Semantics Tree as a human-readable text hierarchy.
     */
    protected fun dumpTree(useUnmergedTree: Boolean = false): String =
        composeTestRule.dumpSemanticsTree(
            useUnmergedTree,
        )

    /**
     * Dumps the Semantics Tree as a structured JSON string for AI agents.
     */
    protected fun dumpJson(useUnmergedTree: Boolean = false): String =
        composeTestRule.dumpSemanticsJson(
            useUnmergedTree,
        )

    /**
     * Simulates a click on an element with the given testTag.
     */
    protected fun clickTag(tag: String): SemanticsNodeInteraction = composeTestRule.clickTag(tag)

    /**
     * Inputs text into an editable element with the given testTag.
     */
    protected fun inputText(
        tag: String,
        text: String,
        clearFirst: Boolean = true,
    ): SemanticsNodeInteraction = composeTestRule.inputText(tag, text, clearFirst)

    /**
     * Asserts that an element with the given testTag exists in the hierarchy.
     */
    protected fun assertTagExists(tag: String): SemanticsNodeInteraction = composeTestRule.assertTagExists(tag)

    /**
     * Asserts that an element with the given testTag is displayed.
     */
    protected fun assertTagDisplayed(tag: String): SemanticsNodeInteraction = composeTestRule.assertTagDisplayed(tag)

    /**
     * Asserts that an element with the given testTag has the specified text.
     */
    protected fun assertTagText(
        tag: String,
        expectedText: String,
    ): SemanticsNodeInteraction = composeTestRule.assertTagText(tag, expectedText)

    /**
     * Asserts that an element with the given testTag contains the specified text substring.
     */
    protected fun assertTagContainsText(
        tag: String,
        substring: String,
        substringMatch: Boolean = true,
    ): SemanticsNodeInteraction = composeTestRule.assertTagContainsText(tag, substring, substringMatch)
}
