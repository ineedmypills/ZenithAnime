package com.pilldev.zenith.feature.settings.ui.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Surface
import com.pilldev.zenith.ui.theme.zenithShapes
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.DiagnosticItemResult
import com.pilldev.zenith.domain.model.PlaybackStatus
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.diagnostic_badge_fail
import zenith.core.ui.generated.resources.diagnostic_badge_pass
import zenith.core.ui.generated.resources.diagnostic_livelog_counts_format
import zenith.core.ui.generated.resources.diagnostic_livelog_running
import zenith.core.ui.generated.resources.diagnostic_livelog_summary

@Composable
public fun DiagnosticLiveLogBox(
    isRunning: Boolean,
    currentStepText: String,
    currentProgress: Float,
    recentResults: List<DiagnosticItemResult>,
    modifier: Modifier = Modifier,
) {
    if (!isRunning && recentResults.isEmpty()) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.zenithShapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (isRunning) {
                            Res.string.diagnostic_livelog_running
                        } else {
                            Res.string.diagnostic_livelog_summary
                        },
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (recentResults.isNotEmpty()) {
                    val passCount = recentResults.count { it.playbackStatus == PlaybackStatus.PLAYING }
                    val failCount = recentResults.count { it.playbackStatus != PlaybackStatus.PLAYING }
                    Surface(
                        color = if (failCount == 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                        shape = androidx.compose.foundation.shape.CircleShape,
                    ) {
                        Text(
                            text = stringResource(Res.string.diagnostic_livelog_counts_format, passCount, failCount),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = if (failCount == 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            if (isRunning) {
                LinearProgressIndicator(
                    progress = { currentProgress },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                )
                Text(
                    text = currentStepText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            // Live event log
            if (recentResults.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        recentResults.take(6).forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${item.name}${if (item.translationName != null) " (${item.translationName})" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.weight(1f),
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    val isPass = item.playbackStatus == PlaybackStatus.PLAYING
                                    val statusColor =
                                        if (isPass) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    Icon(
                                        imageVector = if (isPass) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = statusColor,
                                    )
                                    Text(
                                        text = stringResource(
                                            if (isPass) {
                                                Res.string.diagnostic_badge_pass
                                            } else {
                                                Res.string.diagnostic_badge_fail
                                            },
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
