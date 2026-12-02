package com.pilldev.zenith.feature.player.store

import com.pilldev.zenith.domain.model.AniSkipResult
import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.TorrentPhase
import com.pilldev.zenith.domain.model.TranslationGroup
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.feature.player.model.Anime4kConfig

internal sealed interface PlayerMessage {
    data class SetMetadata(
        val animeId: Int,
        val animeName: String,
        val russianName: String?,
        val kind: String?,
        val status: String?,
        val totalEpisodes: Int,
        val episodesAired: Int?,
        val isTestMode: Boolean = false,
        val videoUrl: String? = null,
    ) : PlayerMessage

    data class SetLoading(
        val isLoading: Boolean,
    ) : PlayerMessage

    data class SetMalId(
        val malId: Int?,
    ) : PlayerMessage

    data class SetSources(
        val playbackMode: PlaybackMode,
        val translationGroups: List<TranslationGroup>,
        val torrentSources: List<VideoSource>,
        val isLoading: Boolean,
    ) : PlayerMessage

    data class SetTorrentMetrics(
        val phase: TorrentPhase,
        val progress: Float,
        val downloadSpeed: Long,
        val activePeers: Int,
        val pieceMap: Map<Int, Boolean>,
    ) : PlayerMessage

    data class SetSelectedSource(
        val translation: TranslationGroup?,
        val player: VideoSource?,
        val episodes: List<EpisodeSource>,
        val currentEpisodeNumber: Int,
    ) : PlayerMessage

    data class SetResolvedUrl(
        val resolvedUrl: String?,
        val resolvedQualities: Map<String, String>,
        val resolvedResolution: String?,
        val resolvedHeaders: Map<String, String>,
        val error: String?,
        val isResolving: Boolean,
        val startPositionMs: Long = 0L,
    ) : PlayerMessage

    data class SetResolving(
        val isResolving: Boolean,
    ) : PlayerMessage

    data class SetError(
        val error: String?,
        val isResolving: Boolean,
    ) : PlayerMessage

    data class SetSkipTimes(
        val skipTimes: List<AniSkipResult>,
    ) : PlayerMessage

    data class SetPreloading(
        val episodeNumber: Int,
        val isPreloading: Boolean,
    ) : PlayerMessage

    data class AddResolvedUrlToCache(
        val episodeNumber: Int,
        val preloadedUrl: PreloadedUrl,
    ) : PlayerMessage

    data class AddPreloadFailure(
        val episodeNumber: Int,
    ) : PlayerMessage

    data class SetExternalSubtitles(
        val subtitles: List<com.pilldev.zenith.domain.model.ExternalSubtitle>,
        val isSearching: Boolean,
    ) : PlayerMessage

    data class SetLoadingExternalSubtitle(
        val fileId: Long?,
    ) : PlayerMessage

    data class SetWatchedProgress(
        val watchedPositions: Map<Int, Long>,
        val episodeDurations: Map<Int, Long>,
    ) : PlayerMessage

    data class SetAnimeCompleted(
        val isCompleted: Boolean,
    ) : PlayerMessage

    data class SetAnime4kConfig(
        val config: Anime4kConfig,
    ) : PlayerMessage

    data class SetProviderAvailability(
        val hasSubtitles: Boolean,
        val hasSkipTimings: Boolean,
    ) : PlayerMessage
}
