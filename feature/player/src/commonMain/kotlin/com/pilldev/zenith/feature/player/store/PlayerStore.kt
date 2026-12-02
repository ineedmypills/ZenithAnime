package com.pilldev.zenith.feature.player.store

import com.arkivanov.mvikotlin.core.store.Store
import com.pilldev.zenith.domain.model.AniSkipResult
import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.TorrentPhase
import com.pilldev.zenith.domain.model.TranslationGroup
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.feature.player.model.Anime4kConfig
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf

public data class PreloadedUrl(
    val url: String,
    val qualities: ImmutableMap<String, String> = persistentMapOf(),
    val headers: ImmutableMap<String, String> = persistentMapOf(),
    val resolution: String? = null,
)

public interface PlayerStore : Store<PlayerStore.Intent, PlayerStore.State, PlayerStore.Label> {
    public sealed interface Intent {
        public data class PreloadEpisode(
            val episodeNumber: Int,
        ) : Intent

        public data class LoadSources(
            val animeId: Int,
            val animeName: String,
            val russianName: String?,
            val initialEpisode: Int,
            val kind: String? = null,
            val status: String? = null,
            val totalEpisodes: Int = 0,
            val episodesAired: Int? = null,
            val isTestMode: Boolean = false,
            val videoUrl: String? = null,
        ) : Intent

        public data class SelectTranslation(
            val translation: TranslationGroup,
            val currentPositionMs: Long = 0L,
        ) : Intent

        public data class SelectPlayer(
            val player: VideoSource,
            val currentPositionMs: Long = 0L,
        ) : Intent

        public data class SelectEpisode(
            val episodeNumber: Int,
        ) : Intent

        public data class ChangeQuality(
            val resolution: String,
            val url: String,
            val currentPositionMs: Long = 0L,
        ) : Intent

        public object ReplayCurrentEpisode : Intent

        public object DismissCompletionOverlay : Intent

        public object CompleteAnime : Intent

        public data class SelectTorrent(
            val source: VideoSource,
        ) : Intent

        public object OnUrlHandled : Intent

        public data class OnError(
            val message: String,
        ) : Intent

        public object Retry : Intent

        public object DismissError : Intent

        public data class FetchSkipTimes(
            val durationMs: Long,
        ) : Intent

        public data class UpdatePosition(
            val position: Long,
            val duration: Long,
            val isPausedOrEnded: Boolean = false,
        ) : Intent

        public data class UpdateAnime4kConfig(
            val config: Anime4kConfig,
        ) : Intent

        public data class SaveWatchedPosition(
            val animeId: Int,
            val episodeNumber: Int,
            val position: Long,
            val duration: Long = 0,
        ) : Intent

        public data class SearchExternalSubtitles(
            val query: String? = null,
            val languages: String = "ru,en",
        ) : Intent

        public data class LoadExternalSubtitle(
            val fileId: Long,
            val releaseName: String,
        ) : Intent
    }

    public data class State(
        val animeId: Int = 0,
        val animeName: String = "",
        val russianName: String? = null,
        val playbackMode: PlaybackMode = PlaybackMode.STREAMING,
        val translationGroups: ImmutableList<TranslationGroup> = persistentListOf(),
        val torrentSources: ImmutableList<VideoSource> = persistentListOf(),
        val selectedTranslation: TranslationGroup? = null,
        val selectedPlayer: VideoSource? = null,
        val episodes: ImmutableList<EpisodeSource> = persistentListOf(),
        val currentEpisodeNumber: Int = 1,
        val resolvedUrlsCache: ImmutableMap<Int, PreloadedUrl> = persistentMapOf(),
        val preloadingEpisodes: ImmutableSet<Int> = persistentSetOf(),
        val failedPreloads: ImmutableSet<Int> = persistentSetOf(),
        val isLoading: Boolean = false,
        val isResolving: Boolean = false,
        val anime4kConfig: Anime4kConfig = Anime4kConfig(),
        val error: String? = null,
        val resolvedUrl: String? = null,
        val resolvedQualities: ImmutableMap<String, String> = persistentMapOf(),
        val resolvedResolution: String? = null,
        val resolvedHeaders: ImmutableMap<String, String> = persistentMapOf(),
        val malId: Int? = null,
        val kind: String? = null,
        val status: String? = null,
        val totalEpisodes: Int = 0,
        val episodesAired: Int? = null,
        val torrentPhase: TorrentPhase = TorrentPhase.IDLE,
        val torrentProgress: Float = 0f,
        val torrentDownloadSpeed: Long = 0L,
        val torrentActivePeers: Int = 0,
        val torrentPieceMap: ImmutableMap<Int, Boolean> = persistentMapOf(),
        val skipTimes: ImmutableList<AniSkipResult> = persistentListOf(),
        val isTestMode: Boolean = false,
        val videoUrl: String? = null,
        val externalSubtitles: ImmutableList<com.pilldev.zenith.domain.model.ExternalSubtitle> = persistentListOf(),
        val isSearchingSubtitles: Boolean = false,
        val loadingSubtitleFileId: Long? = null,
        val startPositionMs: Long = 0L,
        val isAnimeCompleted: Boolean = false,
        val watchedPositions: ImmutableMap<Int, Long> = persistentMapOf(),
        val episodeDurations: ImmutableMap<Int, Long> = persistentMapOf(),
        val hasSubtitleProvider: Boolean = true,
        val hasSkipTimingsProvider: Boolean = true,
    )

    public sealed interface Label {
        public data class PlayUrl(
            val url: String,
            val animeId: Int,
            val episodeNumber: Int,
        ) : Label

        public data class AddExternalSubtitle(
            val url: String,
            val title: String,
        ) : Label
    }
}
