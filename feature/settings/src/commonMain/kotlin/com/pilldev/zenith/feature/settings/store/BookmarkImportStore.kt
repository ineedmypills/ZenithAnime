package com.pilldev.zenith.feature.settings.store

import com.arkivanov.mvikotlin.core.store.Store
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkImportRecord
import com.pilldev.zenith.provider.ImportProvider
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public interface BookmarkImportStore : Store<BookmarkImportStore.Intent, BookmarkImportStore.State, BookmarkImportStore.Label> {
    public enum class ResultFilter { SUCCESS, UNMATCHED, DUPLICATE, ERROR }

    public sealed interface Intent {
        public data class SelectProvider(
            val providerId: ProviderId,
        ) : Intent

        public data class SelectFile(
            val fileBytes: ByteArray,
            val fileName: String,
            val extension: String,
        ) : Intent {
            override fun equals(other: Any?): Boolean {
                if (this === other) return true
                if (other == null || this::class != other::class) return false
                other as SelectFile
                if (!fileBytes.contentEquals(other.fileBytes)) return false
                if (fileName != other.fileName) return false
                if (extension != other.extension) return false
                return true
            }

            override fun hashCode(): Int {
                var result = fileBytes.contentHashCode()
                result = 31 * result + fileName.hashCode()
                result = 31 * result + extension.hashCode()
                return result
            }
        }

        public data object StartImport : Intent

        public data object ResetState : Intent

        public data class SetFilter(
            val filter: ResultFilter?
        ) : Intent

        public data object StartManualMatch : Intent

        public data class SearchCatalog(
            val query: String
        ) : Intent

        public data class ResolveMatch(
            val record: BookmarkImportRecord,
            val matchedAnime: Anime,
        ) : Intent

        public data class SkipMatch(
            val record: BookmarkImportRecord
        ) : Intent

        public data object CloseManualMatch : Intent
    }

    public data class State(
        val fileBytes: ByteArray? = null,
        val fileName: String? = null,
        val fileExtension: String? = null,
        val sourceName: String? = null,
        val isImporting: Boolean = false,
        val progress: Float = 0f,
        val progressText: String = "",
        val records: ImmutableList<BookmarkImportRecord> = persistentListOf(),
        val successCount: Int = 0,
        val unmatchedCount: Int = 0,
        val existsCount: Int = 0,
        val errorCount: Int = 0,
        val totalCount: Int = 0,
        val activeFilter: ResultFilter? = null,
        val error: String? = null,
        val selectedProviderId: ProviderId? = null,
        val availableProviders: ImmutableList<ImportProvider> = persistentListOf(),
        // Manual matching wizard state
        val isManualMatching: Boolean = false,
        val currentMatchRecord: BookmarkImportRecord? = null,
        val currentMatchIndex: Int = 0,
        val totalUnmatchedCount: Int = 0,
        val searchQuery: String = "",
        val searchResults: ImmutableList<Anime> = persistentListOf(),
        val isSearching: Boolean = false,
    ) {
        val selectedProvider: ImportProvider?
            get() = availableProviders.find { it.manifest.id == selectedProviderId } ?: availableProviders.firstOrNull()

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other == null || this::class != other::class) return false
            other as State
            if (fileName != other.fileName) return false
            if (fileExtension != other.fileExtension) return false
            if (sourceName != other.sourceName) return false
            if (isImporting != other.isImporting) return false
            if (progress != other.progress) return false
            if (progressText != other.progressText) return false
            if (records != other.records) return false
            if (successCount != other.successCount) return false
            if (unmatchedCount != other.unmatchedCount) return false
            if (existsCount != other.existsCount) return false
            if (errorCount != other.errorCount) return false
            if (totalCount != other.totalCount) return false
            if (activeFilter != other.activeFilter) return false
            if (error != other.error) return false
            if (selectedProviderId != other.selectedProviderId) return false
            if (availableProviders != other.availableProviders) return false
            if (isManualMatching != other.isManualMatching) return false
            if (currentMatchRecord != other.currentMatchRecord) return false
            if (currentMatchIndex != other.currentMatchIndex) return false
            if (totalUnmatchedCount != other.totalUnmatchedCount) return false
            if (searchQuery != other.searchQuery) return false
            if (searchResults != other.searchResults) return false
            if (isSearching != other.isSearching) return false
            if (fileBytes != null) {
                if (other.fileBytes == null) return false
                if (!fileBytes.contentEquals(other.fileBytes)) return false
            } else if (other.fileBytes != null) {
                return false
            }
            return true
        }

        override fun hashCode(): Int {
            var result = fileBytes?.contentHashCode() ?: 0
            result = 31 * result + (fileName?.hashCode() ?: 0)
            result = 31 * result + (fileExtension?.hashCode() ?: 0)
            result = 31 * result + (sourceName?.hashCode() ?: 0)
            result = 31 * result + isImporting.hashCode()
            result = 31 * result + progress.hashCode()
            result = 31 * result + progressText.hashCode()
            result = 31 * result + records.hashCode()
            result = 31 * result + successCount
            result = 31 * result + unmatchedCount
            result = 31 * result + existsCount
            result = 31 * result + errorCount
            result = 31 * result + totalCount
            result = 31 * result + (activeFilter?.hashCode() ?: 0)
            result = 31 * result + (error?.hashCode() ?: 0)
            result = 31 * result + (selectedProviderId?.hashCode() ?: 0)
            result = 31 * result + availableProviders.hashCode()
            result = 31 * result + isManualMatching.hashCode()
            result = 31 * result + (currentMatchRecord?.hashCode() ?: 0)
            result = 31 * result + currentMatchIndex
            result = 31 * result + totalUnmatchedCount
            result = 31 * result + searchQuery.hashCode()
            result = 31 * result + searchResults.hashCode()
            result = 31 * result + isSearching.hashCode()
            return result
        }
    }

    public sealed interface Label
}
