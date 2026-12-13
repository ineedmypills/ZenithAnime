package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.components.ExpressiveSectionHeader
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_stats_active_shaders
import zenith.core.ui.generated.resources.player_stats_audio_section
import zenith.core.ui.generated.resources.player_stats_bitrate
import zenith.core.ui.generated.resources.player_stats_codec
import zenith.core.ui.generated.resources.player_stats_decoder
import zenith.core.ui.generated.resources.player_stats_dropped
import zenith.core.ui.generated.resources.player_stats_engine_section
import zenith.core.ui.generated.resources.player_stats_fps
import zenith.core.ui.generated.resources.player_stats_no_shaders
import zenith.core.ui.generated.resources.player_stats_resolution
import zenith.core.ui.generated.resources.player_stats_title
import zenith.core.ui.generated.resources.player_stats_toggle_native
import zenith.core.ui.generated.resources.player_stats_video_section
import zenith.core.ui.generated.resources.player_stats_vo
import kotlin.math.roundToInt

@Composable
internal fun PlayerStatsTab(
    component: PlayerComponent,
    state: PlayerStore.State,
    modifier: Modifier = Modifier,
) {
    val stats by component.player.playbackStats.collectAsState()
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ExpressiveSectionHeader(
            text = stringResource(Res.string.player_stats_title),
        )

        PlayerSheetCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(Res.string.player_stats_video_section),
                    style = LocalEmphasizedTypography.current.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                StatRow(
                    label = stringResource(Res.string.player_stats_codec),
                    value = stats.videoCodec.ifEmpty { "-" },
                )
                StatDivider()
                StatRow(
                    label = stringResource(Res.string.player_stats_resolution),
                    value = stats.resolution.ifEmpty { "-" },
                )
                StatDivider()
                StatRow(
                    label = stringResource(Res.string.player_stats_fps),
                    value = if (stats.fps > 0.0) "${((stats.fps * 10).roundToInt() / 10.0)} fps" else "-",
                )
                StatDivider()
                StatRow(
                    label = stringResource(Res.string.player_stats_dropped),
                    value = stats.droppedFrames.toString(),
                )
                StatDivider()
                StatRow(
                    label = stringResource(Res.string.player_stats_bitrate),
                    value = if (stats.videoBitrateKbps > 0) "${stats.videoBitrateKbps} kbps" else "-",
                )
            }
        }

        PlayerSheetCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(Res.string.player_stats_audio_section),
                    style = LocalEmphasizedTypography.current.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                StatRow(
                    label = stringResource(Res.string.player_stats_codec),
                    value = stats.audioCodec.ifEmpty { "-" },
                )
            }
        }

        PlayerSheetCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(Res.string.player_stats_engine_section),
                    style = LocalEmphasizedTypography.current.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                StatRow(
                    label = stringResource(Res.string.player_stats_decoder),
                    value = stats.hwdecCurrent.ifEmpty { "-" },
                )
                StatDivider()
                StatRow(
                    label = stringResource(Res.string.player_stats_vo),
                    value = stats.vo.ifEmpty { "-" },
                )
                StatDivider()
                ShadersRow(
                    label = stringResource(Res.string.player_stats_active_shaders),
                    shaders = stats.activeShaders,
                )
            }
        }

        Button(
            onClick = { component.player.toggleNativeStats() },
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .zenithFocusRing(shape = MaterialTheme.shapes.extraLarge, focusable = false),
        ) {
            Icon(
                imageVector = Icons.Rounded.Terminal,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(Res.string.player_stats_toggle_native),
                style = LocalEmphasizedTypography.current.labelLarge,
            )
        }
    }
}

@Composable
private fun StatDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
        modifier = Modifier.padding(vertical = 2.dp),
    )
}

@Composable
private fun StatRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ShadersRow(
    label: String,
    shaders: List<String>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(top = 6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (shaders.isEmpty()) {
                stringResource(Res.string.player_stats_no_shaders)
            } else {
                shaders.joinToString(", ")
            },
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = if (shaders.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
        )
    }
}
