package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.BookmarkEntity
import com.pilldev.zenith.data.local.dao.ZenithBookmarkDao
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.AuthRepository
import com.pilldev.zenith.domain.repository.BookmarkRepository
import com.pilldev.zenith.domain.repository.DriveSyncRepository
import com.pilldev.zenith.provider.model.MediaId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import me.tatarka.inject.annotations.Inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

@OptIn(FlowPreview::class)
@AppScope
class BookmarkRepositoryImpl
    @Inject
    constructor(
        private val authManager: AuthRepository,
        private val bookmarkDao: ZenithBookmarkDao,
        private val json: Json,
        private val googleDriveManagerLazy: () -> DriveSyncRepository,
        appDispatchers: AppDispatchers,
    ) : BookmarkRepository {
        private val syncScope = CoroutineScope(SupervisorJob() + appDispatchers.io)
        private val syncTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

        init {
            syncScope.launch {
                syncTrigger
                    .debounce(800.milliseconds)
                    .collectLatest {
                        if (authManager.isGoogleLoggedIn()) {
                            runCatching {
                                googleDriveManagerLazy().syncBookmarks()
                            }.let { }
                        }
                    }
            }
        }

        override fun observeBookmarks(): Flow<List<BookmarkItem>> {
            return bookmarkDao.getAllBookmarks().map { list ->
                list.mapNotNull { entity ->
                    if (entity.status == "deleted") return@mapNotNull null
                    runCatching {
                        val anime = json.decodeFromString<Anime>(entity.animeJson)
                        BookmarkItem(anime, entity.status, entity.timestamp)
                    }.getOrNull()
                }
            }
        }

        override suspend fun getBookmarks(): List<BookmarkItem> {
            return bookmarkDao.getAllBookmarks().first().mapNotNull { entity ->
                try {
                    if (entity.status == "deleted") return@mapNotNull null
                    val anime = json.decodeFromString<Anime>(entity.animeJson)
                    BookmarkItem(anime, entity.status, entity.timestamp)
                } catch (_: Exception) {
                    null
                }
            }
        }

        override suspend fun getBookmark(mediaId: MediaId): BookmarkItem? {
            val entity = bookmarkDao.getBookmarkById(mediaId.value) ?: return null
            if (entity.status == "deleted") return null
            return runCatching {
                val anime = json.decodeFromString<Anime>(entity.animeJson)
                BookmarkItem(anime, entity.status, entity.timestamp)
            }.getOrNull()
        }

        override suspend fun updateBookmark(
            anime: Anime,
            status: String?,
        ) {
            val bookmarkStatus = status ?: "deleted"
            val entity =
                BookmarkEntity(
                    mediaId = anime.mediaId.value,
                    status = bookmarkStatus,
                    animeJson = json.encodeToString(anime),
                    timestamp = Clock.System.now().toEpochMilliseconds(),
                )
            bookmarkDao.insertBookmark(entity)

            if (authManager.isGoogleLoggedIn()) {
                syncTrigger.tryEmit(Unit)
            }
        }
    }
