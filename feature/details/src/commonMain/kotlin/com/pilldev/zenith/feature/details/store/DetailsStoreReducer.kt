package com.pilldev.zenith.feature.details.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.RelatedAnime
import com.pilldev.zenith.domain.model.VideoSource
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap

internal sealed interface DetailsMessage {
    data class SetLoading(
        val isLoading: Boolean,
    ) : DetailsMessage

    data class SetAnime(
        val anime: Anime,
    ) : DetailsMessage

    data class SetResolvedPoster(
        val url: String?,
        val provider: String? = null,
    ) : DetailsMessage

    data class SetAlPoster(
        val url: String?,
    ) : DetailsMessage

    data class SetRelated(
        val related: List<RelatedAnime>,
    ) : DetailsMessage

    data class SetRelatedPosters(
        val posters: Map<Int, String>,
    ) : DetailsMessage

    data class SetImmersiveColor(
        val color: Long?,
    ) : DetailsMessage

    data class SetBookmarkData(
        val isBookmarked: Boolean,
        val status: String?,
    ) : DetailsMessage

    data class SetError(
        val error: String?,
    ) : DetailsMessage

    data class SetHasVideoProvider(
        val hasVideo: Boolean,
    ) : DetailsMessage

    data class SetPlaybackMode(
        val mode: PlaybackMode,
    ) : DetailsMessage

    data class SetTorrentReleases(
        val releases: List<VideoSource>,
        val isLoading: Boolean,
    ) : DetailsMessage

    data class SetSelectedTorrentRelease(
        val release: VideoSource?,
    ) : DetailsMessage

    data object ResetForNewAnime : DetailsMessage
}

internal object DetailsReducer : Reducer<DetailsStore.State, DetailsMessage> {
    override fun DetailsStore.State.reduce(msg: DetailsMessage): DetailsStore.State =
        when (msg) {
            is DetailsMessage.ResetForNewAnime ->
                DetailsStore.State(
                    hasVideoProvider = hasVideoProvider,
                    playbackMode = playbackMode,
                )
            is DetailsMessage.SetLoading -> copy(isLoading = msg.isLoading, error = null)
            is DetailsMessage.SetAnime -> copy(anime = mergeAnimePreservingPopulated(anime, msg.anime), error = null)
            is DetailsMessage.SetResolvedPoster ->
                if (msg.url.isNullOrBlank()) {
                    this
                } else {
                    copy(
                        resolvedPosterUrl = msg.url,
                        resolvedPosterProvider = msg.provider ?: resolvedPosterProvider,
                    )
                }
            is DetailsMessage.SetAlPoster ->
                if (msg.url.isNullOrBlank()) {
                    this
                } else {
                    copy(resolvedPosterUrl = msg.url)
                }
            is DetailsMessage.SetRelated -> copy(relatedAnime = msg.related.toImmutableList())
            is DetailsMessage.SetRelatedPosters -> copy(relatedPosters = (relatedPosters + msg.posters).toImmutableMap())
            is DetailsMessage.SetImmersiveColor -> copy(immersiveColor = msg.color)
            is DetailsMessage.SetBookmarkData ->
                copy(
                    isBookmarked = msg.isBookmarked,
                    bookmarkStatus = msg.status,
                )
            is DetailsMessage.SetError -> copy(error = msg.error, isLoading = false)
            is DetailsMessage.SetHasVideoProvider -> copy(hasVideoProvider = msg.hasVideo)
            is DetailsMessage.SetPlaybackMode -> copy(playbackMode = msg.mode)
            is DetailsMessage.SetTorrentReleases ->
                copy(
                    torrentReleases = msg.releases.toImmutableList(),
                    isTorrentReleasesLoading = msg.isLoading,
                )
            is DetailsMessage.SetSelectedTorrentRelease -> copy(selectedTorrentRelease = msg.release)
        }

    private fun mergeAnimePreservingPopulated(
        existing: Anime?,
        incoming: Anime,
    ): Anime {
        if (existing == null || existing.id != incoming.id) return incoming
        return incoming.copy(
            malId = incoming.malId ?: existing.malId,
            name = incoming.name.ifBlank { existing.name },
            russian = incoming.russian?.takeIf { it.isNotBlank() } ?: existing.russian,
            image = incoming.image ?: existing.image,
            poster = incoming.poster ?: existing.poster,
            kind = incoming.kind?.takeIf { it.isNotBlank() } ?: existing.kind,
            status = incoming.status?.takeIf { it.isNotBlank() } ?: existing.status,
            score = incoming.score?.takeIf { it.isNotBlank() } ?: existing.score,
            episodes = if (incoming.episodes > 0) incoming.episodes else existing.episodes,
            episodesAired = incoming.episodesAired ?: existing.episodesAired,
            rating = incoming.rating?.takeIf { it.isNotBlank() } ?: existing.rating,
            description = incoming.description?.takeIf { it.isNotBlank() } ?: existing.description,
            genres = incoming.genres?.takeIf { it.isNotEmpty() } ?: existing.genres,
            studios = incoming.studios?.takeIf { it.isNotEmpty() } ?: existing.studios,
            mediaRef =
                incoming.mediaRef.copy(
                    externalIds = existing.mediaRef.externalIds + incoming.mediaRef.externalIds,
                    title = incoming.mediaRef.title.ifBlank { existing.mediaRef.title },
                    alternateTitles = incoming.mediaRef.alternateTitles.ifEmpty { existing.mediaRef.alternateTitles },
                ),
            posterUrl = incoming.posterUrl?.takeIf { it.isNotBlank() } ?: existing.posterUrl,
            bannerUrl = incoming.bannerUrl?.takeIf { it.isNotBlank() } ?: existing.bannerUrl,
        )
    }
}
