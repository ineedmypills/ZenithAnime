package com.pilldev.zenith.navigation.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.SegmentedListGap
import com.pilldev.zenith.ui.theme.segmentedItemShape
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.close_content_description
import zenith.core.ui.generated.resources.desktop_shortcuts_back_escape
import zenith.core.ui.generated.resources.desktop_shortcuts_cheatsheet
import zenith.core.ui.generated.resources.desktop_shortcuts_command_palette
import zenith.core.ui.generated.resources.desktop_shortcuts_fullscreen
import zenith.core.ui.generated.resources.desktop_shortcuts_key_or
import zenith.core.ui.generated.resources.desktop_shortcuts_key_space
import zenith.core.ui.generated.resources.desktop_shortcuts_open_import
import zenith.core.ui.generated.resources.desktop_shortcuts_open_store
import zenith.core.ui.generated.resources.desktop_shortcuts_player_close
import zenith.core.ui.generated.resources.desktop_shortcuts_player_play_pause
import zenith.core.ui.generated.resources.desktop_shortcuts_player_seek
import zenith.core.ui.generated.resources.desktop_shortcuts_section_general
import zenith.core.ui.generated.resources.desktop_shortcuts_section_navigation
import zenith.core.ui.generated.resources.desktop_shortcuts_section_player
import zenith.core.ui.generated.resources.desktop_shortcuts_tab_bookmarks
import zenith.core.ui.generated.resources.desktop_shortcuts_tab_home
import zenith.core.ui.generated.resources.desktop_shortcuts_tab_search
import zenith.core.ui.generated.resources.desktop_shortcuts_tab_settings
import zenith.core.ui.generated.resources.desktop_shortcuts_title

public data class ShortcutItem(
    val keys: String,
    val description: String,
)

public data class ShortcutCategory(
    val title: String,
    val items: List<ShortcutItem>,
)

@Composable
public fun ShortcutsDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val generalSection = stringResource(Res.string.desktop_shortcuts_section_general)
    val navSection = stringResource(Res.string.desktop_shortcuts_section_navigation)
    val playerSection = stringResource(Res.string.desktop_shortcuts_section_player)

    val cmdPalette = stringResource(Res.string.desktop_shortcuts_command_palette)
    val cheatSheet = stringResource(Res.string.desktop_shortcuts_cheatsheet)
    val fullscreen = stringResource(Res.string.desktop_shortcuts_fullscreen)
    val backEsc = stringResource(Res.string.desktop_shortcuts_back_escape)

    val tabHome = stringResource(Res.string.desktop_shortcuts_tab_home)
    val tabSearch = stringResource(Res.string.desktop_shortcuts_tab_search)
    val tabBookmarks = stringResource(Res.string.desktop_shortcuts_tab_bookmarks)
    val tabSettings = stringResource(Res.string.desktop_shortcuts_tab_settings)
    val openStore = stringResource(Res.string.desktop_shortcuts_open_store)
    val openImport = stringResource(Res.string.desktop_shortcuts_open_import)

    val playPause = stringResource(Res.string.desktop_shortcuts_player_play_pause)
    val seek = stringResource(Res.string.desktop_shortcuts_player_seek)
    val playerClose = stringResource(Res.string.desktop_shortcuts_player_close)

    val keySpace = stringResource(Res.string.desktop_shortcuts_key_space)
    val keyOr = stringResource(Res.string.desktop_shortcuts_key_or)

    val categories =
        remember(
            generalSection, navSection, playerSection,
            cmdPalette, cheatSheet, fullscreen, backEsc,
            tabHome, tabSearch, tabBookmarks, tabSettings,
            openStore, openImport, playPause, seek, playerClose,
            keySpace, keyOr,
        ) {
            listOf(
                ShortcutCategory(
                    title = generalSection,
                    items =
                        listOf(
                            ShortcutItem(keys = "Ctrl + K / Ctrl + P", description = cmdPalette),
                            ShortcutItem(keys = "Ctrl + /  $keyOr  F1", description = cheatSheet),
                            ShortcutItem(keys = "F11", description = fullscreen),
                            ShortcutItem(keys = "Esc", description = backEsc),
                        ),
                ),
                ShortcutCategory(
                    title = navSection,
                    items =
                        listOf(
                            ShortcutItem(keys = "Ctrl + 1", description = tabHome),
                            ShortcutItem(keys = "Ctrl + 2  $keyOr  Ctrl + F", description = tabSearch),
                            ShortcutItem(keys = "Ctrl + 3", description = tabBookmarks),
                            ShortcutItem(keys = "Ctrl + 4  $keyOr  Ctrl + ,", description = tabSettings),
                            ShortcutItem(keys = "Ctrl + Shift + P", description = openStore),
                            ShortcutItem(keys = "Ctrl + Shift + I", description = openImport),
                        ),
                ),
                ShortcutCategory(
                    title = playerSection,
                    items =
                        listOf(
                            ShortcutItem(keys = "$keySpace  $keyOr  K", description = playPause),
                            ShortcutItem(keys = "← / →  $keyOr  J / L", description = seek),
                            ShortcutItem(keys = "Esc", description = playerClose),
                        ),
                ),
            )
        }

    val focusRequester = remember { FocusRequester() }
    val closeInteraction = remember { MutableInteractionSource() }
    val horizontalMargin = LocalZenithWidthSizeClass.current.horizontalMargin
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier =
                modifier
                    .systemBarsPadding()
                    .padding(horizontal = horizontalMargin, vertical = 24.dp)
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .focusRequester(focusRequester)
                    .focusable()
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                            onDismiss()
                            true
                        } else {
                            false
                        }
                    },
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.desktop_shortcuts_title),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    IconButton(
                        onClick = onDismiss,
                        interactionSource = closeInteraction,
                        modifier =
                            Modifier
                                .minimumInteractiveComponentSize()
                                .zenithPointerHand()
                                .zenithFocusRing(
                                    shape = CircleShape,
                                    interactionSource = closeInteraction,
                                    focusable = false,
                                ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(Res.string.close_content_description),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(
                        items = categories,
                        key = { it.title },
                    ) { category ->
                        ShortcutCategorySection(category = category)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutCategorySection(category: ShortcutCategory) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = category.title,
            style = LocalEmphasizedTypography.current.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListGap)) {
            category.items.forEachIndexed { index, item ->
                ShortcutRow(
                    item = item,
                    shape = segmentedItemShape(index, category.items.size),
                )
            }
        }
    }
}

@Composable
private fun ShortcutRow(
    item: ShortcutItem,
    shape: androidx.compose.ui.graphics.Shape,
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Text(
                    text = item.keys,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}
