package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.TorrentTitleParser
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.components.ExpressiveSectionHeader
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_torrents_not_found
import zenith.core.ui.generated.resources.player_torrents_release
import zenith.core.ui.generated.resources.player_torrents_seeds_format
import zenith.core.ui.generated.resources.player_torrents_torrents_title

@Composable
internal fun PlayerTorrentSettingsTab(
    component: PlayerComponent,
    state: PlayerStore.State,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExpressiveSectionHeader(
            text = stringResource(Res.string.player_torrents_torrents_title),
        )

        if (state.torrentSources.isEmpty()) {
            PlayerSheetCard {
                Text(
                    text = stringResource(Res.string.player_torrents_not_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                state.torrentSources.forEachIndexed { index, source ->
                    val isSelected = source == state.selectedPlayer
                    val parsed = TorrentTitleParser.parse(source.name)
                    val title = parsed.cleanTitle.ifBlank { source.name }
                    val seeders = source.seeders?.let { stringResource(Res.string.player_torrents_seeds_format, it) } ?: ""
                    val subtitle = "${source.tracker ?: stringResource(Res.string.player_torrents_release)}$seeders"

                    PlayerExpressiveOptionRow(
                        selected = isSelected,
                        title = title,
                        subtitle = subtitle,
                        index = index,
                        count = state.torrentSources.size,
                        onClick = { component.onIntent(PlayerStore.Intent.SelectTorrent(source)) },
                    )
                }
            }
        }
    }
}
