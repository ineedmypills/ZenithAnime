package com.pilldev.zenith.feature.details.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.DownloadItem
import com.pilldev.zenith.domain.model.DubbingStudio
import com.pilldev.zenith.domain.model.VideoSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun DownloadManagerList(
    seasons: List<SeasonItem>,
    expandedSeasons: MutableMap<Int, Boolean>,
    loadingSeasons: MutableMap<Int, Boolean>,
    seasonSources: MutableMap<Int, List<VideoSource>>,
    selectedVoiceovers: MutableMap<Int, String>,
    selectedQualities: MutableMap<Int, String>,
    checkedEpisodes: MutableMap<String, Boolean>,
    allDownloads: List<DownloadItem>,
    getSeasonEpisodes: (Int) -> List<com.pilldev.zenith.domain.model.EpisodeSource>,
    getEpisodeKey: (Int, Int) -> String,
    scope: CoroutineScope,
    onLoadSources: suspend (seasonId: Int, name: String, russian: String?) -> List<VideoSource>,
    onDeleteDownload: suspend (seasonId: Int, episodeNumber: Int) -> Unit,
    primaryColor: Color,
    modifier: Modifier = Modifier,
    balancedStudios: Map<String, List<DubbingStudio>> = emptyMap(),
    onResolveStudios: suspend (List<VideoSource>) -> Unit = {},
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(seasons, key = { it.id }) { season ->
            SeasonCard(
                season = season,
                expanded = expandedSeasons[season.id] == true,
                onExpandToggle = {
                    val newExpanded = !(expandedSeasons[season.id] ?: false)
                    expandedSeasons[season.id] = newExpanded
                    if (newExpanded && !seasonSources.containsKey(season.id) && loadingSeasons[season.id] != true) {
                        loadingSeasons[season.id] = true
                        scope.launch {
                            try {
                                val streamingSources = onLoadSources(season.id, season.name, season.russian)
                                seasonSources[season.id] = streamingSources
                                onResolveStudios(streamingSources)
                                resolvePreferredVoiceover(streamingSources)?.let {
                                    selectedVoiceovers[season.id] = it
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                co.touchlab.kermit.Logger
                                    .withTag("DownloadManagerList")
                                    .w(e) { "Failed to load sources for season ${season.id}" }
                            } finally {
                                loadingSeasons[season.id] = false
                            }
                        }
                    }
                },
                sources = seasonSources[season.id] ?: emptyList(),
                isLoading = loadingSeasons[season.id] == true,
                selectedVoiceover = selectedVoiceovers[season.id],
                onVoiceoverSelect = { selectedVoiceovers[season.id] = it },
                selectedQuality = selectedQualities[season.id],
                onQualitySelect = { selectedQualities[season.id] = it },
                balancedStudios = balancedStudios,
                episodes = getSeasonEpisodes(season.id),
                checkedEpisodes = checkedEpisodes,
                onEpisodeCheck = { epNum, checked ->
                    checkedEpisodes[getEpisodeKey(season.id, epNum)] = checked
                },
                allDownloads = allDownloads,
                onCancelDownload = { epNum ->
                    scope.launch {
                        onDeleteDownload(season.id, epNum)
                    }
                },
                primaryColor = primaryColor,
            )
        }
    }
}

internal fun resolvePreferredVoiceover(streamingSources: List<VideoSource>): String? = streamingSources.firstOrNull()?.translationName
