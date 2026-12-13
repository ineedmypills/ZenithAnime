package com.pilldev.zenith.feature.settings.ui.debug

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Surface
import com.pilldev.zenith.ui.theme.zenithShapes
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.DiagnosticCategory
import com.pilldev.zenith.domain.model.DiagnosticItemResult
import com.pilldev.zenith.domain.model.PlaybackStatus
import com.pilldev.zenith.ui.components.zenithPointerHand
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.diagnostic_filter_all
import zenith.core.ui.generated.resources.diagnostic_filter_empty
import zenith.core.ui.generated.resources.diagnostic_filter_errors
import zenith.core.ui.generated.resources.diagnostic_filter_metadata
import zenith.core.ui.generated.resources.diagnostic_filter_player
import zenith.core.ui.generated.resources.diagnostic_filter_posters
import zenith.core.ui.generated.resources.diagnostic_filter_shaders
import zenith.core.ui.generated.resources.diagnostic_filter_sources
import zenith.core.ui.generated.resources.diagnostic_filter_streams
import zenith.core.ui.generated.resources.diagnostic_filter_subtitles
import zenith.core.ui.generated.resources.diagnostic_filter_timecodes
import zenith.core.ui.generated.resources.diagnostic_filter_torrents

@Composable
public fun DiagnosticResultTable(
    items: ImmutableList<DiagnosticItemResult>,
    modifier: Modifier = Modifier,
    onCopyText: (String) -> Unit = {},
) {
    var selectedFilter by rememberSaveable { mutableStateOf("ALL") }

    val filteredItems = remember(items, selectedFilter) {
        when (selectedFilter) {
            "ERRORS" -> items.filter { it.playbackStatus != PlaybackStatus.PLAYING }
            "PLAYABLE" -> items.filter { it.playbackStatus == PlaybackStatus.PLAYING }
            "METADATA" -> items.filter { it.category == DiagnosticCategory.METADATA_API }
            "POSTERS" -> items.filter { it.category == DiagnosticCategory.POSTERS }
            "TIMECODES" -> items.filter { it.category == DiagnosticCategory.TIMECODES }
            "SOURCES" -> items.filter { it.category == DiagnosticCategory.MEDIA_SOURCES }
            "STREAMS" -> items.filter { it.category == DiagnosticCategory.STREAM_RESOLVER }
            "SUBTITLES" -> items.filter { it.category == DiagnosticCategory.SUBTITLES }
            "TORRENTS" -> items.filter { it.category == DiagnosticCategory.TORRENT }
            "PLAYER" -> items.filter { it.category == DiagnosticCategory.PLAYER_ENGINE }
            "SHADERS" -> items.filter { it.category == DiagnosticCategory.SHADERS }
            else -> items
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                modifier = Modifier.zenithPointerHand(),
                selected = selectedFilter == "ALL",
                onClick = { selectedFilter = "ALL" },
                label = { Text(stringResource(Res.string.diagnostic_filter_all, items.size), style = MaterialTheme.typography.labelSmall, fontWeight = if (selectedFilter == "ALL") FontWeight.Bold else FontWeight.Medium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
            val errorCount = items.count { it.playbackStatus != PlaybackStatus.PLAYING }
            FilterChip(
                modifier = Modifier.zenithPointerHand(),
                selected = selectedFilter == "ERRORS",
                onClick = { selectedFilter = "ERRORS" },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                label = { Text(stringResource(Res.string.diagnostic_filter_errors, errorCount), style = MaterialTheme.typography.labelSmall, fontWeight = if (selectedFilter == "ERRORS") FontWeight.Bold else FontWeight.Medium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            )
            FilterChip(
                modifier = Modifier.zenithPointerHand(),
                selected = selectedFilter == "SHADERS",
                onClick = { selectedFilter = "SHADERS" },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                label = { Text(stringResource(Res.string.diagnostic_filter_shaders, items.count { it.category == DiagnosticCategory.SHADERS }), style = MaterialTheme.typography.labelSmall, fontWeight = if (selectedFilter == "SHADERS") FontWeight.Bold else FontWeight.Medium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
            FilterChip(
                modifier = Modifier.zenithPointerHand(),
                selected = selectedFilter == "PLAYER",
                onClick = { selectedFilter = "PLAYER" },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                label = { Text(stringResource(Res.string.diagnostic_filter_player), style = MaterialTheme.typography.labelSmall, fontWeight = if (selectedFilter == "PLAYER") FontWeight.Bold else FontWeight.Medium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
            FilterChip(
                modifier = Modifier.zenithPointerHand(),
                selected = selectedFilter == "METADATA",
                onClick = { selectedFilter = "METADATA" },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                label = { Text(stringResource(Res.string.diagnostic_filter_metadata), style = MaterialTheme.typography.labelSmall, fontWeight = if (selectedFilter == "METADATA") FontWeight.Bold else FontWeight.Medium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
            FilterChip(
                modifier = Modifier.zenithPointerHand(),
                selected = selectedFilter == "POSTERS",
                onClick = { selectedFilter = "POSTERS" },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                label = { Text(stringResource(Res.string.diagnostic_filter_posters), style = MaterialTheme.typography.labelSmall, fontWeight = if (selectedFilter == "POSTERS") FontWeight.Bold else FontWeight.Medium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
            FilterChip(
                modifier = Modifier.zenithPointerHand(),
                selected = selectedFilter == "TIMECODES",
                onClick = { selectedFilter = "TIMECODES" },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                label = { Text(stringResource(Res.string.diagnostic_filter_timecodes), style = MaterialTheme.typography.labelSmall, fontWeight = if (selectedFilter == "TIMECODES") FontWeight.Bold else FontWeight.Medium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
            FilterChip(
                modifier = Modifier.zenithPointerHand(),
                selected = selectedFilter == "SOURCES",
                onClick = { selectedFilter = "SOURCES" },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                label = { Text(stringResource(Res.string.diagnostic_filter_sources), style = MaterialTheme.typography.labelSmall, fontWeight = if (selectedFilter == "SOURCES") FontWeight.Bold else FontWeight.Medium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
            FilterChip(
                modifier = Modifier.zenithPointerHand(),
                selected = selectedFilter == "STREAMS",
                onClick = { selectedFilter = "STREAMS" },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Movie,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                label = { Text(stringResource(Res.string.diagnostic_filter_streams), style = MaterialTheme.typography.labelSmall, fontWeight = if (selectedFilter == "STREAMS") FontWeight.Bold else FontWeight.Medium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
            FilterChip(
                modifier = Modifier.zenithPointerHand(),
                selected = selectedFilter == "SUBTITLES",
                onClick = { selectedFilter = "SUBTITLES" },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Subtitles,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                label = { Text(stringResource(Res.string.diagnostic_filter_subtitles), style = MaterialTheme.typography.labelSmall, fontWeight = if (selectedFilter == "SUBTITLES") FontWeight.Bold else FontWeight.Medium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
            FilterChip(
                modifier = Modifier.zenithPointerHand(),
                selected = selectedFilter == "TORRENTS",
                onClick = { selectedFilter = "TORRENTS" },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                label = { Text(stringResource(Res.string.diagnostic_filter_torrents), style = MaterialTheme.typography.labelSmall, fontWeight = if (selectedFilter == "TORRENTS") FontWeight.Bold else FontWeight.Medium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }

        if (filteredItems.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.zenithShapes.largeIncreased,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.diagnostic_filter_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (item in filteredItems) {
                    DiagnosticItemCard(item = item, onCopyText = onCopyText)
                }
            }
        }
    }
}
