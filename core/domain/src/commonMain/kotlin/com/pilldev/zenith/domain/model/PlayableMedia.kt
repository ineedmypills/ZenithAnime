package com.pilldev.zenith.domain.model

import kotlinx.serialization.Serializable

/**
 * Domain model representing resolved playable media stream or torrent.
 */
@Serializable
public sealed interface PlayableMedia {
    @Serializable
    public data class Direct(
        val url: String,
        val qualities: Map<String, String> = emptyMap(),
        val headers: Map<String, String> = emptyMap(),
        val resolution: String? = null,
    ) : PlayableMedia

    @Serializable
    public data class Torrent(
        val torrentUrlOrMagnet: String,
        val episodeIndex: Int = 0,
        val fileIndex: Int? = null,
    ) : PlayableMedia
}
