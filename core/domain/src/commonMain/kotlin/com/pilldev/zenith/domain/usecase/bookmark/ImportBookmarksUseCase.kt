package com.pilldev.zenith.domain.usecase.bookmark

import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkImportRecord
import com.pilldev.zenith.domain.model.BookmarkImportReport
import com.pilldev.zenith.domain.model.toBookmarkStatusKey
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.BookmarkRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.provider.RawImportEntry
import com.pilldev.zenith.provider.model.ProviderResult
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject

@Inject
public open class ImportBookmarksUseCase(
    private val providerRegistry: ProviderRegistry,
    private val animeRepository: AnimeRepository,
    private val bookmarkRepository: BookmarkRepository,
    private val appDispatchers: AppDispatchers,
) {
    private val ranker: BookmarkCandidateRanker = BookmarkCandidateRanker()

    public companion object {
        private const val MAX_CONCURRENT_SEARCHES = 4
        private val LEADING_PREFIX_REGEX =
            Regex("""^(?:Моя|Мой|Моё|Этот|Эта|Это|О\s+моём|О\s+моей|В\s+поисках|История\s+о)\s+""", RegexOption.IGNORE_CASE)
    }

    public open suspend operator fun invoke(
        fileBytes: ByteArray,
        fileExtension: String,
        onProgress: suspend (current: Int, total: Int, name: String) -> Unit,
    ): Result<BookmarkImportReport> =
        withContext(appDispatchers.io) {
            runCatching {
                val cleanExt = fileExtension.removePrefix(".").trim()
                val provider = providerRegistry.findImportProvider(cleanExt)
                    ?: throw IllegalArgumentException("Не найден плагин импорта для формата .$cleanExt")

                val parseResult = provider.parseBackup(fileBytes)
                val batch = when (parseResult) {
                    is ProviderResult.Success -> parseResult.data
                    is ProviderResult.Failure -> throw IllegalStateException(parseResult.message)
                }

                val entries = batch.entries
                val total = entries.size
                if (total == 0) {
                    return@runCatching BookmarkImportReport(
                        sourceName = batch.sourceName,
                        records = emptyList(),
                        totalCount = 0,
                        successCount = 0,
                        unmatchedCount = 0,
                        existsCount = 0,
                        errorCount = 0,
                    )
                }

                val initialBookmarks = bookmarkRepository.getBookmarks()
                val initialBookmarkIds = initialBookmarks.map { it.anime.id }.toSet()
                val initialOriginalNames = initialBookmarks.map { ranker.normalize(it.anime.name) }.toSet()
                val initialRussianNames = initialBookmarks.mapNotNull { it.anime.russian?.let(ranker::normalize) }.toSet()

                val sessionImportedIds = mutableSetOf<Int>()
                val stateMutex = Mutex()
                val searchSemaphore = Semaphore(permits = MAX_CONCURRENT_SEARCHES)
                var completedCounter = 0

                val records =
                    entries
                        .mapIndexed { index, entry ->
                            async {
                                processEntry(
                                    index = index + 1,
                                    entry = entry,
                                    total = total,
                                    initialBookmarkIds = initialBookmarkIds,
                                    initialOriginalNames = initialOriginalNames,
                                    initialRussianNames = initialRussianNames,
                                    sessionImportedIds = sessionImportedIds,
                                    stateMutex = stateMutex,
                                    searchSemaphore = searchSemaphore,
                                    onProgressCompleted = { name ->
                                        val current = stateMutex.withLock {
                                            ++completedCounter
                                        }
                                        onProgress(current, total, name)
                                    },
                                )
                            }
                        }.awaitAll()

                val successCount = records.count { it.resultStatus == BookmarkImportRecord.ImportStatus.SUCCESS }
                val unmatchedCount = records.count { it.resultStatus == BookmarkImportRecord.ImportStatus.UNMATCHED }
                val existsCount = records.count { it.resultStatus == BookmarkImportRecord.ImportStatus.ALREADY_EXISTS }
                val errorCount = records.count { it.resultStatus == BookmarkImportRecord.ImportStatus.ERROR }

                BookmarkImportReport(
                    sourceName = batch.sourceName,
                    records = records,
                    totalCount = total,
                    successCount = successCount,
                    unmatchedCount = unmatchedCount,
                    existsCount = existsCount,
                    errorCount = errorCount,
                )
            }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
        }

    private suspend fun processEntry(
        index: Int,
        entry: RawImportEntry,
        total: Int,
        initialBookmarkIds: Set<Int>,
        initialOriginalNames: Set<String>,
        initialRussianNames: Set<String>,
        sessionImportedIds: MutableSet<Int>,
        stateMutex: Mutex,
        searchSemaphore: Semaphore,
        onProgressCompleted: suspend (name: String) -> Unit,
    ): BookmarkImportRecord {
        if (entry.title.isBlank() && entry.originalTitle.isNullOrBlank()) {
            onProgressCompleted(entry.title)
            return BookmarkImportRecord(
                index = index,
                title = entry.title,
                originalTitle = entry.originalTitle,
                targetStatus = entry.targetStatus,
                resultStatus = BookmarkImportRecord.ImportStatus.ERROR,
                errorReason = "Пустое название тайтла",
            )
        }

        val normTitle = ranker.normalize(entry.title)
        val normOrig = entry.originalTitle?.let { ranker.normalize(it) }.orEmpty()

        if (
            (normOrig.isNotEmpty() && initialOriginalNames.contains(normOrig)) ||
            (normTitle.isNotEmpty() && initialRussianNames.contains(normTitle))
        ) {
            onProgressCompleted(entry.title)
            return BookmarkImportRecord(
                index = index,
                title = entry.title,
                originalTitle = entry.originalTitle,
                targetStatus = entry.targetStatus,
                resultStatus = BookmarkImportRecord.ImportStatus.ALREADY_EXISTS,
            )
        }

        val targetNames =
            buildList {
                if (entry.title.isNotBlank()) add(entry.title)
                entry.originalTitle?.takeIf { it.isNotBlank() }?.let { add(it) }
            }.distinct()

        val targetSeason = targetNames.firstNotNullOfOrNull { ranker.extractSeasonNumber(it) }
        val normTargetNames = targetNames.map { ranker.normalize(it) }.filter { it.isNotEmpty() }

        val candidates =
            searchCandidates(entry.originalTitle.orEmpty(), entry.title, searchSemaphore, normTargetNames)

        val resultRecord =
            stateMutex.withLock {
                val matchedAnime = ranker.pickBestCandidate(candidates, targetNames, targetSeason, sessionImportedIds)
                if (matchedAnime != null) {
                    if (initialBookmarkIds.contains(matchedAnime.id)) {
                        BookmarkImportRecord(
                            index = index,
                            title = entry.title,
                            originalTitle = entry.originalTitle,
                            targetStatus = entry.targetStatus,
                            resultStatus = BookmarkImportRecord.ImportStatus.ALREADY_EXISTS,
                            matchedAnime = matchedAnime,
                        )
                    } else {
                        sessionImportedIds.add(matchedAnime.id)
                        try {
                            bookmarkRepository.updateBookmark(matchedAnime, entry.targetStatus.toBookmarkStatusKey())
                            BookmarkImportRecord(
                                index = index,
                                title = entry.title,
                                originalTitle = entry.originalTitle,
                                targetStatus = entry.targetStatus,
                                resultStatus = BookmarkImportRecord.ImportStatus.SUCCESS,
                                matchedAnime = matchedAnime,
                            )
                        } catch (e: Throwable) {
                            if (e is kotlinx.coroutines.CancellationException) throw e
                            BookmarkImportRecord(
                                index = index,
                                title = entry.title,
                                originalTitle = entry.originalTitle,
                                targetStatus = entry.targetStatus,
                                resultStatus = BookmarkImportRecord.ImportStatus.ERROR,
                                errorReason = e.message ?: "Ошибка сохранения закладки",
                            )
                        }
                    }
                } else {
                    BookmarkImportRecord(
                        index = index,
                        title = entry.title,
                        originalTitle = entry.originalTitle,
                        targetStatus = entry.targetStatus,
                        resultStatus = BookmarkImportRecord.ImportStatus.UNMATCHED,
                    )
                }
            }

        onProgressCompleted(entry.title)
        return resultRecord
    }

    private suspend fun searchCandidates(
        originalName: String,
        russianName: String,
        semaphore: Semaphore,
        normTargetNames: List<String>,
    ): List<Anime> {
        val queries =
            buildList {
                if (russianName.isNotBlank()) {
                    add(russianName)
                    val stripped = LEADING_PREFIX_REGEX.replace(russianName, "").trim()
                    if (stripped.length >= 4 && stripped != russianName) {
                        add(stripped)
                    }
                }
                if (originalName.isNotBlank()) {
                    add(originalName)
                }
            }.distinct()

        val allCandidates = mutableListOf<Anime>()
        val seenIds = mutableSetOf<Int>()

        for (query in queries) {
            val results =
                semaphore.withPermit {
                    runCatching {
                        animeRepository.searchAnimes(query, limit = 10)
                    }.getOrDefault(emptyList())
                }

            for (candidate in results) {
                if (seenIds.add(candidate.id)) {
                    allCandidates.add(candidate)
                }
            }

            val hasExactMatch =
                allCandidates.any { cand ->
                    val candOrig = ranker.normalize(cand.name)
                    val candRus = cand.russian?.let(ranker::normalize) ?: ""
                    normTargetNames.any { it.isNotEmpty() && (it == candOrig || it == candRus) }
                }
            if (hasExactMatch) {
                break
            }
        }

        return allCandidates
    }
}
