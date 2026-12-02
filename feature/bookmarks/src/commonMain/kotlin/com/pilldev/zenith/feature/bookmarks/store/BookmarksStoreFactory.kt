package com.pilldev.zenith.feature.bookmarks.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.AuthRepository
import com.pilldev.zenith.domain.repository.BookmarkRepository
import com.pilldev.zenith.domain.repository.DriveSyncRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import me.tatarka.inject.annotations.Inject

public data class BookmarksStoreFactoryDeps
    @Inject
    constructor(
        val bookmarkRepository: BookmarkRepository,
    )

public class BookmarksStoreFactory
    @Inject
    constructor(
        private val storeFactory: StoreFactory,
        private val deps: BookmarksStoreFactoryDeps,
        private val repository: AnimeRepository,
        private val authManager: AuthRepository,
        private val playerSettingsManager: PlayerSettingsRepository,
        private val googleDriveManager: DriveSyncRepository,
        private val appDispatchers: AppDispatchers,
    ) {
        public fun create(): BookmarksStore =
            object :
                BookmarksStore,
                Store<BookmarksStore.Intent, BookmarksStore.State, BookmarksStore.Label> by storeFactory.create(
                    name = "BookmarksStore",
                    initialState = BookmarksStore.State(selectedStatus = playerSettingsManager.defaultBookmarkTab.value),
                    bootstrapper = SimpleBootstrapper(Unit),
                    executorFactory = {
                        BookmarksStoreExecutor(
                            deps = deps,
                            repository = repository,
                            authManager = authManager,
                            playerSettingsManager = playerSettingsManager,
                            googleDriveManager = googleDriveManager,
                            appDispatchers = appDispatchers,
                        )
                    },
                    reducer = ReducerImpl,
                ) {}

        private object ReducerImpl : Reducer<BookmarksStore.State, BookmarksStoreMessage> {
            override fun BookmarksStore.State.reduce(msg: BookmarksStoreMessage): BookmarksStore.State =
                when (msg) {
                    is BookmarksStoreMessage.SetLoading -> copy(isLoading = msg.isLoading, error = null)
                    is BookmarksStoreMessage.SetBookmarksData ->
                        copy(
                            bookmarks = msg.bookmarks.toImmutableList(),
                            isUserLoggedIn = msg.isUserLoggedIn,
                            isLoading = false,
                            error = null,
                        )

                    is BookmarksStoreMessage.SetSelectedStatus -> copy(selectedStatus = msg.status)
                    is BookmarksStoreMessage.SetError -> copy(error = msg.error, isLoading = false)
                    is BookmarksStoreMessage.ClearResolvedPosters -> copy(resolvedPosters = kotlinx.collections.immutable.persistentMapOf())
                    is BookmarksStoreMessage.UpdateResolvedPosters ->
                        copy(
                            resolvedPosters = (resolvedPosters + msg.posters).toImmutableMap(),
                        )
                }
        }
    }
