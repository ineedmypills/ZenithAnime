package com.pilldev.zenith.desktop.control

import com.pilldev.zenith.feature.player.player.ZenithPlayer
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject

/**
 * Extracts and formats runtime playback and engine state from [ZenithPlayer].
 */
public object ControlPlayerInspector {
    public fun inspect(player: ZenithPlayer): JsonObject {
        val stats = player.playbackStats.value
        val shaders = player.activeShaders.value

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
            put(
                "stats",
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
            )
        }
    }
}
