package com.pilldev.zenith.feature.details.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.state.ToggleableState
import com.pilldev.zenith.domain.model.EpisodeSource

@Composable
internal fun DownloadManagerBulkBar(
    seasons: List<SeasonItem>,
    checkedEpisodes: MutableMap<String, Boolean>,
    getSeasonEpisodes: (Int) -> List<EpisodeSource>,
    getEpisodeKey: (Int, Int) -> String,
    detectConflicts: () -> List<DownloadConflict>,
    onShowConflicts: (List<DownloadConflict>) -> Unit,
    startDownloads: () -> Unit,
    primaryColor: Color,
) {
    val totalEpisodesCount = seasons.sumOf { getSeasonEpisodes(it.id).size }
    val checkedEpisodesCount =
        seasons.sumOf { season ->
            getSeasonEpisodes(season.id).count { ep ->
                checkedEpisodes[getEpisodeKey(season.id, ep.number)] == true
            }
        }

    val allSeasonsState =
        when {
            checkedEpisodesCount == 0 -> ToggleableState.Off
            checkedEpisodesCount == totalEpisodesCount && totalEpisodesCount > 0 -> ToggleableState.On
            else -> ToggleableState.Indeterminate
        }

    DownloadAllSeasonsBar(
        allSeasonsState = allSeasonsState,
        checkedEpisodesCount = checkedEpisodesCount,
        totalEpisodesCount = totalEpisodesCount,
        onToggleAll = {
            val target = allSeasonsState != ToggleableState.On
            seasons.forEach { season ->
                getSeasonEpisodes(season.id).forEach { ep ->
                    checkedEpisodes[getEpisodeKey(season.id, ep.number)] = target
                }
            }
        },
        onStartDownloads = {
            val conflicts = detectConflicts()
            if (conflicts.isNotEmpty()) {
                onShowConflicts(conflicts)
            } else {
                startDownloads()
            }
        },
        primaryColor = primaryColor,
    )
}
