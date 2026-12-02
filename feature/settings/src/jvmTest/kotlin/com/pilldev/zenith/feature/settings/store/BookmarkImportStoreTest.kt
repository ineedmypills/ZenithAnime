package com.pilldev.zenith.feature.settings.store

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkImportRecord
import com.pilldev.zenith.domain.model.BookmarkImportReport
import com.pilldev.zenith.domain.model.BookmarkImportState
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.BookmarkImportManager
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import com.pilldev.zenith.domain.testing.FakeBookmarkRepository
import com.pilldev.zenith.domain.testing.FakeProviderRegistry
import com.pilldev.zenith.provider.model.UserMediaStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BookmarkImportStoreTest {
    private val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()

    private val fakeDispatchers =
        object : AppDispatchers {
            override val main = testDispatcher
            override val io = testDispatcher
            override val default = testDispatcher
            override val unconfined = testDispatcher
        }

    private class LocalFakeBookmarkImportManager : BookmarkImportManager {
        private val _state = MutableStateFlow(BookmarkImportState())
        override val state: StateFlow<BookmarkImportState> = _state

        var startImportCalled = false
        var resetCalled = false

        override fun selectFile(
            fileBytes: ByteArray,
            fileName: String,
            extension: String,
            totalCount: Int,
            sourceName: String?,
        ) {
            _state.value =
                _state.value.copy(
                    fileBytes = fileBytes,
                    fileName = fileName,
                    fileExtension = extension,
                    total = totalCount,
                    sourceName = sourceName,
                )
        }

        override fun startImport() {
            startImportCalled = true
            _state.value =
                _state.value.copy(
                    status = BookmarkImportState.Status.IMPORTING,
                    progress = 0.5f,
                    current = 1,
                    total = 2,
                    currentAnimeName = "Re:Zero",
                )
        }

        override fun reset() {
            resetCalled = true
            _state.value = BookmarkImportState()
        }

        fun emitCompleted(report: BookmarkImportReport) {
            _state.value =
                _state.value.copy(
                    status = BookmarkImportState.Status.COMPLETED,
                    report = report,
                )
        }

        fun emitError(message: String) {
            _state.value =
                _state.value.copy(
                    status = BookmarkImportState.Status.ERROR,
                    error = message,
                )
        }
    }

    private val fakeManager = LocalFakeBookmarkImportManager()
    private val fakeAnimeRepository = FakeAnimeRepository()
    private val fakeBookmarkRepository = FakeBookmarkRepository()
    private val fakeProviderRegistry = FakeProviderRegistry()

    private fun createStore(): BookmarkImportStore {
        val factory =
            BookmarkImportStoreFactory(
                storeFactory = DefaultStoreFactory(),
                bookmarkImportManager = fakeManager,
                animeRepository = fakeAnimeRepository,
                bookmarkRepository = fakeBookmarkRepository,
                providerRegistry = fakeProviderRegistry,
                appDispatchers = fakeDispatchers,
            )
        return factory.create()
    }

    @Test
    fun selectFile_delegatesToManagerAndUpdatesState() =
        runTest {
            val store = createStore()
            val bytes = "id,name,romaji\n1,Re:Zero,Re:Zero".encodeToByteArray()

            store.accept(BookmarkImportStore.Intent.SelectFile(bytes, "bookmarks.csv", "csv"))

            val state = store.state
            assertEquals("bookmarks.csv", state.fileName)
            assertEquals("csv", state.fileExtension)
            assertNull(state.error)
        }

    @Test
    fun startImport_triggersManagerAndObservesProgressAndCompletion() =
        runTest {
            val store = createStore()
            val bytes = "id,name,romaji\n1,Re:Zero,Re:Zero".encodeToByteArray()
            val expectedReport =
                BookmarkImportReport(
                    sourceName = "Mock",
                    records =
                        listOf(
                            BookmarkImportRecord(
                                index = 1,
                                title = "Re:Zero",
                                targetStatus = UserMediaStatus.PLANNED,
                                resultStatus = BookmarkImportRecord.ImportStatus.SUCCESS,
                            ),
                        ),
                    totalCount = 1,
                    successCount = 1,
                    unmatchedCount = 0,
                    existsCount = 0,
                    errorCount = 0,
                )

            store.accept(BookmarkImportStore.Intent.SelectFile(bytes, "bookmarks.csv", "csv"))
            store.accept(BookmarkImportStore.Intent.StartImport)

            assertTrue(fakeManager.startImportCalled)
            assertTrue(store.state.isImporting)
            assertEquals(0.5f, store.state.progress)

            fakeManager.emitCompleted(expectedReport)

            val state = store.state
            assertFalse(state.isImporting)
            assertEquals(1, state.successCount)
            assertEquals(1, state.records.size)
            assertEquals(BookmarkImportRecord.ImportStatus.SUCCESS, state.records.first().resultStatus)
            assertNull(state.error)
        }

    @Test
    fun manualMatchingFlow_searchAndResolve_updatesBookmarksAndState() =
        runTest {
            val store = createStore()
            val unmatchedRecord =
                BookmarkImportRecord(
                    index = 1,
                    title = "РеЗеро",
                    originalTitle = "Re:Zero",
                    targetStatus = UserMediaStatus.WATCHING,
                    resultStatus = BookmarkImportRecord.ImportStatus.UNMATCHED,
                )
            val expectedReport =
                BookmarkImportReport(
                    sourceName = "Mock",
                    records = listOf(unmatchedRecord),
                    totalCount = 1,
                    successCount = 0,
                    unmatchedCount = 1,
                    existsCount = 0,
                    errorCount = 0,
                )

            val matchedAnime =
                Anime(
                    id = 31240,
                    name = "Re:Zero kara Hajimeru Isekai Seikatsu",
                    russian = "Re:Zero. Жизнь с нуля в альтернативном мире",
                )

            fakeAnimeRepository.searchResults = listOf(matchedAnime)

            fakeManager.emitCompleted(expectedReport)

            store.accept(BookmarkImportStore.Intent.StartManualMatch)

            assertTrue(store.state.isManualMatching)
            assertEquals(unmatchedRecord, store.state.currentMatchRecord)
            assertEquals("РеЗеро", store.state.searchQuery)
            assertEquals(1, store.state.searchResults.size)

            store.accept(BookmarkImportStore.Intent.ResolveMatch(unmatchedRecord, matchedAnime))

            val saved = fakeBookmarkRepository.getBookmark(matchedAnime.mediaId)
            assertEquals("watching", saved?.status)
            assertEquals(1, store.state.successCount)
            assertEquals(0, store.state.unmatchedCount)
            assertFalse(store.state.isManualMatching)
        }

    @Test
    fun errorState_reflectedInStore() =
        runTest {
            val store = createStore()
            fakeManager.emitError("Network error during import")

            val state = store.state
            assertFalse(state.isImporting)
            assertEquals("Network error during import", state.error)
        }

    @Test
    fun setFilter_andResetState_updatesStateProperly() =
        runTest {
            val store = createStore()
            store.accept(BookmarkImportStore.Intent.SetFilter(BookmarkImportStore.ResultFilter.SUCCESS))
            assertEquals(BookmarkImportStore.ResultFilter.SUCCESS, store.state.activeFilter)

            store.accept(BookmarkImportStore.Intent.ResetState)
            assertTrue(fakeManager.resetCalled)
            assertNull(store.state.fileBytes)
            assertNull(store.state.fileName)
        }

    @Test
    fun availableProviders_loadedFromRegistryAndSelectable() =
        runTest {
            val fakeProvider = com.pilldev.zenith.domain.testing.FakeImportProvider(
                id = "external_app",
                name = "ExternalApp",
                supportedExtensions = listOf("csv"),
            )
            fakeProviderRegistry.register(fakeProvider)

            val store = createStore()

            assertEquals(1, store.state.availableProviders.size)
            assertEquals("external_app", store.state.selectedProviderId?.value)
            assertEquals(
                "ExternalApp",
                store.state.selectedProvider
                    ?.manifest
                    ?.name
            )

            val otherProviderId = com.pilldev.zenith.provider.model
                .ProviderId("other")
            store.accept(BookmarkImportStore.Intent.SelectProvider(otherProviderId))
            assertEquals(otherProviderId, store.state.selectedProviderId)
        }

    @Test
    fun nonImportProviders_suchAsProviderAOrCatalog_areFilteredOutFromAvailableProviders() =
        runTest {
            val external_app = com.pilldev.zenith.domain.testing.FakeImportProvider(
                id = "external_app",
                name = "ExternalApp",
                supportedExtensions = listOf("csv"),
            )
            val catalog = com.pilldev.zenith.domain.testing.FakeCatalogProvider(
                id = "catalog",
                name = "Catalog",
            )
            val providerAAdapter = com.pilldev.zenith.domain.testing.FakeImportProvider(
                id = "provider_a",
                name = "ProviderA",
                capabilities = setOf(com.pilldev.zenith.provider.model.ProviderCapability.MEDIA_SOURCE),
            )

            fakeProviderRegistry.register(external_app)
            fakeProviderRegistry.register(catalog)
            fakeProviderRegistry.register(providerAAdapter)

            val store = createStore()

            assertEquals(1, store.state.availableProviders.size)
            assertEquals(
                "external_app",
                store.state.availableProviders
                    .first()
                    .manifest.id.value
            )
        }
}
