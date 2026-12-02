package com.pilldev.zenith.domain.usecase.bookmark

import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkImportRecord
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import com.pilldev.zenith.domain.testing.FakeBookmarkRepository
import com.pilldev.zenith.domain.testing.FakeProviderRegistry
import com.pilldev.zenith.provider.ImportBatch
import com.pilldev.zenith.provider.ImportProvider
import com.pilldev.zenith.provider.RawImportEntry
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.UserMediaStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportBookmarksUseCaseTest {
    private val fakeRegistry = FakeProviderRegistry()
    private val fakeAnimeRepo = FakeAnimeRepository(emptyList())
    private val fakeBookmarkRepo = FakeBookmarkRepository()

    private val testDispatchers = object : AppDispatchers {
        override val main: CoroutineDispatcher = Dispatchers.Unconfined
        override val default: CoroutineDispatcher = Dispatchers.Unconfined
        override val io: CoroutineDispatcher = Dispatchers.Unconfined
        override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
    }

    private val useCase = ImportBookmarksUseCase(
        providerRegistry = fakeRegistry,
        animeRepository = fakeAnimeRepo,
        bookmarkRepository = fakeBookmarkRepo,
        appDispatchers = testDispatchers,
    )

    private class TestImportProvider(
        override val supportedExtensions: List<String> = listOf("csv"),
        var result: ProviderResult<ImportBatch> = ProviderResult.Success(ImportBatch("MockSource", emptyList())),
    ) : ImportProvider {
        override val manifest: PluginManifest = PluginManifest(
            id = com.pilldev.zenith.provider.model
                .ProviderId("mock-import"),
            name = "Mock Import",
            version = "1.0.0",
            capabilities = setOf(ProviderCapability.IMPORT),
        )

        override suspend fun parseBackup(data: ByteArray): ProviderResult<ImportBatch> = result

        override suspend fun dispose() {}
    }

    @Test
    fun invoke_noMatchingProvider_returnsFailure() =
        runTest {
            val result = useCase.invoke("data".encodeToByteArray(), "json") { _, _, _ -> }
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull()?.message?.contains("json") == true)
        }

    @Test
    fun invoke_emptyBatch_returnsZeroCountReport() =
        runTest {
            val provider = TestImportProvider(
                supportedExtensions = listOf("csv"),
                result = ProviderResult.Success(ImportBatch("MockSource", emptyList())),
            )
            fakeRegistry.register(provider)

            val result = useCase.invoke("data".encodeToByteArray(), "csv") { _, _, _ -> }
            assertTrue(result.isSuccess)
            val report = result.getOrThrow()
            assertEquals("MockSource", report.sourceName)
            assertEquals(0, report.totalCount)
            assertEquals(0, report.successCount)
            assertTrue(report.records.isEmpty())
        }

    @Test
    fun invoke_successfulMatch_addsBookmarkAndReturnsSuccess() =
        runTest {
            val entry = RawImportEntry(
                title = "Семья шпиона",
                originalTitle = "Spy x Family",
                targetStatus = UserMediaStatus.WATCHING,
            )
            val provider = TestImportProvider(
                supportedExtensions = listOf("csv"),
                result = ProviderResult.Success(ImportBatch("MockSource", listOf(entry))),
            )
            fakeRegistry.register(provider)

            val spyAnime = Anime(id = 50265, name = "Spy x Family", russian = "Семья шпиона")
            fakeAnimeRepo.searchResults = listOf(spyAnime)

            val result = useCase.invoke("data".encodeToByteArray(), "csv") { _, _, _ -> }
            assertTrue(result.isSuccess)
            val report = result.getOrThrow()
            assertEquals(1, report.totalCount)
            assertEquals(1, report.successCount)
            assertEquals(0, report.unmatchedCount)

            val record = report.records.first()
            assertEquals(BookmarkImportRecord.ImportStatus.SUCCESS, record.resultStatus)
            assertEquals(spyAnime.id, record.matchedAnime?.id)

            val bookmarks = fakeBookmarkRepo.getBookmarks()
            assertEquals(1, bookmarks.size)
            assertEquals(spyAnime.id, bookmarks.first().anime.id)
        }

    @Test
    fun invoke_alreadyInBookmarks_marksAlreadyExists() =
        runTest {
            val spyAnime = Anime(id = 50265, name = "Spy x Family", russian = "Семья шпиона")
            fakeBookmarkRepo.updateBookmark(spyAnime, "watching")

            val entry = RawImportEntry(
                title = "Семья шпиона",
                originalTitle = "Spy x Family",
                targetStatus = UserMediaStatus.WATCHING,
            )
            val provider = TestImportProvider(
                supportedExtensions = listOf("csv"),
                result = ProviderResult.Success(ImportBatch("MockSource", listOf(entry))),
            )
            fakeRegistry.register(provider)
            fakeAnimeRepo.searchResults = listOf(spyAnime)

            val result = useCase.invoke("data".encodeToByteArray(), "csv") { _, _, _ -> }
            assertTrue(result.isSuccess)
            val report = result.getOrThrow()
            assertEquals(1, report.existsCount)
            assertEquals(0, report.successCount)
            assertEquals(BookmarkImportRecord.ImportStatus.ALREADY_EXISTS, report.records.first().resultStatus)
        }

    @Test
    fun invoke_unmatchedCandidate_marksUnmatched() =
        runTest {
            val entry = RawImportEntry(
                title = "Неизвестный тайтл 123",
                targetStatus = UserMediaStatus.COMPLETED,
            )
            val provider = TestImportProvider(
                supportedExtensions = listOf("csv"),
                result = ProviderResult.Success(ImportBatch("MockSource", listOf(entry))),
            )
            fakeRegistry.register(provider)
            fakeAnimeRepo.searchResults = emptyList()

            val result = useCase.invoke("data".encodeToByteArray(), "csv") { _, _, _ -> }
            assertTrue(result.isSuccess)
            val report = result.getOrThrow()
            assertEquals(1, report.unmatchedCount)
            assertEquals(BookmarkImportRecord.ImportStatus.UNMATCHED, report.records.first().resultStatus)
        }

    @Test
    fun invoke_blankTitles_marksError() =
        runTest {
            val entry = RawImportEntry(
                title = "   ",
                originalTitle = "",
                targetStatus = UserMediaStatus.DROPPED,
            )
            val provider = TestImportProvider(
                supportedExtensions = listOf("csv"),
                result = ProviderResult.Success(ImportBatch("MockSource", listOf(entry))),
            )
            fakeRegistry.register(provider)

            val result = useCase.invoke("data".encodeToByteArray(), "csv") { _, _, _ -> }
            assertTrue(result.isSuccess)
            val report = result.getOrThrow()
            assertEquals(1, report.errorCount)
            assertEquals(BookmarkImportRecord.ImportStatus.ERROR, report.records.first().resultStatus)
        }

    @Test
    fun invoke_unrelatedCandidateFromSearch_marksUnmatched() =
        runTest {
            val entry = RawImportEntry(
                title = "Магическая битва",
                targetStatus = UserMediaStatus.WATCHING,
            )
            val provider = TestImportProvider(
                supportedExtensions = listOf("csv"),
                result = ProviderResult.Success(ImportBatch("MockSource", listOf(entry))),
            )
            fakeRegistry.register(provider)
            // Search returned an unrelated anime
            fakeAnimeRepo.searchResults = listOf(Anime(id = 999, name = "Naruto", russian = "Наруто"))

            val result = useCase.invoke("data".encodeToByteArray(), "csv") { _, _, _ -> }
            assertTrue(result.isSuccess)
            val report = result.getOrThrow()
            assertEquals(1, report.unmatchedCount)
            assertEquals(0, report.successCount)
            assertEquals(BookmarkImportRecord.ImportStatus.UNMATCHED, report.records.first().resultStatus)
        }
}
