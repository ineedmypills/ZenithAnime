package com.pilldev.zenith.feature.details.ui.components

import com.pilldev.zenith.domain.model.VideoSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal object DownloadStarter {
    fun executeDownloads(
        scope: CoroutineScope,
        seasons: List<SeasonItem>,
        checkedEpisodes: Map<String, Boolean>,
        selectedVoiceovers: Map<Int, String>,
        selectedQualities: Map<Int, String?>,
        seasonSources: Map<Int, List<VideoSource>>,
        overrideVoiceovers: Map<String, String>,
        overrideQualities: Map<String, String>,
        skippedEpisodes: Set<String>,
        onAddDownload: suspend (
            animeId: Int,
            episodeNumber: Int,
            animeName: String,
            russianName: String?,
            voiceoverName: String,
            sourceType: String,
            videoUrl: String,
        ) -> Unit,
        onComplete: () -> Unit,
    ) {
        scope.launch {
            seasons.forEach { season ->
                val defaultVoiceover = selectedVoiceovers[season.id] ?: return@forEach
                val defaultQuality = selectedQualities[season.id]
                val sourceList = seasonSources[season.id] ?: return@forEach

                val selectedEpisodesForSeason =
                    checkedEpisodes
                        .filter { (k, v) ->
                            k.startsWith("${season.id}-") && v
                        }.keys
                        .mapNotNull { k ->
                            k.split("-").getOrNull(1)?.toIntOrNull()
                        }

                selectedEpisodesForSeason.forEach { epNum ->
                    val key = "${season.id}-$epNum"
                    if (skippedEpisodes.contains(key)) return@forEach

                    val voiceoverToUse = overrideVoiceovers[key] ?: defaultVoiceover
                    val qualityToUse = overrideQualities[key] ?: defaultQuality

                    val targetSource = sourceList.find { it.translationName == voiceoverToUse } ?: return@forEach
                    val targetEpisode = targetSource.episodes.find { it.number == epNum } ?: return@forEach

                    val finalQualityMap = targetEpisode.quality ?: emptyMap()
                    val videoUrlToUse =
                        qualityToUse?.let { finalQualityMap[it] }
                            ?: finalQualityMap.values.firstOrNull()
                            ?: targetEpisode.url

                    onAddDownload(
                        season.id,
                        epNum,
                        season.name,
                        season.russian,
                        voiceoverToUse,
                        targetSource.providerId.value,
                        videoUrlToUse,
                    )
                }
            }
            onComplete()
        }
    }
}
