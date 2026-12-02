package com.pilldev.zenith.domain.model

import com.pilldev.zenith.provider.model.UserMediaStatus
import kotlinx.serialization.Serializable

@Serializable
public data class BookmarkImportRecord(
    val index: Int,
    val title: String,
    val originalTitle: String? = null,
    val targetStatus: UserMediaStatus = UserMediaStatus.WATCHING,
    val resultStatus: ImportStatus,
    val matchedAnime: Anime? = null,
    val errorReason: String? = null,
) {
    @Serializable
    public enum class ImportStatus {
        SUCCESS,
        UNMATCHED,
        ALREADY_EXISTS,
        ERROR,
    }
}

@Serializable
public data class BookmarkImportReport(
    val sourceName: String,
    val records: List<BookmarkImportRecord>,
    val totalCount: Int,
    val successCount: Int,
    val unmatchedCount: Int,
    val existsCount: Int,
    val errorCount: Int,
)
