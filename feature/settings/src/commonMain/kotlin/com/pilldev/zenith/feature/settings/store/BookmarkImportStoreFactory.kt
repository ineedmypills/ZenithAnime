package com.pilldev.zenith.feature.settings.store

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkImportRecord
import com.pilldev.zenith.domain.model.toBookmarkStatusKey
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.BookmarkImportManager
import com.pilldev.zenith.domain.repository.BookmarkRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject

public class BookmarkImportStoreFactory
    @Inject
    constructor(
        private val storeFactory: StoreFactory,
        private val bookmarkImportManager: BookmarkImportManager,
        private val animeRepository: AnimeRepository,
        private val bookmarkRepository: BookmarkRepository,
        private val providerRegistry: ProviderRegistry,
        private val appDispatchers: AppDispatchers,
    ) {
        public fun create(): BookmarkImportStore =
            object :
                BookmarkImportStore,
                Store<BookmarkImportStore.Intent, BookmarkImportStore.State, BookmarkImportStore.Label> by
                storeFactory.create(
                    name = "BookmarkImportStore",
                    initialState = BookmarkImportStore.State(),
                    bootstrapper = SimpleBootstrapper(Unit),
                    executorFactory = ::ExecutorImpl,
                    reducer = BookmarkImportReducer,
                ) {}

        private inner class ExecutorImpl :
            CoroutineExecutor<BookmarkImportStore.Intent, Unit, BookmarkImportStore.State, BookmarkImportMessage, BookmarkImportStore.Label>(
                mainContext = appDispatchers.main,
            ) {
            private var searchJob: Job? = null

            override fun executeAction(action: Unit) {
                scope.launch {
                    val initialProviders = providerRegistry.importProviders()
                    withContext(appDispatchers.main) {
                        dispatch(
                            BookmarkImportMessage.SetAvailableProviders(
                                providers = initialProviders.toImmutableList(),
                                selectedProviderId = initialProviders.firstOrNull()?.manifest?.id,
                            ),
                        )
                    }
                    providerRegistry.providers.collect {
                        val imports = providerRegistry.importProviders()
                        withContext(appDispatchers.main) {
                            val currentSelected = state().selectedProviderId
                            val newSelected = imports.find { it.manifest.id == currentSelected }?.manifest?.id
                                ?: imports.firstOrNull()?.manifest?.id
                            dispatch(
                                BookmarkImportMessage.SetAvailableProviders(
                                    providers = imports.toImmutableList(),
                                    selectedProviderId = newSelected,
                                ),
                            )
                        }
                    }
                }
                scope.launch {
                    bookmarkImportManager.state.collect { managerState ->
                        withContext(appDispatchers.main) {
                            dispatch(BookmarkImportMessage.SyncWithManager(managerState))
                        }
                    }
                }
            }

            override fun executeIntent(intent: BookmarkImportStore.Intent) {
                when (intent) {
                    is BookmarkImportStore.Intent.SelectProvider -> dispatch(BookmarkImportMessage.SelectProvider(intent.providerId))
                    is BookmarkImportStore.Intent.SelectFile -> selectFile(intent.fileBytes, intent.fileName, intent.extension)
                    is BookmarkImportStore.Intent.StartImport -> bookmarkImportManager.startImport()
                    is BookmarkImportStore.Intent.ResetState -> bookmarkImportManager.reset()
                    is BookmarkImportStore.Intent.SetFilter -> dispatch(BookmarkImportMessage.SetFilter(intent.filter))
                    is BookmarkImportStore.Intent.StartManualMatch -> startManualMatch()
                    is BookmarkImportStore.Intent.SearchCatalog -> performSearch(intent.query)
                    is BookmarkImportStore.Intent.ResolveMatch -> resolveMatch(intent.record, intent.matchedAnime)
                    is BookmarkImportStore.Intent.SkipMatch -> skipMatch(intent.record)
                    is BookmarkImportStore.Intent.CloseManualMatch -> dispatch(BookmarkImportMessage.CloseManualMatching)
                }
            }

            private fun selectFile(
                fileBytes: ByteArray,
                fileName: String,
                extension: String,
            ) {
                val cleanExt = extension.removePrefix(".").trim()
                val provider = state().selectedProvider ?: providerRegistry.findImportProvider(cleanExt)
                scope.launch(appDispatchers.io) {
                    val batch =
                        provider?.let {
                            when (val res = it.parseBackup(fileBytes)) {
                                is com.pilldev.zenith.provider.model.ProviderResult.Success -> res.data
                                is com.pilldev.zenith.provider.model.ProviderResult.Failure -> null
                            }
                        }
                    val totalCount = batch?.entries?.size ?: 0
                    val sourceName = batch?.sourceName ?: provider?.manifest?.name
                    withContext(appDispatchers.main) {
                        bookmarkImportManager.selectFile(
                            fileBytes = fileBytes,
                            fileName = fileName,
                            extension = cleanExt,
                            totalCount = totalCount,
                            sourceName = sourceName,
                        )
                    }
                }
            }

            private fun startManualMatch() {
                val currentState = state()
                val unmatched = currentState.records.filter { it.resultStatus == BookmarkImportRecord.ImportStatus.UNMATCHED }
                if (unmatched.isEmpty()) return

                val first = unmatched.first()
                val query = first.title.ifEmpty { first.originalTitle.orEmpty() }
                dispatch(
                    BookmarkImportMessage.StartManualMatching(
                        unmatchedRecords = unmatched,
                        firstRecord = first,
                        initialQuery = query,
                    ),
                )
                performSearch(query)
            }

            private fun performSearch(query: String) {
                dispatch(BookmarkImportMessage.UpdateSearchQuery(query))
                if (query.isBlank()) {
                    dispatch(BookmarkImportMessage.SetSearchResults(persistentListOf()))
                    dispatch(BookmarkImportMessage.SetSearching(false))
                    return
                }
                searchJob?.cancel()
                searchJob =
                    scope.launch(appDispatchers.io) {
                        withContext(appDispatchers.main) {
                            dispatch(BookmarkImportMessage.SetSearching(true))
                        }
                        val results =
                            runCatching {
                                animeRepository.searchAnimes(query, limit = 20)
                            }.getOrDefault(emptyList())

                        withContext(appDispatchers.main) {
                            dispatch(BookmarkImportMessage.SetSearchResults(results.toImmutableList()))
                            dispatch(BookmarkImportMessage.SetSearching(false))
                        }
                    }
            }

            private fun resolveMatch(
                record: BookmarkImportRecord,
                matchedAnime: Anime,
            ) {
                scope.launch(appDispatchers.io) {
                    bookmarkRepository.updateBookmark(matchedAnime, record.targetStatus.toBookmarkStatusKey())

                    withContext(appDispatchers.main) {
                        val currentState = state()
                        val updatedRecords =
                            currentState.records
                                .map {
                                    if (it.index == record.index) {
                                        it.copy(
                                            resultStatus = BookmarkImportRecord.ImportStatus.SUCCESS,
                                            matchedAnime = matchedAnime,
                                        )
                                    } else {
                                        it
                                    }
                                }.toImmutableList()

                        val remainingUnmatched = updatedRecords.filter { it.resultStatus == BookmarkImportRecord.ImportStatus.UNMATCHED }
                        val nextRecord = remainingUnmatched.firstOrNull()
                        val nextIndex =
                            if (nextRecord != null) {
                                currentState.totalUnmatchedCount - remainingUnmatched.size + 1
                            } else {
                                currentState.totalUnmatchedCount
                            }
                        val nextQuery = nextRecord?.let { it.title.ifEmpty { it.originalTitle.orEmpty() } } ?: ""

                        val newSuccessCount = currentState.successCount + 1
                        val newUnmatchedCount = (currentState.unmatchedCount - 1).coerceAtLeast(0)

                        dispatch(
                            BookmarkImportMessage.MatchResolved(
                                updatedRecords = updatedRecords,
                                nextRecord = nextRecord,
                                nextIndex = nextIndex,
                                nextQuery = nextQuery,
                                successCount = newSuccessCount,
                                unmatchedCount = newUnmatchedCount,
                            ),
                        )

                        if (nextRecord != null) {
                            performSearch(nextQuery)
                        }
                    }
                }
            }

            private fun skipMatch(record: BookmarkImportRecord) {
                val currentState = state()
                val remainingUnmatched =
                    currentState.records.filter {
                        it.resultStatus == BookmarkImportRecord.ImportStatus.UNMATCHED && it.index > record.index
                    }
                val nextRecord = remainingUnmatched.firstOrNull()
                val nextIndex = currentState.currentMatchIndex + 1
                val nextQuery = nextRecord?.let { it.title.ifEmpty { it.originalTitle.orEmpty() } } ?: ""

                dispatch(
                    BookmarkImportMessage.MatchSkipped(
                        nextRecord = nextRecord,
                        nextIndex = nextIndex,
                        nextQuery = nextQuery,
                    ),
                )

                if (nextRecord != null) {
                    performSearch(nextQuery)
                }
            }
        }
    }
