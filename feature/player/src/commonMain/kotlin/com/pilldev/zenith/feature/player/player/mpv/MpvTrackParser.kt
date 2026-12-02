package com.pilldev.zenith.feature.player.player.mpv

import com.pilldev.zenith.feature.player.player.TrackInfo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

internal data class MpvTracks(
    val audio: List<TrackInfo>,
    val subtitles: List<TrackInfo>,
) {
    companion object {
        val EMPTY: MpvTracks = MpvTracks(emptyList(), emptyList())
    }
}

internal object MpvTrackParser {
    private val json = Json { ignoreUnknownKeys = true }

    /** Parses the JSON that mpv returns for the `track-list` property. Malformed input yields [MpvTracks.EMPTY]. */
    fun parse(trackListJson: String): MpvTracks {
        val root = runCatching { json.parseToJsonElement(trackListJson) }.getOrNull() ?: return MpvTracks.EMPTY
        val entries =
            when (root) {
                is JsonArray -> root
                is JsonObject -> root["data"] as? JsonArray
                else -> null
            } ?: return MpvTracks.EMPTY

        val audio = mutableListOf<TrackInfo>()
        val subtitles = mutableListOf<TrackInfo>()
        for (element in entries) {
            val track = element as? JsonObject ?: continue
            val type = track["type"]?.jsonPrimitive?.contentOrNull ?: continue
            val id = track["id"]?.jsonPrimitive?.intOrNull ?: continue
            val title = track["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            val lang = track["lang"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            val info =
                TrackInfo(
                    index = id,
                    name = title ?: if (lang != null) "Track $id ($lang)" else "Track $id",
                    language = lang,
                    isSelected = track["selected"]?.jsonPrimitive?.booleanOrNull ?: false,
                )
            when (type) {
                "audio" -> audio += info
                "sub" -> subtitles += info
            }
        }
        return MpvTracks(audio, subtitles)
    }
}
