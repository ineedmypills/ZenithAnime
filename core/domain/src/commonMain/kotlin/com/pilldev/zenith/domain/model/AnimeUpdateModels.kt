package com.pilldev.zenith.domain.model

import kotlinx.serialization.Serializable

public sealed interface AnimeUpdateEvent {
    public val anime: Anime

    @Serializable
    public data class NewEpisode(
        override val anime: Anime,
        val episodeNumber: Int,
        val voiceover: String,
        val resumeEpisode: Int,
    ) : AnimeUpdateEvent

    @Serializable
    public data class NewSeason(
        override val anime: Anime,
        val sequelAnime: Anime,
        val isAiring: Boolean,
    ) : AnimeUpdateEvent
}
