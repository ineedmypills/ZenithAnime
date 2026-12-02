package com.pilldev.zenith.desktop.test

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.pilldev.zenith.desktop.control.ComposeSemanticsDumper as ControlComposeSemanticsDumper

public fun ComposeContentTestRule.dumpSemanticsTree(useUnmergedTree: Boolean = false): String {
    val rootNodes = onAllNodes(isRoot(), useUnmergedTree = useUnmergedTree).fetchSemanticsNodes()
    return rootNodes.joinToString(separator = "\n") { ControlComposeSemanticsDumper.dumpTree(it) }
}

public fun ComposeContentTestRule.dumpSemanticsJson(useUnmergedTree: Boolean = false): String {
    val rootNodes = onAllNodes(isRoot(), useUnmergedTree = useUnmergedTree).fetchSemanticsNodes()
    return if (rootNodes.size <= 1) {
        rootNodes.firstOrNull()?.let { ControlComposeSemanticsDumper.dumpJson(it) } ?: "[]"
    } else {
        rootNodes.joinToString(prefix = "[", separator = ",", postfix = "]") {
            ControlComposeSemanticsDumper.dumpJson(it)
        }
    }
}

public fun ComposeContentTestRule.clickTag(tag: String): SemanticsNodeInteraction =
    onNodeWithTag(tag).apply {
        performClick()
    }

public fun ComposeContentTestRule.inputText(
    tag: String,
    text: String,
    clearFirst: Boolean = true,
): SemanticsNodeInteraction =
    onNodeWithTag(tag).apply {
        if (clearFirst) {
            performTextClearance()
        }
        performTextInput(text)
    }

public fun ComposeContentTestRule.assertTagExists(tag: String): SemanticsNodeInteraction =
    onNodeWithTag(tag).apply {
        assertExists()
    }

public fun ComposeContentTestRule.assertTagDisplayed(tag: String): SemanticsNodeInteraction =
    onNodeWithTag(tag).apply {
        assertIsDisplayed()
    }

public fun ComposeContentTestRule.assertTagText(
    tag: String,
    expectedText: String,
): SemanticsNodeInteraction =
    onNodeWithTag(tag).apply {
        assertTextEquals(expectedText)
    }

public fun ComposeContentTestRule.assertTagContainsText(
    tag: String,
    substring: String,
    substringMatch: Boolean = true,
): SemanticsNodeInteraction =
    onNodeWithTag(tag).apply {
        assertTextContains(substring, substring = substringMatch)
    }
