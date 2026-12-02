package com.pilldev.zenith.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.BookmarkImportRecord
import com.pilldev.zenith.feature.settings.store.BookmarkImportStore
import com.pilldev.zenith.provider.model.UserMediaStatus
import com.pilldev.zenith.ui.components.ZenithGlassCard
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.bookmark_import_btn_start_matching
import zenith.core.ui.generated.resources.bookmark_import_disclaimer_desc
import zenith.core.ui.generated.resources.bookmark_import_disclaimer_title
import zenith.core.ui.generated.resources.bookmark_import_instruction_desc
import zenith.core.ui.generated.resources.bookmark_import_instruction_header
import zenith.core.ui.generated.resources.bookmark_import_stat_error_label
import zenith.core.ui.generated.resources.bookmark_import_stat_exists_label
import zenith.core.ui.generated.resources.bookmark_import_stat_fallback_label
import zenith.core.ui.generated.resources.bookmark_import_stat_success_label
import zenith.core.ui.generated.resources.bookmark_import_summary_header
import zenith.core.ui.generated.resources.status_completed
import zenith.core.ui.generated.resources.status_dropped
import zenith.core.ui.generated.resources.status_on_hold
import zenith.core.ui.generated.resources.status_planned
import zenith.core.ui.generated.resources.status_watching

@Composable
internal fun StatRow(
    title: String,
    count: Int,
    color: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(10.dp)
                        .background(color, CircleShape),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
internal fun RecordRow(record: BookmarkImportRecord) {
    val indicatorColor =
        when (record.resultStatus) {
            BookmarkImportRecord.ImportStatus.SUCCESS -> MaterialTheme.colorScheme.primary
            BookmarkImportRecord.ImportStatus.UNMATCHED -> MaterialTheme.colorScheme.tertiary
            BookmarkImportRecord.ImportStatus.ALREADY_EXISTS -> MaterialTheme.colorScheme.outline
            BookmarkImportRecord.ImportStatus.ERROR -> MaterialTheme.colorScheme.error
        }

    val statusLabel =
        when (record.targetStatus) {
            UserMediaStatus.PLANNED -> stringResource(Res.string.status_planned)
            UserMediaStatus.WATCHING -> stringResource(Res.string.status_watching)
            UserMediaStatus.COMPLETED -> stringResource(Res.string.status_completed)
            UserMediaStatus.ON_HOLD -> stringResource(Res.string.status_on_hold)
            UserMediaStatus.DROPPED -> stringResource(Res.string.status_dropped)
        }

    ZenithGlassCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(12.dp)
                        .background(indicatorColor, CircleShape),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = record.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val original = record.originalTitle
                if (!original.isNullOrEmpty() && original != record.title) {
                    Text(
                        text = original,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val matched = record.matchedAnime
                if (matched != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = matched.russian ?: matched.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                record.errorReason?.let { reason ->
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color =
                            if (record.resultStatus == BookmarkImportRecord.ImportStatus.ERROR) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
internal fun InstructionsCard() {
    Column {
        Text(
            text = stringResource(Res.string.bookmark_import_instruction_header),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
        ZenithGlassCard(systemStatusManager = null) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.bookmark_import_instruction_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        ZenithGlassCard(
            modifier = Modifier.padding(top = 8.dp),
            systemStatusManager = null,
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(Res.string.bookmark_import_disclaimer_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.bookmark_import_disclaimer_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ProgressSection(state: BookmarkImportStore.State) {
    ZenithGlassCard(systemStatusManager = null) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LinearProgressIndicator(
                progress = { state.progress },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(MaterialTheme.shapes.extraSmall),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
            )
            Text(
                text = state.progressText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
internal fun SummarySection(
    state: BookmarkImportStore.State,
    onStartManualMatch: () -> Unit = {},
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(Res.string.bookmark_import_summary_header),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
        ZenithGlassCard(systemStatusManager = null) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatRow(
                    title = stringResource(Res.string.bookmark_import_stat_success_label),
                    count = state.successCount,
                    color = MaterialTheme.colorScheme.primary,
                )
                StatRow(
                    title = stringResource(Res.string.bookmark_import_stat_fallback_label),
                    count = state.unmatchedCount,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                StatRow(
                    title = stringResource(Res.string.bookmark_import_stat_exists_label),
                    count = state.existsCount,
                    color = MaterialTheme.colorScheme.outline,
                )
                StatRow(
                    title = stringResource(Res.string.bookmark_import_stat_error_label),
                    count = state.errorCount,
                    color = MaterialTheme.colorScheme.error,
                )

                if (state.unmatchedCount > 0) {
                    Button(
                        onClick = onStartManualMatch,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            ),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(Res.string.bookmark_import_btn_start_matching, state.unmatchedCount))
                        }
                    }
                }
            }
        }
    }
}
