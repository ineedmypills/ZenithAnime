package com.pilldev.zenith.feature.details.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.DownloadItem
import com.pilldev.zenith.domain.model.DownloadStatus
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.badge_status_error
import zenith.core.ui.generated.resources.delete_button
import zenith.core.ui.generated.resources.download_status_completed
import zenith.core.ui.generated.resources.download_status_queued
import zenith.core.ui.generated.resources.player_episode_format

@Composable
internal fun EpisodeSelectionChip(
    episodeNumber: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    primaryColor: Color,
    download: DownloadItem? = null,
    onCancelDownload: () -> Unit = {},
) {
    val motion = MaterialTheme.zenithMotion
    val targetBgColor =
        when {
            download?.status == DownloadStatus.COMPLETED -> MaterialTheme.colorScheme.primaryContainer
            download?.status == DownloadStatus.DOWNLOADING -> MaterialTheme.colorScheme.secondaryContainer
            checked -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }

    val targetContentColor =
        when {
            download?.status == DownloadStatus.COMPLETED -> MaterialTheme.colorScheme.onPrimaryContainer
            download?.status == DownloadStatus.DOWNLOADING -> MaterialTheme.colorScheme.onSecondaryContainer
            checked -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        }

    val backgroundColor by animateColorAsState(
        targetValue = targetBgColor,
        animationSpec = motion.fastEffects(),
        label = "EpisodeChipBgColor",
    )
    val contentColor by animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = motion.fastEffects(),
        label = "EpisodeChipContentColor",
    )

    val targetBorderColor =
        if (checked || download?.status == DownloadStatus.COMPLETED) {
            primaryColor
        } else {
            Color.Transparent
        }

    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = motion.fastEffects(),
        label = "EpisodeChipBorderColor",
    )

    val borderStroke = BorderStroke(1.dp, borderColor)
    val chipShape = MaterialTheme.shapes.medium
    val chipInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            onClick = { onCheckedChange(!checked) },
            interactionSource = chipInteraction,
            modifier =
                Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .zenithPointerHand()
                    .zenithFocusRing(
                        shape = chipShape,
                        interactionSource = chipInteraction,
                        focusable = false,
                    ),
            shape = chipShape,
            color = backgroundColor,
            contentColor = contentColor,
            border = borderStroke,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(Res.string.player_episode_format, episodeNumber),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )

                    if (download != null) {
                        Box(
                            modifier = Modifier.size(16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (download.status) {
                                DownloadStatus.DOWNLOADING -> {
                                    CircularProgressIndicator(
                                        progress = { download.progress },
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        strokeCap = StrokeCap.Round,
                                        color = contentColor,
                                        trackColor = MaterialTheme.colorScheme.secondaryContainer,
                                    )
                                }
                                DownloadStatus.COMPLETED -> {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = stringResource(Res.string.download_status_completed),
                                        modifier = Modifier.size(14.dp),
                                        tint = contentColor,
                                    )
                                }
                                DownloadStatus.FAILED -> {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = stringResource(Res.string.badge_status_error),
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                                DownloadStatus.PENDING -> {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = stringResource(Res.string.download_status_queued),
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                if (download?.status == DownloadStatus.DOWNLOADING) {
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { download.progress },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(4.dp),
                        color = primaryColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        strokeCap = StrokeCap.Round,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val percentage = (download.progress * 100).toInt()
                    Text(
                        text = "$percentage%",
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                    )
                }
            }
        }

        if (download != null) {
            val cancelInteraction = remember { MutableInteractionSource() }
            val deleteLabel = stringResource(Res.string.delete_button)
            ZenithTooltip(text = deleteLabel) {
                IconButton(
                    onClick = onCancelDownload,
                    interactionSource = cancelInteraction,
                    modifier =
                        Modifier
                            .size(48.dp)
                            .zenithPointerHand()
                            .zenithFocusRing(
                                shape = CircleShape,
                                interactionSource = cancelInteraction,
                                focusable = false,
                            ),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = deleteLabel,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
