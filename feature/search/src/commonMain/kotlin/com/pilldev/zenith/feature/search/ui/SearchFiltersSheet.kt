package com.pilldev.zenith.feature.search.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pilldev.zenith.feature.search.component.SearchComponent
import com.pilldev.zenith.feature.search.store.SearchStore
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.isAtLeastExpandedWidth
import com.pilldev.zenith.ui.theme.CornerExtraLargeTop
import com.pilldev.zenith.ui.theme.CornerLargeStart
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.close_content_description
import zenith.core.ui.generated.resources.filter_close
import zenith.core.ui.generated.resources.filter_media_type
import zenith.core.ui.generated.resources.filter_order
import zenith.core.ui.generated.resources.filter_reset_short
import zenith.core.ui.generated.resources.filter_search_title
import zenith.core.ui.generated.resources.filter_status
import zenith.core.ui.generated.resources.kind_movie
import zenith.core.ui.generated.resources.kind_ona
import zenith.core.ui.generated.resources.kind_ova
import zenith.core.ui.generated.resources.kind_special
import zenith.core.ui.generated.resources.kind_tv
import zenith.core.ui.generated.resources.order_aired_on
import zenith.core.ui.generated.resources.order_popularity
import zenith.core.ui.generated.resources.order_ranked
import zenith.core.ui.generated.resources.status_all
import zenith.core.ui.generated.resources.status_anons
import zenith.core.ui.generated.resources.status_ongoing
import zenith.core.ui.generated.resources.status_released

@Composable
private fun FilterChipItem(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chipInteraction = remember { MutableInteractionSource() }
    FilterChip(
        selected = selected,
        onClick = onClick,
        interactionSource = chipInteraction,
        leadingIcon =
            if (selected) {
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
                text = name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
            )
        },
        shape = MaterialTheme.shapes.small,
        modifier =
            modifier
                .minimumInteractiveComponentSize()
                .zenithPointerHand()
                .zenithFocusRing(
                    shape = MaterialTheme.shapes.small,
                    interactionSource = chipInteraction,
                    focusable = false,
                ),
        colors =
            FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun SearchFiltersSheet(
    component: SearchComponent,
    state: SearchStore.State,
    sheetState: SheetState,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val widthSizeClass = LocalZenithWidthSizeClass.current
    if (widthSizeClass.isAtLeastExpandedWidth) {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Surface(
                    shape = CornerLargeStart,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 1.dp,
                    modifier =
                        modifier
                            .fillMaxHeight()
                            .widthIn(max = 400.dp)
                            .fillMaxWidth(),
                ) {
                    SearchFiltersSheetContent(
                        component = component,
                        state = state,
                        onDismissRequest = onDismissRequest,
                        showTopCloseIcon = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            shape = CornerExtraLargeTop,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = modifier,
        ) {
            SearchFiltersSheetContent(
                component = component,
                state = state,
                onDismissRequest = onDismissRequest,
                showTopCloseIcon = false,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .align(Alignment.CenterHorizontally),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchFiltersSheetContent(
    component: SearchComponent,
    state: SearchStore.State,
    onDismissRequest: () -> Unit,
    showTopCloseIcon: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeFilters = state.filters

    Column(
        modifier =
            modifier
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.filter_search_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (showTopCloseIcon) {
                val closeIconInteraction = remember { MutableInteractionSource() }
                val closeLabel = stringResource(Res.string.close_content_description)
                ZenithTooltip(text = closeLabel) {
                    IconButton(
                        onClick = onDismissRequest,
                        interactionSource = closeIconInteraction,
                        modifier =
                            Modifier
                                .minimumInteractiveComponentSize()
                                .zenithPointerHand()
                                .zenithFocusRing(
                                    shape = CircleShape,
                                    interactionSource = closeIconInteraction,
                                    focusable = false,
                                ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = closeLabel,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (showTopCloseIcon) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Spacer(modifier = Modifier.height(16.dp))

        val deviceCapabilities = com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities.current
        if (deviceCapabilities.isOffline) {
            com.pilldev.zenith.ui.compatibility.OptionBlockNotice(
                availability = com.pilldev.zenith.domain.model.OptionAvailability.Blocked(
                    reason = com.pilldev.zenith.domain.model.OptionBlockReason.OfflineActive,
                ),
                modifier = Modifier.padding(bottom = 12.dp),
                testTag = "search_filters_offline_notice",
            )
        }
        val unavailableGroup = state.catalogFilters.firstOrNull { !it.isAvailable }
        if (unavailableGroup != null) {
            com.pilldev.zenith.ui.compatibility.GroupBlockBanner(
                availability = com.pilldev.zenith.domain.model.OptionAvailability.Blocked(
                    reason = com.pilldev.zenith.domain.model.OptionBlockReason.ProviderPolicyUnsupported(
                        unavailableGroup.unavailableReason,
                    ),
                ),
                modifier = Modifier.padding(bottom = 12.dp),
                testTag = "search_filters_provider_unavailable",
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            POPULAR_GENRES.forEach { (gId, gRes) ->
                val isSelected = activeFilters.selectedGenres.contains(gId)
                FilterChipItem(
                    name = stringResource(gRes),
                    selected = isSelected,
                    onClick = { component.onIntent(SearchStore.Intent.ToggleGenre(gId)) },
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(Res.string.filter_media_type),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))

        val kinds =
            listOf(
                null to stringResource(Res.string.status_all),
                "tv" to stringResource(Res.string.kind_tv),
                "movie" to stringResource(Res.string.kind_movie),
                "ova" to stringResource(Res.string.kind_ova),
                "ona" to stringResource(Res.string.kind_ona),
                "special" to stringResource(Res.string.kind_special),
            )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            kinds.forEach { (kindCode, kindLabel) ->
                FilterChipItem(
                    name = kindLabel,
                    selected = activeFilters.kind == kindCode,
                    onClick = { component.onIntent(SearchStore.Intent.SetKind(kindCode)) },
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(Res.string.filter_status),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))

        val statuses =
            listOf(
                null to stringResource(Res.string.status_all),
                "anons" to stringResource(Res.string.status_anons),
                "ongoing" to stringResource(Res.string.status_ongoing),
                "released" to stringResource(Res.string.status_released),
            )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth(),
        ) {
            statuses.forEachIndexed { index, (statusCode, statusLabel) ->
                SegmentedButton(
                    selected = activeFilters.status == statusCode,
                    onClick = { component.onIntent(SearchStore.Intent.SetStatus(statusCode)) },
                    modifier = Modifier.minimumInteractiveComponentSize().zenithPointerHand(),
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = statuses.size),
                ) {
                    Text(text = statusLabel, maxLines = 1)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(Res.string.filter_order),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))

        val orders =
            listOf(
                "popularity" to stringResource(Res.string.order_popularity),
                "ranked" to stringResource(Res.string.order_ranked),
                "aired_on" to stringResource(Res.string.order_aired_on),
            )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth(),
        ) {
            orders.forEachIndexed { index, (orderCode, orderLabel) ->
                SegmentedButton(
                    selected = activeFilters.order == orderCode,
                    onClick = { component.onIntent(SearchStore.Intent.SetOrder(orderCode)) },
                    modifier = Modifier.minimumInteractiveComponentSize().zenithPointerHand(),
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = orders.size),
                ) {
                    Text(text = orderLabel, maxLines = 1)
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))
        val resetInteraction = remember { MutableInteractionSource() }
        val closeInteraction = remember { MutableInteractionSource() }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = { component.onIntent(SearchStore.Intent.ResetFilters) },
                interactionSource = resetInteraction,
                shape = CircleShape,
                modifier =
                    Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = CircleShape,
                            interactionSource = resetInteraction,
                            focusable = false,
                        ),
            ) {
                Text(text = stringResource(Res.string.filter_reset_short))
            }
            Button(
                onClick = onDismissRequest,
                interactionSource = closeInteraction,
                shape = CircleShape,
                modifier =
                    Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = CircleShape,
                            interactionSource = closeInteraction,
                            focusable = false,
                        ),
            ) {
                Text(text = stringResource(Res.string.filter_close))
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
