package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.BookmarkImportState
import kotlinx.coroutines.flow.StateFlow

public interface BookmarkImportManager {
    public val state: StateFlow<BookmarkImportState>

    public fun selectFile(
        fileBytes: ByteArray,
        fileName: String,
        extension: String,
        totalCount: Int = 0,
        sourceName: String? = null,
    )

    public fun startImport()

    public fun reset()
}
