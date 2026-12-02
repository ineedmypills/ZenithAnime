package com.pilldev.zenith.navigation.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pilldev.zenith.navigation.RootComponent
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.ZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.close_content_description
import zenith.core.ui.generated.resources.desktop_command_palette_hint
import zenith.core.ui.generated.resources.desktop_command_palette_no_results
import zenith.core.ui.generated.resources.desktop_command_palette_search_placeholder

@Composable
public fun CommandPaletteDialog(
    rootComponent: RootComponent,
    onDismiss: () -> Unit,
    onToggleFullscreen: () -> Unit = {},
    onToggleTheme: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val allItems =
        rememberPaletteItems(
            rootComponent = rootComponent,
            onDismiss = onDismiss,
            onToggleFullscreen = onToggleFullscreen,
            onToggleTheme = onToggleTheme,
        )

    var query by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    var selectedIndex by rememberSaveable { mutableStateOf(0) }
    val listState = rememberLazyListState()

    val filteredItems =
        remember(query, allItems) {
            val q = query.trim().lowercase()
            if (q.isEmpty()) {
                allItems
            } else {
                allItems.filter { item ->
                    item.title.lowercase().contains(q) ||
                        item.category.lowercase().contains(q) ||
                        item.keywords.any { it.lowercase().contains(q) } ||
                        (item.shortcut != null && item.shortcut.lowercase().contains(q))
                }
            }
        }

    LaunchedEffect(filteredItems.size) {
        if (selectedIndex >= filteredItems.size) {
            selectedIndex = (filteredItems.size - 1).coerceAtLeast(0)
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(selectedIndex) {
        if (filteredItems.isNotEmpty() && selectedIndex in filteredItems.indices) {
            listState.animateScrollToItem(selectedIndex)
        }
    }

    val widthSizeClass = LocalZenithWidthSizeClass.current
    val horizontalMargin = widthSizeClass.horizontalMargin
    val clearInteraction = remember { MutableInteractionSource() }
    val inputInteraction = remember { MutableInteractionSource() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            val isCompactViewport = maxHeight < 900.dp || widthSizeClass == ZenithWidthSizeClass.Compact
            val maxDialogHeight = if (isCompactViewport) 520.dp else 620.dp

            Surface(
                modifier =
                    modifier
                        .padding(horizontal = horizontalMargin, vertical = 24.dp)
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .heightIn(max = maxDialogHeight)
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
                            .padding(16.dp),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            selectedIndex = 0
                        },
                        interactionSource = inputInteraction,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .zenithFocusRing(
                                    shape = MaterialTheme.shapes.medium,
                                    interactionSource = inputInteraction,
                                    focusable = false,
                                ).onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown) {
                                        when (event.key) {
                                            Key.DirectionDown -> {
                                                if (filteredItems.isNotEmpty()) {
                                                    selectedIndex = (selectedIndex + 1) % filteredItems.size
                                                }
                                                true
                                            }
                                            Key.DirectionUp -> {
                                                if (filteredItems.isNotEmpty()) {
                                                    selectedIndex =
                                                        (selectedIndex - 1 + filteredItems.size) % filteredItems.size
                                                }
                                                true
                                            }
                                            Key.Enter -> {
                                                filteredItems.getOrNull(selectedIndex)?.onExecute()
                                                true
                                            }
                                            Key.Escape -> {
                                                onDismiss()
                                                true
                                            }
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                },
                        placeholder = {
                            Text(
                                text = stringResource(Res.string.desktop_command_palette_search_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { query = "" },
                                    interactionSource = clearInteraction,
                                    modifier =
                                        Modifier
                                            .minimumInteractiveComponentSize()
                                            .zenithPointerHand()
                                            .zenithFocusRing(
                                                shape = CircleShape,
                                                interactionSource = clearInteraction,
                                                focusable = false,
                                            ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = stringResource(Res.string.close_content_description),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors =
                            OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            ),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    if (filteredItems.isEmpty()) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(Res.string.desktop_command_palette_no_results),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false),
                        ) {
                            itemsIndexed(
                                items = filteredItems,
                                key = { _, item -> item.id },
                            ) { index, item ->
                                val isSelected = index == selectedIndex
                                PaletteItemRow(
                                    item = item,
                                    isSelected = isSelected,
                                    onClick = { item.onExecute() },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(Res.string.desktop_command_palette_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PaletteItemRow(
    item: PaletteItem,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val containerColor by androidx.compose.animation.animateColorAsState(
        targetValue =
            if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                Color.Transparent
            },
        animationSpec = MaterialTheme.zenithMotion.fastEffects(),
        label = "PaletteItemContainer",
    )
    val contentColor by androidx.compose.animation.animateColorAsState(
        targetValue =
            if (isSelected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        animationSpec = MaterialTheme.zenithMotion.fastEffects(),
        label = "PaletteItemContent",
    )
    val secondaryColor =
        if (isSelected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 1.dp)
                .heightIn(min = 48.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(containerColor)
                .zenithPointerHand()
                .zenithFocusRing(
                    shape = MaterialTheme.shapes.medium,
                    interactionSource = interactionSource,
                    focusable = false,
                ).clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick,
                ).padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.category,
                style = MaterialTheme.typography.labelSmall,
                color = secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (item.shortcut != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Text(
                    text = item.shortcut,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}
