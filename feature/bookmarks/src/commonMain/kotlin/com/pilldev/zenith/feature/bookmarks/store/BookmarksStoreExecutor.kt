package com.pilldev.zenith.feature.bookmarks.store

import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.AuthRepository
import com.pilldev.zenith.domain.repository.DriveSyncRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal sealed interface BookmarksStoreMessage {
    data class SetLoading(
        val isLoading: Boolean,
    ) : BookmarksStoreMessage

    data class SetBookmarksData(
        val bookmarks: List<BookmarkItem>,
        val isUserLoggedIn: Boolean,
    ) : BookmarksStoreMessage

    data class SetSelectedStatus(
        val status: String,
    ) : BookmarksStoreMessage

    data class SetError(
        val error: String?,
    ) : BookmarksStoreMessage

    data object ClearResolvedPosters : BookmarksStoreMessage

    data class UpdateResolvedPosters(
        val posters: Map<Int, String>,
    ) : BookmarksStoreMessage
}

internal class BookmarksStoreExecutor(
    private val deps: BookmarksStoreFactoryDeps,
    private val repository: AnimeRepository,
    private val authManager: AuthRepository,
    private val playerSettingsManager: PlayerSettingsRepository,
    private val googleDriveManager: DriveSyncRepository,
    private val appDispatchers: AppDispatchers,
) : CoroutineExecutor<BookmarksStore.Intent, Unit, BookmarksStore.State, BookmarksStoreMessage, BookmarksStore.Label>(
        mainContext = appDispatchers.main,
    ) {
    private var observeJob: Job? = null

    override fun executeAction(action: Unit) {
        val defaultTab = playerSettingsManager.defaultBookmarkTab.value
        if (defaultTab.isNotBlank()) {
            dispatch(BookmarksStoreMessage.SetSelectedStatus(defaultTab))
        }
        startObservingBookmarks()
        startObservingSettings()
        triggerBackgroundSync()
    }

    private fun startObservingSettings() {
        scope.launch {
            combine(
                playerSettingsManager.activePosters,
                playerSettingsManager.posterFallbackOrder,
            ) { active, fallback -> active to fallback }
                .drop(1)
                .collect {
                    dispatch(BookmarksStoreMessage.ClearResolvedPosters)
                    val animes = state().bookmarks.map { it.anime }
                    prefetchPosters(animes, force = true)
                }
        }
    }

    override fun executeIntent(intent: BookmarksStore.Intent) {
        when (intent) {
            is BookmarksStore.Intent.LoadBookmarks -> startObservingBookmarks()
            is BookmarksStore.Intent.ToggleBookmark -> toggleBookmark(intent.anime)
            is BookmarksStore.Intent.UpdateBookmarkStatus -> updateBookmarkStatus(intent.anime, intent.status)
            is BookmarksStore.Intent.FilterByStatus -> dispatch(BookmarksStoreMessage.SetSelectedStatus(intent.status))
            is BookmarksStore.Intent.SyncToOnline -> syncBookmarksToOnline()
        }
    }

    private var prefetchJob: Job? = null

    private fun startObservingBookmarks() {
        observeJob?.cancel()
        observeJob =
            scope.launch {
                val isLoggedIn = withContext(appDispatchers.io) { authManager.isGoogleLoggedIn() }
                deps.bookmarkRepository.observeBookmarks().collect { bookmarks ->
                    dispatch(
                        BookmarksStoreMessage.SetBookmarksData(
                            bookmarks = bookmarks.toImmutableList(),
                            isUserLoggedIn = isLoggedIn,
                        ),
                    )
                    prefetchPosters(bookmarks.map { it.anime })
                }
            }
    }

    private fun triggerBackgroundSync() {
        scope.launch {
            val isLoggedIn = withContext(appDispatchers.io) { authManager.isGoogleLoggedIn() }
            if (isLoggedIn) {
                withContext(appDispatchers.io) {
                    googleDriveManager.syncBookmarks()
                }
            }
        }
    }

    private fun prefetchPosters(
        animes: List<Anime>,
        force: Boolean = false,
    ) {
        if (animes.isEmpty()) return
        val activePosters = playerSettingsManager.activePosters.value
        val fallbackOrder = playerSettingsManager.posterFallbackOrder.value
        val activeChain =
            fallbackOrder.filter { activePosters.contains(it) } +
                activePosters.filter { !fallbackOrder.contains(it) }

        val currentPosters = state().resolvedPosters
        val toResolve = if (force) animes else animes.filter { !currentPosters.containsKey(it.id) }
        if (toResolve.isEmpty()) return

        if (activeChain.isEmpty()) {
            dispatch(
                BookmarksStoreMessage.UpdateResolvedPosters(
                    toResolve.associate { it.id to (it.displayPoster ?: "") },
                ),
            )
            return
        }

        if (force) {
            prefetchJob?.cancel()
        }

        prefetchJob =
            scope.launch {
                val semaphore = kotlinx.coroutines.sync.Semaphore(4)
                toResolve.forEach { anime ->
                    launch {
                        semaphore.acquire()
                        try {
                            val poster =
                                withContext(appDispatchers.io) {
                                    repository.resolvePoster(anime, activeChain)
                                }
                            val resolvedUrl = poster ?: anime.displayPoster ?: ""
                            dispatch(BookmarksStoreMessage.UpdateResolvedPosters(mapOf(anime.id to resolvedUrl)))
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            dispatch(BookmarksStoreMessage.UpdateResolvedPosters(mapOf(anime.id to (anime.displayPoster ?: ""))))
                        } finally {
                            semaphore.release()
                        }
                    }
                }
            }
    }

    private fun toggleBookmark(anime: Anime) {
        val currentBookmarks = state().bookmarks
        val isBookmarked = currentBookmarks.any { it.anime.id == anime.id }
        val newStatus = if (isBookmarked) null else "planned"
        updateBookmarkStatus(anime, newStatus)
    }

    private fun updateBookmarkStatus(
        anime: Anime,
        status: String?,
    ) {
        scope.launch {
            try {
                withContext(appDispatchers.io) {
                    deps.bookmarkRepository.updateBookmark(anime, status)
                }
            } catch (e: Exception) {
                publish(BookmarksStore.Label.ShowMessage("Ошибка обновления: ${e.localizedMessage}"))
            }
        }
    }

    private fun syncBookmarksToOnline() {
        dispatch(BookmarksStoreMessage.SetLoading(true))
        scope.launch {
            try {
                val isLoggedIn = withContext(appDispatchers.io) { authManager.isGoogleLoggedIn() }
                if (!isLoggedIn) {
                    publish(BookmarksStore.Label.ShowMessage("Войдите в Google Drive для синхронизации"))
                    dispatch(BookmarksStoreMessage.SetLoading(false))
                    return@launch
                }

                val success = withContext(appDispatchers.io) { googleDriveManager.syncBookmarks() }

                if (success) {
                    publish(BookmarksStore.Label.ShowMessage("Синхронизация завершена"))
                } else {
                    val timeOk = withContext(appDispatchers.io) { googleDriveManager.checkTimeSync() }
                    if (!timeOk) {
                        dispatch(BookmarksStoreMessage.SetError("TIME_ERROR"))
                        return@launch
                    } else {
                        publish(BookmarksStore.Label.ShowMessage("Ошибка синхронизации"))
                    }
                }
                dispatch(BookmarksStoreMessage.SetLoading(false))
            } catch (e: Exception) {
                dispatch(BookmarksStoreMessage.SetError(e.localizedMessage))
            }
        }
    }
}
