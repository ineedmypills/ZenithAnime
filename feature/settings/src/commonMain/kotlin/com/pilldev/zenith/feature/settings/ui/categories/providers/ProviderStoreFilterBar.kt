package com.pilldev.zenith.feature.settings.ui.categories.providers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithPointerHand
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.close_content_description
import zenith.core.ui.generated.resources.store_filter_all
import zenith.core.ui.generated.resources.store_filter_catalog
import zenith.core.ui.generated.resources.store_filter_import
import zenith.core.ui.generated.resources.store_filter_media
import zenith.core.ui.generated.resources.store_filter_posters
import zenith.core.ui.generated.resources.store_filter_subtitles
import zenith.core.ui.generated.resources.store_filter_timecodes
import zenith.core.ui.generated.resources.store_filter_torrents
import zenith.core.ui.generated.resources.store_search_placeholder

public enum class StoreFilter(
    public val labelRes: StringResource
) {
    ALL(Res.string.store_filter_all),
    CATALOG(Res.string.store_filter_catalog),
    TORRENTS(Res.string.store_filter_torrents),
    POSTERS(Res.string.store_filter_posters),
    MEDIA(Res.string.store_filter_media),
    SUBTITLES(Res.string.store_filter_subtitles),
    TIMECODES(Res.string.store_filter_timecodes),
    IMPORT(Res.string.store_filter_import);

    public fun matches(capabilities: Set<ProviderCapability>): Boolean =
        when (this) {
            ALL -> true
            CATALOG -> capabilities.contains(ProviderCapability.CATALOG)
            TORRENTS -> capabilities.contains(ProviderCapability.TORRENT_SOURCE) ||
                capabilities.contains(ProviderCapability.TRACKER)
            POSTERS -> capabilities.contains(ProviderCapability.POSTER_SOURCE)
            MEDIA -> capabilities.contains(ProviderCapability.MEDIA_SOURCE) ||
                capabilities.contains(ProviderCapability.STREAM_EXTRACTOR)
            SUBTITLES -> capabilities.contains(ProviderCapability.SUBTITLES)
            TIMECODES -> capabilities.contains(ProviderCapability.SKIP_TIMINGS)
            IMPORT -> capabilities.contains(ProviderCapability.IMPORT)
        }
}

@Composable
public fun ProviderStoreFilterBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedFilter: StoreFilter,
    onFilterSelect: (StoreFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            label = {
                Text(
                    text = stringResource(Res.string.store_search_placeholder),
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            placeholder = {
                Text(
                    text = stringResource(Res.string.store_search_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    val closeDesc = stringResource(Res.string.close_content_description)
                    ZenithTooltip(text = closeDesc) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.zenithPointerHand(),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = closeDesc,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            },
            singleLine = true,
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(StoreFilter.entries, key = { it.name }) { filter ->
                val isSelected = filter == selectedFilter
                FilterChip(
                    modifier = Modifier.zenithPointerHand(),
                    selected = isSelected,
                    onClick = { onFilterSelect(filter) },
                    label = { Text(stringResource(filter.labelRes)) },
                    shape = MaterialTheme.shapes.medium,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    elevation = FilterChipDefaults.filterChipElevation(
                        elevation = 0.dp,
                        pressedElevation = 0.dp,
                        focusedElevation = 0.dp,
                        hoveredElevation = 0.dp,
                        draggedElevation = 0.dp,
                        disabledElevation = 0.dp,
                    ),
                )
            }
        }
    }
}
