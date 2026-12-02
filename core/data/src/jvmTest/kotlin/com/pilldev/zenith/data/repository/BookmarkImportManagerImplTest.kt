package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.testing.FakeAppNotificationManager
import com.pilldev.zenith.domain.model.BookmarkImportRecord
import com.pilldev.zenith.domain.model.BookmarkImportReport
import com.pilldev.zenith.domain.model.BookmarkImportState
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import com.pilldev.zenith.domain.testing.FakeBookmarkRepository
import com.pilldev.zenith.domain.testing.FakeProviderRegistry
import com.pilldev.zenith.domain.usecase.bookmark.ImportBookmarksUseCase
import com.pilldev.zenith.provider.ImportBatch
import com.pilldev.zenith.provider.ImportProvider
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.UserMediaStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeImportBookmarksUseCase(
    fakeRegistry: FakeProviderRegistry,
    appDispatchers: AppDispatchers,
) : ImportBookmarksUseCase(
        providerRegistry = fakeRegistry,
        animeRepository = FakeAnimeRepository(),
        bookmarkRepository = FakeBookmarkRepository(),
        appDispatchers = appDispatchers,
    ) {
    var result: Result<BookmarkImportReport> = Result.success(BookmarkImportReport("Mock", emptyList(), 0, 0, 0, 0, 0))
    var onProgressInvocation: (suspend (Int, Int, String) -> Unit)? = null

    override suspend operator fun invoke(
        fileBytes: ByteArray,
        fileExtension: String,
        onProgress: suspend (current: Int, total: Int, name: String) -> Unit,
    ): Result<BookmarkImportReport> {
        onProgressInvocation?.invoke(1, 1, "Re:Zero")
        return result
    }
}

private class FakeTestImportProvider(
    override val supportedExtensions: List<String> = listOf("csv"),
) : ImportProvider {
    override val manifest = PluginManifest(
        id = com.pilldev.zenith.provider.model
            .ProviderId("mock-import"),
        name = "Mock Import",
        version = "1.0.0",
        capabilities = setOf(ProviderCapability.IMPORT),
    )

    override suspend fun parseBackup(data: ByteArray): ProviderResult<ImportBatch> = ProviderResult.Success(ImportBatch("MockSource", emptyList()))

    override suspend fun dispose() {}
}

@OptIn(ExperimentalCoroutinesApi::class)
class BookmarkImportManagerImplTest {
    private val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private val fakeDispatchers =
        object : AppDispatchers {
            override val main = testDispatcher
            override val io = testDispatcher
            override val default = testDispatcher
            override val unconfined = testDispatcher
        }

    private val fakeRegistry = FakeProviderRegistry(listOf(FakeTestImportProvider(listOf("csv"))))
    private val importUseCase = FakeImportBookmarksUseCase(fakeRegistry, fakeDispatchers)
    private val notificationManager = FakeAppNotificationManager()

    private fun createManager(): BookmarkImportManagerImpl =
        BookmarkImportManagerImpl(
            importBookmarksUseCase = importUseCase,
            providerRegistry = fakeRegistry,
            importNotificationManager = notificationManager,
            appDispatchers = fakeDispatchers,
            applicationScope = testScope,
        )

    @Test
    fun selectFile_updatesStateToIdleWithFile() {
        val manager = createManager()
        val bytes = "csvContent".encodeToByteArray()
        manager.selectFile(bytes, "bookmarks.csv", "csv", 10)

        val state = manager.state.value
        assertEquals(BookmarkImportState.Status.IDLE, state.status)
        assertEquals("bookmarks.csv", state.fileName)
        assertEquals("csv", state.fileExtension)
        assertEquals(10, state.total)
    }

    @Test
    fun startImport_success_notifiesProgressAndCompletion() =
        runTest {
            val manager = createManager()
            val report =
                BookmarkImportReport(
                    sourceName = "Mock",
                    records =
                        listOf(
                            BookmarkImportRecord(
                                index = 1,
                                title = "Re:Zero",
                                targetStatus = UserMediaStatus.WATCHING,
                                resultStatus = BookmarkImportRecord.ImportStatus.SUCCESS,
                            ),
                        ),
                    totalCount = 1,
                    successCount = 1,
                    unmatchedCount = 0,
                    existsCount = 0,
                    errorCount = 0,
                )

            importUseCase.result = Result.success(report)
            importUseCase.onProgressInvocation = { c, t, title ->
                notificationManager.showImportProgress(c, t, title)
            }

            manager.selectFile("csvContent".encodeToByteArray(), "bookmarks.csv", "csv", 1)
            manager.startImport()

            val state = manager.state.value
            assertEquals(BookmarkImportState.Status.COMPLETED, state.status)
            assertEquals(1, state.report?.successCount)
            assertEquals(1f, state.progress, 0.001f)
            assertNull(state.error)

            assertEquals(listOf(1, 1, 0, 0, 0), notificationManager.lastImportSuccessArgs)
        }

    @Test
    fun startImport_failure_notifiesError() =
        runTest {
            val manager = createManager()

            importUseCase.result = Result.failure(IllegalStateException("Drive failure"))

            manager.selectFile("csvContent".encodeToByteArray(), "bookmarks.csv", "csv", 1)
            manager.startImport()

            val state = manager.state.value
            assertEquals(BookmarkImportState.Status.ERROR, state.status)
            assertEquals("Drive failure", state.error)

            assertEquals("Drive failure", notificationManager.lastImportError)
        }

    @Test
    fun reset_clearsStateAndDismissesNotification() {
        val manager = createManager()

        manager.selectFile("csvContent".encodeToByteArray(), "bookmarks.csv", "csv", 1)
        manager.reset()

        assertEquals(BookmarkImportState.Status.IDLE, manager.state.value.status)
        assertNull(manager.state.value.fileName)
        assertTrue(notificationManager.importDismissed)
    }
}
