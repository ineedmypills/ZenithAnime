package com.pilldev.zenith.feature.player.store

import com.pilldev.zenith.domain.model.DownloadStatus
import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.TranslationGroup
import com.pilldev.zenith.domain.model.TranslationType
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AuthRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.usecase.player.GroupSourcesUseCase
import com.pilldev.zenith.domain.usecase.player.ResolveEpisodeUrlUseCase
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class PlayerSourceLoader(
    private val repository: AnimeRepository,
    private val authManager: AuthRepository,
    private val playerSettingsManager: PlayerSettingsRepository,
    private val groupSourcesUseCase: GroupSourcesUseCase,
    resolveEpisodeUrlUseCase: ResolveEpisodeUrlUseCase,
    private val downloadRepository: com.pilldev.zenith.domain.repository.DownloadRepository,
    private val ioDispatcher: CoroutineDispatcher,
    torrentHandler: PlayerTorrentHandler,
) {
    private val resolverDelegate =
        PlayerEpisodeResolverDelegate(
            resolveEpisodeUrlUseCase = resolveEpisodeUrlUseCase,
            ioDispatcher = ioDispatcher,
            torrentHandler = torrentHandler,
        )
    internal val selectionHandler: PlayerSelectionHandler =
        PlayerSelectionHandler(
            authManager = authManager,
            playerSettingsManager = playerSettingsManager,
            ioDispatcher = ioDispatcher,
            resolverDelegate = resolverDelegate,
        )
    private var loadJob: Job? = null

    internal fun cancelAll() {
        loadJob?.cancel()
        resolverDelegate.cancel()
    }

    internal fun selectTranslation(
        translation: TranslationGroup,
        scope: CoroutineScope,
        state: () -> PlayerStore.State,
        dispatch: (PlayerMessage) -> Unit,
        publish: (PlayerStore.Label) -> Unit,
        currentPositionMs: Long = 0L,
    ): Unit = selectionHandler.selectTranslation(translation, scope, state, dispatch, publish, currentPositionMs)

    internal fun selectPlayer(
        player: VideoSource,
        scope: CoroutineScope,
        state: () -> PlayerStore.State,
        dispatch: (PlayerMessage) -> Unit,
        publish: (PlayerStore.Label) -> Unit,
        currentPositionMs: Long = 0L,
    ): Unit = selectionHandler.selectPlayer(player, scope, state, dispatch, publish, currentPositionMs)

    internal fun preloadEpisode(
        episodeNumber: Int,
        scope: CoroutineScope,
        state: () -> PlayerStore.State,
        dispatch: (PlayerMessage) -> Unit,
    ): Unit = selectionHandler.preloadEpisode(episodeNumber, scope, state, dispatch)

    internal fun selectEpisode(
        episodeNumber: Int,
        scope: CoroutineScope,
        state: () -> PlayerStore.State,
        dispatch: (PlayerMessage) -> Unit,
        publish: (PlayerStore.Label) -> Unit,
    ): Unit = selectionHandler.selectEpisode(episodeNumber, scope, state, dispatch, publish)

    internal fun resolveEpisodeUrl(
        url: String,
        episodeNumber: Int,
        providerId: ProviderId,
        scope: CoroutineScope,
        state: () -> PlayerStore.State,
        dispatch: (PlayerMessage) -> Unit,
        publish: (PlayerStore.Label) -> Unit,
    ) {
        resolverDelegate.resolveEpisodeUrl(url, episodeNumber, providerId, scope, state, dispatch, publish)
    }

    internal fun loadSources(
        intent: PlayerStore.Intent.LoadSources,
        scope: CoroutineScope,
        state: () -> PlayerStore.State,
        dispatch: (PlayerMessage) -> Unit,
        publish: (PlayerStore.Label) -> Unit,
    ) {
        loadJob?.cancel()
        loadJob =
            scope.launch {
                val directVideoUrl = intent.videoUrl?.trim()?.takeIf { it.isNotEmpty() }
                dispatch(
                    PlayerMessage.SetMetadata(
                        animeId = intent.animeId,
                        animeName = intent.animeName,
                        russianName = intent.russianName,
                        kind = intent.kind,
                        status = intent.status,
                        totalEpisodes = intent.totalEpisodes,
                        episodesAired = intent.episodesAired,
                        isTestMode = intent.isTestMode,
                        videoUrl = directVideoUrl,
                    ),
                )
                dispatch(PlayerMessage.SetLoading(true))
                val safeInitialEpisode = if (intent.initialEpisode > 0) intent.initialEpisode else 1
                dispatch(PlayerMessage.SetSelectedSource(null, null, emptyList(), safeInitialEpisode))
                dispatch(
                    PlayerMessage.SetResolvedUrl(
                        resolvedUrl = null,
                        resolvedQualities = emptyMap(),
                        resolvedResolution = null,
                        resolvedHeaders = emptyMap(),
                        error = null,
                        isResolving = false,
                    ),
                )
                if (directVideoUrl != null) {
                    val directEpisode = EpisodeSource(number = safeInitialEpisode, url = directVideoUrl)
                    val directPlayer =
                        VideoSource(
                            name = "Direct Stream",
                            translationName = "Direct",
                            translationType = TranslationType.VO,
                            providerId = ProviderId("direct"),
                            episodes = listOf(directEpisode),
                        )
                    val directGroup =
                        TranslationGroup(
                            name = "Direct",
                            type = TranslationType.VO,
                            players = listOf(directPlayer),
                        )
                    dispatch(
                        PlayerMessage.SetSources(
                            playbackMode = PlaybackMode.STREAMING,
                            translationGroups = listOf(directGroup),
                            torrentSources = emptyList(),
                            isLoading = false,
                        ),
                    )
                    dispatch(
                        PlayerMessage.SetSelectedSource(
                            translation = directGroup,
                            player = directPlayer,
                            episodes = directPlayer.episodes,
                            currentEpisodeNumber = safeInitialEpisode,
                        ),
                    )
                    if (directVideoUrl.startsWith("magnet:") || directVideoUrl.contains(".torrent")) {
                        resolverDelegate.resolveEpisodeUrl(
                            url = directVideoUrl,
                            episodeNumber = safeInitialEpisode,
                            providerId = directPlayer.providerId,
                            scope = scope,
                            state = state,
                            dispatch = dispatch,
                            publish = publish,
                        )
                    } else {
                        dispatch(
                            PlayerMessage.SetResolvedUrl(
                                resolvedUrl = directVideoUrl,
                                resolvedQualities = mapOf("Auto" to directVideoUrl),
                                resolvedResolution = null,
                                resolvedHeaders = emptyMap(),
                                error = null,
                                isResolving = false,
                                startPositionMs = 0L,
                            ),
                        )
                        publish(PlayerStore.Label.PlayUrl(directVideoUrl, intent.animeId, safeInitialEpisode))
                    }
                    return@launch
                }
                try {
                    val isOffline = withContext(ioDispatcher) { playerSettingsManager.isOfflineMode.value }
                    val downloadedEpisodes = withContext(ioDispatcher) {
                        downloadRepository.getDownloadsForAnime(MediaId(intent.animeId.toString()))
                    }.filter { it.status == DownloadStatus.COMPLETED && !it.localPath.isNullOrBlank() }

                    val malId = if (!isOffline) {
                        withContext(ioDispatcher) { repository.getMalId(intent.animeId, intent.animeName, intent.russianName) }
                    } else {
                        null
                    }
                    if (malId != null) dispatch(PlayerMessage.SetMalId(malId))

                    val fetchResult = if (!isOffline) {
                        withContext(ioDispatcher) { repository.getSources(intent.animeId, intent.animeName, intent.russianName) }
                    } else {
                        null
                    }

                    val playbackMode = withContext(ioDispatcher) { playerSettingsManager.playbackMode.value }
                    val torrentSources = fetchResult?.sources?.filter { it.isTorrent } ?: emptyList()
                    val translationSources = fetchResult?.sources?.filter { !it.isTorrent } ?: emptyList()

                    var groupedTranslations = if (!isOffline) {
                        withContext(ioDispatcher) {
                            groupSourcesUseCase(translationSources, intent.kind, intent.status, intent.totalEpisodes, intent.episodesAired)
                        }
                    } else {
                        emptyList()
                    }

                    if (downloadedEpisodes.isNotEmpty()) {
                        val localEpisodes = downloadedEpisodes
                            .map { dl ->
                                EpisodeSource(number = dl.episodeNumber, url = "file://${dl.localPath}")
                            }.sortedBy { it.number }
                        val localPlayer = VideoSource("Скачанные", "Оффлайн", TranslationType.VO, ProviderId("local"), localEpisodes)
                        val localGroup = TranslationGroup("Оффлайн", TranslationType.VO, listOf(localPlayer))
                        groupedTranslations = listOf(localGroup) + groupedTranslations
                    }

                    dispatch(
                        PlayerMessage.SetSources(
                            playbackMode = playbackMode,
                            translationGroups = groupedTranslations,
                            torrentSources = torrentSources,
                            isLoading = false,
                        ),
                    )
                    if (playbackMode == PlaybackMode.STREAMING && groupedTranslations.isEmpty()) {
                        dispatch(PlayerMessage.SetError(if (isOffline) "Нет скачанных серий в оффлайн режиме." else "Источники не найдены. попробуйте другую озвучку или обновите страницу.", false))
                        return@launch
                    }
                    if (playbackMode == PlaybackMode.TORRENTS && torrentSources.isEmpty()) {
                        dispatch(PlayerMessage.SetError(if (isOffline) "Торренты недоступны в оффлайн режиме." else "Торренты не найдены. проверьте настройки трекеров.", false))
                        return@launch
                    }
                    val lastWatchedEp = withContext(ioDispatcher) { playerSettingsManager.getLastWatchedEpisode(intent.animeId) }
                    var targetEpisode = if (intent.initialEpisode > 0) intent.initialEpisode else 1
                    var targetStartPosition = 0L

                    if (intent.initialEpisode <= 1 && lastWatchedEp != null) {
                        val pos = withContext(ioDispatcher) { playerSettingsManager.getPosition(intent.animeId, lastWatchedEp) }
                        val dur = withContext(ioDispatcher) { playerSettingsManager.getDuration(intent.animeId, lastWatchedEp) }
                        val isCompleted = dur > 0L && (pos >= dur - 15000L || pos >= (dur * 0.9).toLong())
                        targetEpisode = if (isCompleted) lastWatchedEp + 1 else lastWatchedEp
                        targetStartPosition = if (isCompleted) 0L else pos
                    }

                    if (playbackMode == PlaybackMode.STREAMING) {
                        val lastVoiceover = withContext(ioDispatcher) { authManager.getLastVoiceover(intent.animeId) }
                        val lastPlayer = withContext(ioDispatcher) { authManager.getLastPlayer(intent.animeId) }
                        val preferredTranslation = (
                            if (isOffline && downloadedEpisodes.isNotEmpty()) {
                                groupedTranslations.first()
                            } else if (lastVoiceover != null) {
                                groupedTranslations.find { it.name == lastVoiceover }
                            } else {
                                groupedTranslations.firstOrNull()
                            }
                        ) ?: groupedTranslations.firstOrNull()

                        preferredTranslation?.let { trans ->
                            val preferredPlayer = trans.players.find { it.name == lastPlayer } ?: trans.players.firstOrNull()
                            val availableEpisode = preferredPlayer?.episodes?.find { it.number == targetEpisode }
                                ?: preferredPlayer?.episodes?.lastOrNull()
                            val actualEpisodeNumber = availableEpisode?.number ?: targetEpisode
                            val actualStartPos = if (actualEpisodeNumber == targetEpisode) targetStartPosition else 0L

                            dispatch(PlayerMessage.SetSelectedSource(trans, preferredPlayer, preferredPlayer?.episodes ?: emptyList(), actualEpisodeNumber))
                            if (trans.name != "Оффлайн") {
                                withContext(ioDispatcher) {
                                    authManager.saveLastVoiceover(intent.animeId, trans.name)
                                    preferredPlayer?.let { authManager.saveLastPlayer(intent.animeId, it.name) }
                                }
                            }
                            availableEpisode?.let { ep ->
                                preferredPlayer?.let { player ->
                                    resolverDelegate.resolveEpisodeUrl(ep.url, ep.number, player.providerId, scope, state, dispatch, publish, actualStartPos)
                                }
                            }
                        }
                    } else {
                        val lastPlayer = withContext(ioDispatcher) { authManager.getLastPlayer(intent.animeId) }
                        val preferredTorrent = (if (lastPlayer != null) torrentSources.find { it.name == lastPlayer } else null)
                            ?: torrentSources.firstOrNull()
                        val availableEpisode = preferredTorrent?.episodes?.find { it.number == targetEpisode }
                            ?: preferredTorrent?.episodes?.firstOrNull()
                        val actualEpisodeNumber = availableEpisode?.number ?: targetEpisode
                        val actualStartPos = if (actualEpisodeNumber == targetEpisode) targetStartPosition else 0L

                        dispatch(PlayerMessage.SetSelectedSource(null, preferredTorrent, preferredTorrent?.episodes ?: emptyList(), actualEpisodeNumber))
                        preferredTorrent?.let { torrent ->
                            withContext(ioDispatcher) {
                                authManager.saveLastPlayer(intent.animeId, torrent.name)
                            }
                        }
                        availableEpisode?.let { ep ->
                            preferredTorrent?.let { torrent ->
                                resolverDelegate.resolveEpisodeUrl(ep.url, ep.number, torrent.providerId, scope, state, dispatch, publish, actualStartPos)
                            }
                        }
                    }
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    dispatch(PlayerMessage.SetError(e.localizedMessage, false))
                }
            }
    }
}
