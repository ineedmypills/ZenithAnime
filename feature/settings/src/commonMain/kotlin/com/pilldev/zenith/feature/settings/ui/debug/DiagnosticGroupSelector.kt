package com.pilldev.zenith.feature.settings.ui.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import com.pilldev.zenith.ui.theme.zenithShapes
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.DiagnosticGroup
import com.pilldev.zenith.ui.components.zenithPointerHand
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.diagnostic_action_player_test
import zenith.core.ui.generated.resources.diagnostic_action_test_all
import zenith.core.ui.generated.resources.diagnostic_action_test_group
import zenith.core.ui.generated.resources.diagnostic_action_testing
import zenith.core.ui.generated.resources.diagnostic_groups_title

@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun DiagnosticGroupSelector(
    selectedGroup: DiagnosticGroup,
    onSelectGroup: (DiagnosticGroup) -> Unit,
    onRunGroup: (DiagnosticGroup) -> Unit,
    onNavigateToPlayerTest: () -> Unit,
    isRunning: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.zenithShapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(Res.string.diagnostic_groups_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            // Wrapped Group Chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DiagnosticGroup.entries.forEach { group ->
                    val icon = when (group) {
                        DiagnosticGroup.SUPER_RUN -> Icons.Outlined.PlayCircle
                        DiagnosticGroup.ALL -> Icons.Outlined.Refresh
                        DiagnosticGroup.PLAYER_AND_GPU -> Icons.Outlined.Speed
                        DiagnosticGroup.SHADERS -> Icons.Outlined.Speed
                        DiagnosticGroup.METADATA_AND_APIS -> Icons.Outlined.Folder
                        DiagnosticGroup.PARSERS_AND_SOURCES -> Icons.Outlined.Inventory2
                        DiagnosticGroup.STREAM_RESOLVERS -> Icons.Outlined.Movie
                        DiagnosticGroup.TORRENTS -> Icons.Outlined.Download
                        DiagnosticGroup.PROVIDERS -> Icons.Outlined.Dns
                    }
                    FilterChip(
                        modifier = Modifier.zenithPointerHand(),
                        selected = selectedGroup == group,
                        onClick = { onSelectGroup(group) },
                        leadingIcon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        },
                        label = {
                            Text(
                                text = group.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selectedGroup == group) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }

            // Description of selected group
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = selectedGroup.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = selectedGroup.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Master Run Button
                Button(
                    onClick = { onRunGroup(selectedGroup) },
                    enabled = !isRunning,
                    modifier = Modifier.weight(1.3f),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Outlined.Refresh else Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            when {
                                isRunning -> Res.string.diagnostic_action_testing
                                selectedGroup == DiagnosticGroup.ALL -> Res.string.diagnostic_action_test_all
                                else -> Res.string.diagnostic_action_test_group
                            },
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                // Interactive Player Test Button
                FilledTonalButton(
                    onClick = onNavigateToPlayerTest,
                    enabled = !isRunning,
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(Res.string.diagnostic_action_player_test),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
