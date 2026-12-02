package com.pilldev.zenith.feature.search.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.theme.LocalBlurSettings
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.LocalHazeState
import com.pilldev.zenith.ui.theme.zenithMotion
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.material3.Material3
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.action_clear
import zenith.core.ui.generated.resources.content_desc_filters
import zenith.core.ui.generated.resources.search_input_placeholder

@Composable
public fun SearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenFilters: () -> Unit,
    filterActive: Boolean,
    selectedGenres: Set<Int>,
    onToggleGenre: (Int) -> Unit,
    isLowPerf: Boolean,
    modifier: Modifier = Modifier,
    isBlurEnabled: Boolean = LocalBlurSettings.current.panels,
    hazeState: HazeState? = LocalHazeState.current,
) {
    val barSurfaceColor = MaterialTheme.colorScheme.surface
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isHazeApplied = isBlurEnabled && !isLowPerf && hazeState != null
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val motion = MaterialTheme.zenithMotion
    val horizontalPadding by animateDpAsState(
        targetValue = widthSizeClass.horizontalMargin,
        animationSpec = motion.defaultSpatial(),
        label = "search_header_h_padding",
    )

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    if (isHazeApplied) {
                        Modifier.hazeBlur(
                            input = HazeInput.Backdrop(hazeState),
                            style = HazeBlurStyle.Material3(containerColor = barSurfaceColor),
                        )
                    } else {
                        Modifier.background(barSurfaceColor)
                    },
                ),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = statusBarHeight + 8.dp),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f).testTag("search_query_field"),
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.search_input_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon =
                        if (query.isNotEmpty()) {
                            {
                                val clearInteraction = remember { MutableInteractionSource() }
                                val clearLabel = stringResource(Res.string.action_clear)
                                ZenithTooltip(text = clearLabel) {
                                    IconButton(
                                        onClick = { onQueryChange("") },
                                        interactionSource = clearInteraction,
                                        modifier =
                                            Modifier
                                                .minimumInteractiveComponentSize()
                                                .zenithPointerHand()
                                                .zenithFocusRing(
                                                    shape = CircleShape,
                                                    interactionSource = clearInteraction,
                                                    focusable = false,
                                                ).testTag("search_clear_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = clearLabel,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        } else {
                            null
                        },
                    singleLine = true,
                    shape = CircleShape,
                    colors =
                        TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                        ),
                )

                val filterBtnContainerColor by animateColorAsState(
                    targetValue =
                        if (filterActive) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    animationSpec = motion.fastEffects(),
                    label = "FilterBtnContainerColor",
                )
                val filterBtnContentColor by animateColorAsState(
                    targetValue =
                        if (filterActive) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    animationSpec = motion.fastEffects(),
                    label = "FilterBtnContentColor",
                )
                val filterInteraction = remember { MutableInteractionSource() }
                val filterShape = if (filterActive) MaterialTheme.shapes.large else CircleShape
                val filtersLabel = stringResource(Res.string.content_desc_filters)

                ZenithTooltip(text = filtersLabel) {
                    FilledTonalIconButton(
                        onClick = onOpenFilters,
                        interactionSource = filterInteraction,
                        modifier =
                            Modifier
                                .size(56.dp)
                                .minimumInteractiveComponentSize()
                                .zenithPointerHand()
                                .zenithFocusRing(
                                    shape = filterShape,
                                    interactionSource = filterInteraction,
                                    focusable = false,
                                ).testTag("search_filters_button"),
                        shape = filterShape,
                        colors =
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = filterBtnContainerColor,
                                contentColor = filterBtnContentColor,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = filtersLabel,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(POPULAR_GENRES, key = { it.first }) { (gId, gRes) ->
                    val isSelected = selectedGenres.contains(gId)
                    val chipInteraction = remember(gId) { MutableInteractionSource() }
                    FilterChip(
                        selected = isSelected,
                        onClick = { onToggleGenre(gId) },
                        interactionSource = chipInteraction,
                        leadingIcon =
                            if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                                    )
                                }
                            } else {
                                null
                            },
                        label = {
                            Text(
                                text = stringResource(gRes),
                                style = if (isSelected) {
                                    LocalEmphasizedTypography.current.labelLarge
                                } else {
                                    MaterialTheme.typography.labelLarge
                                },
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        shape = CircleShape,
                        colors =
                            FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        modifier =
                            Modifier
                                .minimumInteractiveComponentSize()
                                .zenithPointerHand()
                                .zenithFocusRing(
                                    shape = CircleShape,
                                    interactionSource = chipInteraction,
                                    focusable = false,
                                ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
