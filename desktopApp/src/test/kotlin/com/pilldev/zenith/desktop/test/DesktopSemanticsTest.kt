package com.pilldev.zenith.desktop.test

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.pilldev.zenith.desktop.di.create
import com.pilldev.zenith.ui.components.CatalogTag
import com.pilldev.zenith.ui.components.CatalogText
import com.pilldev.zenith.ui.components.DesktopNavDestination
import com.pilldev.zenith.ui.components.DesktopNavigationRail
import com.pilldev.zenith.ui.components.ZenithRollingDigits
import com.pilldev.zenith.ui.components.ZenithRollingTimeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

public class DesktopSemanticsTest : AgentUiTestBase() {
    @Test
    public fun testSearchInputAndCanonicalQueries() {
        setContent {
            var query by remember { mutableStateOf("") }
            var submittedQuery by remember { mutableStateOf("") }

            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search") },
                    modifier = Modifier.testTag("search_input"),
                )
                Button(
                    onClick = { submittedQuery = query },
                    modifier = Modifier.testTag("submit_search_button"),
                ) {
                    Text("Search")
                }
                Text(
                    text = "Active Query: $submittedQuery",
                    modifier = Modifier.testTag("active_query_label"),
                )
            }
        }

        // Verify Semantics Tree Text dump
        val treeDump = dumpTree()
        assertTrue(treeDump.contains("search_input"), "Tree dump must contain search_input tag")
        assertTrue(treeDump.contains("submit_search_button"), "Tree dump must contain submit_search_button tag")
        assertTrue(treeDump.contains("active_query_label"), "Tree dump must contain active_query_label tag")

        // Input Canonical Anime 1: Horimiya: Piece
        inputText("search_input", "Horimiya: Piece")
        assertTagContainsText("search_input", "Horimiya: Piece")
        clickTag("submit_search_button")
        assertTagText("active_query_label", "Active Query: Horimiya: Piece")

        // Input Canonical Anime 2: Yakusoku no Neverland
        inputText("search_input", "Yakusoku no Neverland")
        assertTagContainsText("search_input", "Yakusoku no Neverland")
        clickTag("submit_search_button")
        assertTagText("active_query_label", "Active Query: Yakusoku no Neverland")

        // Input Canonical Anime 3: Bocchi the Rock!
        inputText("search_input", "Bocchi the Rock!")
        assertTagContainsText("search_input", "Bocchi the Rock!")
        clickTag("submit_search_button")
        assertTagText("active_query_label", "Active Query: Bocchi the Rock!")
    }

    @Test
    public fun testDesktopNavigationRailSemantics() {
        var currentDestination = DesktopNavDestination.HOME

        setContent {
            var selected by remember { mutableStateOf(DesktopNavDestination.HOME) }
            DesktopNavigationRail(
                selectedDestination = selected,
                onDestinationSelected = {
                    selected = it
                    currentDestination = it
                },
            )
        }

        val treeDump = dumpTree()
        assertTrue(treeDump.contains("nav_dest_home"), "Tree dump must contain nav_dest_home")
        assertTrue(treeDump.contains("nav_dest_search"), "Tree dump must contain nav_dest_search")
        assertTrue(treeDump.contains("nav_dest_bookmarks"), "Tree dump must contain nav_dest_bookmarks")
        assertTrue(treeDump.contains("nav_dest_settings"), "Tree dump must contain nav_dest_settings")

        // Navigate to Search
        clickTag("nav_dest_search")
        assertEquals(DesktopNavDestination.SEARCH, currentDestination)

        // Navigate to Bookmarks
        clickTag("nav_dest_bookmarks")
        assertEquals(DesktopNavDestination.BOOKMARKS, currentDestination)

        // Navigate to Settings
        clickTag("nav_dest_settings")
        assertEquals(DesktopNavDestination.SETTINGS, currentDestination)

        // Return to Home
        clickTag("nav_dest_home")
        assertEquals(DesktopNavDestination.HOME, currentDestination)
    }

    @Test
    public fun testCatalogMarkdownSemantics() {
        var clickedTag: CatalogTag? = null
        setContent {
            CatalogText(
                text = "Привет [b]мир[/b]! Персонаж: [character=54856]Кёко Хори[/character]. ||Это спойлер||",
                onTagAction = { clickedTag = it },
            )
        }

        val treeDump = dumpTree()
        assertTrue(treeDump.isNotEmpty(), "Tree dump for CatalogText must not be empty")
        assertTrue(
            treeDump.contains("Спойлер") || treeDump.contains("Spoiler"),
            "Tree dump must render spoiler header",
        )
    }

    @Test
    public fun testFilterAndToggleSemantics() {
        var isFilterSelected by mutableStateOf(false)
        var isSwitchChecked by mutableStateOf(false)

        setContent {
            Column {
                androidx.compose.material3.FilterChip(
                    selected = isFilterSelected,
                    onClick = { isFilterSelected = !isFilterSelected },
                    label = { Text("Ongoing") },
                    modifier = Modifier.testTag("filter_chip_ongoing"),
                )
                androidx.compose.material3.Switch(
                    checked = isSwitchChecked,
                    onCheckedChange = { isSwitchChecked = it },
                    modifier = Modifier.testTag("amoled_toggle_switch"),
                )
            }
        }

        val treeDump = dumpTree()
        assertTrue(treeDump.contains("filter_chip_ongoing"))
        assertTrue(treeDump.contains("amoled_toggle_switch"))

        clickTag("filter_chip_ongoing")
        assertTrue(isFilterSelected)

        clickTag("amoled_toggle_switch")
        assertTrue(isSwitchChecked)
    }

    @Test
    public fun testRollingDigitsAndRollingTimeTextSemantics() {
        var currentMs by mutableStateOf(65_000L)
        var speedText by mutableStateOf("1.0×")

        setContent {
            Column {
                ZenithRollingTimeText(
                    currentPositionMs = currentMs,
                    durationMs = 145_000L,
                    modifier = Modifier.testTag("rolling_time_text"),
                )
                ZenithRollingDigits(
                    text = speedText,
                    modifier = Modifier.testTag("rolling_speed_text"),
                )
            }
        }

        var treeDump = dumpTree()
        assertTrue(treeDump.contains("01:05"), "Must render formatted minutes and seconds for 65s")
        assertTrue(treeDump.contains("02:25"), "Must render duration 145s")
        assertTrue(treeDump.contains("1.0×"), "Must render initial speed text")

        // Update timecode and speed dynamically
        currentMs = 3_665_000L // 1:01:05
        speedText = "1.75×"

        treeDump = dumpTree()
        assertTrue(treeDump.contains("1:01:05"), "Must render hour timecode for 3665s")
        assertTrue(treeDump.contains("1.75×"), "Must render updated speed text")
    }

    @Test
    public fun testDesktopShortcutsDialogSemantics() {
        var dismissed = false

        setContent {
            com.pilldev.zenith.navigation.ui.ShortcutsDialog(
                onDismiss = { dismissed = true },
            )
        }

        val treeDump = dumpTree()
        assertTrue(
            treeDump.contains("Горячие клавиши") || treeDump.contains("Hotkeys"),
            "Must contain shortcuts title",
        )
        assertTrue(treeDump.contains("Ctrl + K"), "Must list command palette shortcut")
        assertTrue(treeDump.contains("F11"), "Must list fullscreen shortcut")
        assertTrue(treeDump.contains("Esc"), "Must list escape shortcut")
        assertTrue(treeDump.contains("Ctrl + 1"), "Must list home shortcut")
        assertTrue(
            treeDump.contains("Пробел") || treeDump.contains("Space"),
            "Must list space shortcut for player",
        )
    }

    @Test
    public fun testDesktopCommandPaletteDialogSemantics() {
        val lifecycle = LifecycleRegistry()
        val context = DefaultComponentContext(lifecycle)
        val component = com.pilldev.zenith.desktop.di.DesktopApplicationComponent::class.create()
        val root = component.rootComponentFactory(context) {}
        var dismissed = false
        var fullscreenToggled = false
        var themeToggled = false

        setContent {
            com.pilldev.zenith.navigation.ui.CommandPaletteDialog(
                rootComponent = root,
                onDismiss = { dismissed = true },
                onToggleFullscreen = { fullscreenToggled = true },
                onToggleTheme = { themeToggled = true },
            )
        }

        val treeDump = dumpTree()
        assertTrue(
            treeDump.contains("Перейти на главную") || treeDump.contains("Go to home"),
            "Must contain Home action",
        )
        assertTrue(
            treeDump.contains("Поиск аниме") || treeDump.contains("Search anime"),
            "Must contain Search action",
        )
        assertTrue(
            treeDump.contains("Мои закладки") || treeDump.contains("My bookmarks"),
            "Must contain Bookmarks action",
        )
        assertTrue(
            treeDump.contains("Магазин расширений") || treeDump.contains("Extension store"),
            "Must contain Store action",
        )
        assertTrue(treeDump.contains("Ctrl+1"), "Must display shortcut badges")
    }
}
