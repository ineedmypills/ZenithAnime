package com.pilldev.zenith.feature.details.store

import com.arkivanov.mvikotlin.core.store.Store
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.RelatedAnime
import com.pilldev.zenith.domain.model.VideoSource
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

public interface DetailsStore : Store<DetailsStore.Intent, DetailsStore.State, DetailsStore.Label> {
    public sealed interface Intent {
        public data class LoadDetails(
            val animeId: Int,
            val previewAnime: Anime? = null,
            val previewPoster: String? = null,
        ) : Intent

        public data class UpdateImmersiveColor(
            val posterUrl: String,
            val color: Long,
        ) : Intent

        public data class UpdateBookmarkStatus(
            val anime: Anime,
            val status: String?,
        ) : Intent

        public data class SelectTorrentRelease(
            val release: VideoSource?,
        ) : Intent

        public data class PlayTorrentEpisode(
            val anime: Anime,
            val episodeNumber: Int,
            val release: VideoSource,
        ) : Intent

        public data object DismissFeedbackPrompt : Intent

        public data class PostponeFeedbackPrompt(
            val days: Int = 14,
        ) : Intent

        public data object DisableFeedbackPrompt : Intent
    }

    public data class State(
        val anime: Anime? = null,
        val resolvedPosterUrl: String? = null,
        val resolvedPosterProvider: String? = null,
        val relatedAnime: ImmutableList<RelatedAnime> = persistentListOf(),
        val relatedPosters: ImmutableMap<Int, String> = persistentMapOf(),
        val isLoading: Boolean = false,
        val error: String? = null,
        val immersiveColor: Long? = null,
        val isBookmarked: Boolean = false,
        val bookmarkStatus: String? = null,
        val hasVideoProvider: Boolean = true,
        val playbackMode: PlaybackMode = PlaybackMode.STREAMING,
        val torrentReleases: ImmutableList<VideoSource> = persistentListOf(),
        val selectedTorrentRelease: VideoSource? = null,
        val isTorrentReleasesLoading: Boolean = false,
    ) {
        val alPosterUrl: String? get() = resolvedPosterUrl
    }

    public sealed interface Label {
        public data object ShowFeedbackPrompt : Label

        public data class PlayEpisode(
            val anime: Anime,
            val episodeNumber: Int,
            val releaseName: String?,
        ) : Label
    }
}
