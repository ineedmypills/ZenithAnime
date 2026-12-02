package com.pilldev.zenith.desktop.control

import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.player.ZenithPlayer
import com.pilldev.zenith.feature.player.store.PlayerStore
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

internal object ControlPlayerManager {
    fun inspect(
        player: ZenithPlayer,
        playerComponent: PlayerComponent
    ): JsonObject {
        val stats = player.playbackStats.value
        val shaders = player.activeShaders.value
        val state = playerComponent.models.value

        return buildJsonObject {
            put("playbackState", JsonPrimitive(player.playbackState.value.name))
            put("isPlaying", JsonPrimitive(player.isPlaying.value))
            put("isBuffering", JsonPrimitive(player.isBuffering.value))
            put("positionMs", JsonPrimitive(player.currentPosition.value))
            put("durationMs", JsonPrimitive(player.duration.value))
            put("speed", JsonPrimitive(player.playbackSpeed.value))
            put("audioTracksCount", JsonPrimitive(player.audioTracks.value.size))
            put("subtitleTracksCount", JsonPrimitive(player.subtitleTracks.value.size))
            put("subtitleScale", JsonPrimitive(player.subtitleScale.value))
            put("activeShaders", buildJsonArray { shaders.forEach { add(JsonPrimitive(it)) } })
            put("stats", buildPlaybackStatsJson(stats))
            put("storeState", buildStoreStateJson(state))
        }
    }

    private fun buildPlaybackStatsJson(stats: com.pilldev.zenith.feature.player.player.PlaybackStats) =
        buildJsonObject {
            put("videoCodec", JsonPrimitive(stats.videoCodec))
            put("audioCodec", JsonPrimitive(stats.audioCodec))
            put("resolution", JsonPrimitive(stats.resolution))
            put("fps", JsonPrimitive(stats.fps))
            put("droppedFrames", JsonPrimitive(stats.droppedFrames))
            put("hwdec", JsonPrimitive(stats.hwdecCurrent))
            put("bitrateKbps", JsonPrimitive(stats.videoBitrateKbps))
            put("vo", JsonPrimitive(stats.vo))
        }

    private fun buildStoreStateJson(state: PlayerStore.State) =
        buildJsonObject {
            put("animeId", JsonPrimitive(state.animeId))
            put("currentEpisodeNumber", JsonPrimitive(state.currentEpisodeNumber))
            put("selectedTranslation", JsonPrimitive(state.selectedTranslation?.name))
            put("selectedPlayer", JsonPrimitive(state.selectedPlayer?.name))
            put("resolvedResolution", JsonPrimitive(state.resolvedResolution))
            put("resolvedUrl", JsonPrimitive(state.resolvedUrl))
            put("isTestMode", JsonPrimitive(state.isTestMode))
            put("translations", buildTranslationsJson(state.translationGroups))
            put("qualities", buildQualitiesJson(state.resolvedQualities))
            put("skipTimes", buildSkipTimesJson(state.skipTimes))
        }

    private fun buildTranslationsJson(translations: List<com.pilldev.zenith.domain.model.TranslationGroup>) =
        buildJsonArray {
            for (t in translations) {
                add(
                    buildJsonObject {
                        put("name", JsonPrimitive(t.name))
                        put("type", JsonPrimitive(t.type.name))
                        put("playersCount", JsonPrimitive(t.players.size))
                    },
                )
            }
        }

    private fun buildQualitiesJson(qualities: Map<String, String>) =
        buildJsonArray {
            for ((res, url) in qualities) {
                add(
                    buildJsonObject {
                        put("resolution", JsonPrimitive(res))
                        put("url", JsonPrimitive(url))
                    },
                )
            }
        }

    private fun buildSkipTimesJson(skipTimes: List<com.pilldev.zenith.domain.model.AniSkipResult>) =
        buildJsonArray {
            for (skip in skipTimes) {
                add(
                    buildJsonObject {
                        put("skipType", JsonPrimitive(skip.skipType))
                        val startSec = skip.start ?: skip.interval?.startTime ?: 0.0
                        val endSec = skip.end ?: skip.interval?.endTime ?: 0.0
                        put("startMs", JsonPrimitive((startSec * 1000).toLong()))
                        put("endMs", JsonPrimitive((endSec * 1000).toLong()))
                    },
                )
            }
        }

    suspend fun selectTranslation(
        playerComponent: PlayerComponent,
        params: JsonObject
    ): JsonObject {
        val targetName = params["name"]?.jsonPrimitive?.content
        val targetIndex = params["index"]?.jsonPrimitive?.intOrNull
        val state = playerComponent.models.value
        val currentPos = playerComponent.player.currentPosition.value

        val targetGroup = when {
            targetName != null -> state.translationGroups.find { it.name.equals(targetName, ignoreCase = true) }
            targetIndex != null && targetIndex in state.translationGroups.indices -> state.translationGroups[targetIndex]
            else -> null
        }

        return if (targetGroup != null) {
            playerComponent.onIntent(
                PlayerStore.Intent.SelectTranslation(
                    translation = targetGroup,
                    currentPositionMs = currentPos,
                ),
            )
            buildJsonObject {
                put("success", JsonPrimitive(true))
                put("selected", JsonPrimitive(targetGroup.name))
                put("type", JsonPrimitive(targetGroup.type.name))
            }
        } else {
            buildJsonObject {
                put("success", JsonPrimitive(false))
                put("error", JsonPrimitive("Translation not found: name='$targetName', index=$targetIndex"))
            }
        }
    }

    suspend fun setQuality(
        playerComponent: PlayerComponent,
        params: JsonObject
    ): JsonObject {
        val resolution = requireNotNull(params["resolution"]?.jsonPrimitive?.content) { "Missing 'resolution'" }
        val state = playerComponent.models.value
        val targetUrl = state.resolvedQualities[resolution]
            ?: params["url"]?.jsonPrimitive?.content

        return if (targetUrl != null) {
            val currentPos = playerComponent.player.currentPosition.value
            playerComponent.onIntent(
                PlayerStore.Intent.ChangeQuality(
                    resolution = resolution,
                    url = targetUrl,
                    currentPositionMs = currentPos,
                ),
            )
            buildJsonObject {
                put("success", JsonPrimitive(true))
                put("resolution", JsonPrimitive(resolution))
                put("url", JsonPrimitive(targetUrl))
            }
        } else {
            buildJsonObject {
                put("success", JsonPrimitive(false))
                put("error", JsonPrimitive("Resolution '$resolution' not available in ${state.resolvedQualities.keys}"))
            }
        }
    }

    suspend fun setShader(
        playerComponent: PlayerComponent,
        params: JsonObject
    ): JsonObject {
        val engine = requireNotNull(params["engine"]?.jsonPrimitive?.content) { "Missing 'engine'" }
        val mode = params["mode"]?.jsonPrimitive?.content
        val deband = params["deband"]?.jsonPrimitive?.booleanOrNull

        playerComponent.playerSettingsManager.setAnime4kType(engine)
        if (mode != null) {
            playerComponent.playerSettingsManager.setAnime4kMode(mode)
        }
        if (deband != null) {
            playerComponent.playerSettingsManager.setDebandingEnabled(deband)
        }

        return buildJsonObject {
            put("success", JsonPrimitive(true))
            put("engine", JsonPrimitive(engine))
            if (mode != null) put("mode", JsonPrimitive(mode))
            if (deband != null) put("deband", JsonPrimitive(deband))
        }
    }

    suspend fun skip(
        playerComponent: PlayerComponent,
        params: JsonObject
    ): JsonObject {
        val explicitTargetMs = params["targetMs"]?.jsonPrimitive?.longOrNull
        val targetMs = if (explicitTargetMs != null) {
            explicitTargetMs
        } else {
            val currentPos = playerComponent.player.currentPosition.value
            val currentPosSec = currentPos / 1000.0
            val activeSkip = playerComponent.models.value.skipTimes.find { skip ->
                val start = skip.start ?: skip.interval?.startTime ?: 0.0
                val end = skip.end ?: skip.interval?.endTime ?: 0.0
                currentPosSec in start..end
            }
            if (activeSkip != null) {
                val endSec = activeSkip.end ?: activeSkip.interval?.endTime ?: 0.0
                (endSec * 1000).toLong()
            } else {
                currentPos + 85000L // Standard ~85-90s anime opening length fallback
            }
        }

        playerComponent.player.seekTo(targetMs)
        return buildJsonObject {
            put("success", JsonPrimitive(true))
            put("skippedToMs", JsonPrimitive(targetMs))
        }
    }
}
