package com.pilldev.zenith.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.ZenithGlassCard
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.memory_storage_cache
import zenith.core.ui.generated.resources.memory_storage_free
import zenith.core.ui.generated.resources.memory_storage_other
import zenith.core.ui.generated.resources.memory_storage_space
import zenith.core.ui.generated.resources.memory_storage_video
import zenith.core.ui.generated.resources.size_bytes_format
import zenith.core.ui.generated.resources.size_gb_format
import zenith.core.ui.generated.resources.size_kb_format
import zenith.core.ui.generated.resources.size_mb_format
import zenith.core.ui.generated.resources.size_zero_mb

@Composable
internal fun StorageVisualizer(
    videoBytes: Long,
    cacheBytes: Long,
    freeBytes: Long,
    totalBytes: Long,
    modifier: Modifier = Modifier,
) {
    val total = totalBytes.coerceAtLeast(1L)
    val otherBytes = (total - freeBytes - videoBytes - cacheBytes).coerceAtLeast(0L)

    val videoWeight = (videoBytes.toFloat() / total).coerceAtLeast(0.01f)
    val cacheWeight = (cacheBytes.toFloat() / total).coerceAtLeast(0.01f)
    val otherWeight = (otherBytes.toFloat() / total).coerceAtLeast(0.01f)
    val freeWeight = (freeBytes.toFloat() / total).coerceAtLeast(0.01f)

    ZenithGlassCard(
        systemStatusManager = null,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                stringResource(Res.string.memory_storage_space),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                val videoColor = MaterialTheme.colorScheme.primary
                val cacheColor = MaterialTheme.colorScheme.secondary
                val otherColor = MaterialTheme.colorScheme.outline
                val freeColor = MaterialTheme.colorScheme.surfaceContainerHighest

                Box(
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            .weight(videoWeight)
                            .background(videoColor),
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            .weight(cacheWeight)
                            .background(cacheColor),
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            .weight(otherWeight)
                            .background(otherColor),
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            .weight(freeWeight)
                            .background(freeColor),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LegendItem(color = MaterialTheme.colorScheme.primary, label = stringResource(Res.string.memory_storage_video), size = formatSize(videoBytes))
                LegendItem(color = MaterialTheme.colorScheme.secondary, label = stringResource(Res.string.memory_storage_cache), size = formatSize(cacheBytes))
                LegendItem(color = MaterialTheme.colorScheme.outline, label = stringResource(Res.string.memory_storage_other), size = formatSize(otherBytes))
                LegendItem(color = MaterialTheme.colorScheme.tertiary, label = stringResource(Res.string.memory_storage_free), size = formatSize(freeBytes))
            }
        }
    }
}

@Composable
private fun LegendItem(
    color: Color,
    label: String,
    size: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier =
                    Modifier
                        .size(12.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(color),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        Text(
            size,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun formatSize(bytes: Long): String {
    if (bytes <= 0) return stringResource(Res.string.size_zero_mb)
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> stringResource(Res.string.size_gb_format, "${(gb * 10.0).toInt() / 10.0}")
        mb >= 1.0 -> stringResource(Res.string.size_mb_format, "${(mb * 10.0).toInt() / 10.0}")
        kb >= 1.0 -> stringResource(Res.string.size_kb_format, "${(kb * 10.0).toInt() / 10.0}")
        else -> stringResource(Res.string.size_bytes_format, bytes)
    }
}
