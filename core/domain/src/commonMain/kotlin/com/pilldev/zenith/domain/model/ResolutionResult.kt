package com.pilldev.zenith.domain.model

import kotlinx.serialization.Serializable

@Serializable
public sealed class ResolutionResult {
    @Serializable
    public data class Success(
        val media: PlayableMedia.Direct,
    ) : ResolutionResult() {
        val url: String get() = media.url
        val qualities: Map<String, String> get() = media.qualities
        val headers: Map<String, String> get() = media.headers
        val resolution: String? get() = media.resolution

        public constructor(
            url: String,
            qualities: Map<String, String> = emptyMap(),
            headers: Map<String, String> = emptyMap(),
            resolution: String? = null,
        ) : this(
            PlayableMedia.Direct(
                url = url,
                qualities = qualities,
                headers = headers,
                resolution = resolution,
            ),
        )
    }

    @Serializable
    public data class Torrent(
        val media: PlayableMedia.Torrent,
    ) : ResolutionResult() {
        public constructor(
            torrentUrlOrMagnet: String,
            episodeIndex: Int = 0,
            fileIndex: Int? = null,
        ) : this(
            PlayableMedia.Torrent(
                torrentUrlOrMagnet = torrentUrlOrMagnet,
                episodeIndex = episodeIndex,
                fileIndex = fileIndex,
            ),
        )
    }

    @Serializable
    public data class Error(
        val message: String,
    ) : ResolutionResult()

    @Serializable
    public data object TorrentStarted : ResolutionResult()

    public fun toPlayableMedia(): PlayableMedia? =
        when (this) {
            is Success -> media
            is Torrent -> media
            is TorrentStarted -> null
            is Error -> null
        }
}
