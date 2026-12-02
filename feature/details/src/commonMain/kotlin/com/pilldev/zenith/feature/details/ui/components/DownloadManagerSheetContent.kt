package com.pilldev.zenith.feature.details.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.DownloadItem
import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.domain.model.VideoSource

@Composable
internal fun DownloadManagerSheetContent(
    seasons: List<SeasonItem>,
    expandedSeasons: Map<Int, Boolean>,
    seasonSources: Map<Int, List<VideoSource>>,
    loadingSeasons: Map<Int, Boolean>,
    selectedVoiceovers: Map<Int, String>,
    selectedQualities: Map<Int, String>,
    checkedEpisodes: Map<String, Boolean>,
    allDownloads: List<DownloadItem>,
    allSeasonsState: ToggleableState,
    checkedEpisodesCount: Int,
    totalEpisodesCount: Int,
    isFranchiseDownloading: Boolean,
    overallFranchiseProgress: Float,
    downloadingCount: Int,
    getSeasonEpisodes: (Int) -> List<EpisodeSource>,
    onToggleAll: () -> Unit,
    onStartDownloads: () -> Unit,
    onExpandToggle: (Int) -> Unit,
    onVoiceoverSelect: (Int, String) -> Unit,
    onQualitySelect: (Int, String) -> Unit,
    onEpisodeCheck: (Int, Int, Boolean) -> Unit,
    onCancelDownload: (Int, Int) -> Unit,
    onDismissRequest: () -> Unit,
    primaryColor: Color,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
    ) {
        DownloadHeader(onDismissRequest = onDismissRequest)

        Spacer(modifier = Modifier.height(16.dp))

        DownloadAllSeasonsBar(
            allSeasonsState = allSeasonsState,
            checkedEpisodesCount = checkedEpisodesCount,
            totalEpisodesCount = totalEpisodesCount,
            onToggleAll = onToggleAll,
            onStartDownloads = onStartDownloads,
            primaryColor = primaryColor,
        )

        if (isFranchiseDownloading) {
            Spacer(modifier = Modifier.height(12.dp))
            FranchiseProgressCard(
                overallFranchiseProgress = overallFranchiseProgress,
                downloadingCount = downloadingCount,
                primaryColor = primaryColor,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(seasons, key = { it.id }) { season ->
                SeasonCard(
                    season = season,
                    expanded = expandedSeasons[season.id] == true,
                    onExpandToggle = { onExpandToggle(season.id) },
                    sources = seasonSources[season.id] ?: emptyList(),
                    isLoading = loadingSeasons[season.id] == true,
                    selectedVoiceover = selectedVoiceovers[season.id],
                    onVoiceoverSelect = { onVoiceoverSelect(season.id, it) },
                    selectedQuality = selectedQualities[season.id],
                    onQualitySelect = { onQualitySelect(season.id, it) },
                    episodes = getSeasonEpisodes(season.id),
                    checkedEpisodes = checkedEpisodes,
                    onEpisodeCheck = { epNum, checked -> onEpisodeCheck(season.id, epNum, checked) },
                    allDownloads = allDownloads,
                    onCancelDownload = { epNum -> onCancelDownload(season.id, epNum) },
                    primaryColor = primaryColor,
                )
            }
        }
    }
}
