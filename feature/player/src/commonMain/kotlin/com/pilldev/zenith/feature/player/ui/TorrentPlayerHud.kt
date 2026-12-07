package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.TorrentPhase
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.components.ZenithRollingDigits
import com.pilldev.zenith.ui.theme.CornerLargeIncreased
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_torrent_hud_buffering
import zenith.core.ui.generated.resources.player_torrent_hud_completed
import zenith.core.ui.generated.resources.player_torrent_hud_error
import zenith.core.ui.generated.resources.player_torrent_hud_idle
import zenith.core.ui.generated.resources.player_torrent_hud_metadata
import zenith.core.ui.generated.resources.player_torrent_hud_paused
import zenith.core.ui.generated.resources.player_torrent_hud_peers
import zenith.core.ui.generated.resources.player_torrent_hud_peers_format
import zenith.core.ui.generated.resources.player_torrent_hud_speed_format

@Composable
public fun TorrentPlayerHud(
    state: PlayerStore.State,
    modifier: Modifier = Modifier,
) {
    val isTorrentMode = state.playbackMode == PlaybackMode.TORRENTS && state.torrentPhase != TorrentPhase.IDLE
    val motion = MaterialTheme.zenithMotion
    val reduceMotion = com.pilldev.zenith.ui.theme.LocalIsLowPerf.current || motion.isReducedMotion
    val fadeSpec = if (reduceMotion) snap() else motion.defaultEffects<Float>()
    val scaleSpec = if (reduceMotion) snap() else motion.defaultSpatial<Float>()

    AnimatedVisibility(
        visible = isTorrentMode,
        enter = fadeIn(fadeSpec) + scaleIn(initialScale = 0.85f, animationSpec = scaleSpec),
        exit = fadeOut(fadeSpec) + scaleOut(targetScale = 0.85f, animationSpec = scaleSpec),
        modifier = modifier,
    ) {
        val downloadedPieces = state.torrentPieceMap.values.count { it }
        val totalPieces = state.torrentPieceMap.size.coerceAtLeast(1)
        val progress = if (totalPieces > 0) downloadedPieces.toFloat() / totalPieces else 0f
        val progressPercent = (progress * 100).toInt()

        val phaseText = when (state.torrentPhase) {
            TorrentPhase.IDLE -> stringResource(Res.string.player_torrent_hud_idle)
            TorrentPhase.RESOLVING_METADATA -> stringResource(Res.string.player_torrent_hud_metadata)
            TorrentPhase.CONNECTING_PEERS -> stringResource(Res.string.player_torrent_hud_peers)
            TorrentPhase.DOWNLOADING -> stringResource(Res.string.player_torrent_hud_buffering)
            TorrentPhase.PAUSED -> stringResource(Res.string.player_torrent_hud_paused)
            TorrentPhase.FINISHED -> stringResource(Res.string.player_torrent_hud_completed)
            TorrentPhase.ERROR -> stringResource(Res.string.player_torrent_hud_error)
        }

        val speedMb = state.torrentDownloadSpeed.toDouble() / 1024.0 / 1024.0

        val specularOutline = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
        )

        Surface(
            shape = CornerLargeIncreased,
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f),
            border = specularOutline,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier.width(260.dp),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = phaseText,
                            style = LocalEmphasizedTypography.current.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    ZenithRollingDigits(
                        text = "$progressPercent%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(Res.string.player_torrent_hud_speed_format, ((speedMb * 10).toInt() / 10.0).toString()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.People,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(Res.string.player_torrent_hud_peers_format, state.torrentActivePeers),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
