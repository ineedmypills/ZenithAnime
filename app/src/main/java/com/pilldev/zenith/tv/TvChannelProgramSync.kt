package com.pilldev.zenith.tv

import android.database.sqlite.SQLiteException
import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao
import com.pilldev.zenith.data.local.dao.ZenithWatchHistoryDao
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.repository.BookmarkRepository
import com.pilldev.zenith.provider.model.MediaId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.IOException

internal class TvChannelProgramSync(
    private val bookmarkRepository: BookmarkRepository?,
    private val watchHistoryDao: ZenithWatchHistoryDao?,
    private val animeCacheDao: ZenithAnimeCacheDao?,
    private val onInitializeChannel: () -> Unit,
    private val onSyncPreviewPrograms: (List<TvPreviewProgram>) -> Unit,
    private val onUpdateWatchNext: (
        mediaId: Int,
        title: String,
        description: String?,
        posterUrl: String?,
        episodeNumber: Int,
        progressMs: Long,
        durationMs: Long,
    ) -> Unit,
    private val onRemoveWatchNext: (Int) -> Unit,
) {
    private val logger = Logger.withTag("TvChannelProgramSync")

    suspend fun syncFromDatabase() {
        val repo = bookmarkRepository ?: return
        runSyncSafely("sync TV channel from database") {
            onInitializeChannel()
            val programs = buildPreviewPrograms(repo.getBookmarks())
            if (programs.isNotEmpty()) {
                onSyncPreviewPrograms(programs)
            }
        }
    }

    fun startObserving(scope: CoroutineScope) {
        bookmarkRepository?.let { observeBookmarks(scope, it) }
        watchHistoryDao?.let { observeHistory(scope, it, animeCacheDao, bookmarkRepository) }
    }

    private fun observeBookmarks(
        scope: CoroutineScope,
        repo: BookmarkRepository,
    ) {
        scope.launch {
            runSyncSafely("observe bookmarks for TV preview channel") {
                repo.observeBookmarks().collect { bookmarks ->
                    val programs = buildPreviewPrograms(bookmarks)
                    if (programs.isNotEmpty()) {
                        onSyncPreviewPrograms(programs)
                    }
                }
            }
        }
    }

    private fun observeHistory(
        scope: CoroutineScope,
        watchDao: ZenithWatchHistoryDao,
        cacheDao: ZenithAnimeCacheDao?,
        repo: BookmarkRepository?,
    ) {
        scope.launch {
            runSyncSafely("observe watch history for TV Watch Next") {
                watchDao.getAllWatchHistory().collect { historyList ->
                    val recent = historyList.maxByOrNull { it.timestamp } ?: return@collect
                    val mediaIdInt = recent.mediaId.toIntOrNull() ?: return@collect
                    val bookmark = repo?.getBookmark(MediaId(recent.mediaId))
                    val anime = bookmark?.anime
                    val posterUrl =
                        anime?.displayPoster
                            ?: cacheDao?.getPostersForAnime(recent.mediaId)?.firstOrNull()?.url
                    val title = anime?.russian ?: anime?.name?.ifBlank { null } ?: "Anime #${recent.mediaId}"
                    val duration = recent.duration
                    val position = recent.position
                    val completionThreshold = duration * WATCH_COMPLETION_RATIO
                    if (duration > 0 && position < completionThreshold) {
                        onUpdateWatchNext(
                            mediaIdInt,
                            title,
                            anime?.description,
                            posterUrl,
                            recent.episodeNumber,
                            position,
                            duration,
                        )
                    } else if (duration > 0 && position >= completionThreshold) {
                        onRemoveWatchNext(mediaIdInt)
                    }
                }
            }
        }
    }

    private fun buildPreviewPrograms(bookmarks: List<BookmarkItem>): List<TvPreviewProgram> =
        bookmarks.take(MAX_PREVIEW_PROGRAMS).mapNotNull { bookmark ->
            val anime = bookmark.anime
            if (anime.id == 0) return@mapNotNull null
            TvPreviewProgram(
                mediaId = anime.id,
                title = anime.russian ?: anime.name.ifBlank { "Anime #${anime.id}" },
                description = anime.description,
                posterUrl = anime.displayPoster,
                episodeCount = anime.episodes.takeIf { it > 0 },
            )
        }

    private inline fun runSyncSafely(
        action: String,
        block: () -> Unit,
    ) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            logger.w(e) { "Permission denied while trying to $action" }
        } catch (e: SQLiteException) {
            logger.w(e) { "Database error while trying to $action" }
        } catch (e: IOException) {
            logger.w(e) { "I/O error while trying to $action" }
        } catch (e: IllegalArgumentException) {
            logger.w(e) { "Invalid argument while trying to $action" }
        } catch (e: IllegalStateException) {
            logger.w(e) { "Invalid state while trying to $action" }
        } catch (e: UnsupportedOperationException) {
            logger.w(e) { "Unsupported operation while trying to $action" }
        }
    }

    private companion object {
        private const val MAX_PREVIEW_PROGRAMS = 15
        private const val WATCH_COMPLETION_RATIO = 0.95
    }
}
