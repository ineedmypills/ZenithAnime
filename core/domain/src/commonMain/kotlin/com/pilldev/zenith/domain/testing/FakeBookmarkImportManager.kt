package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.model.BookmarkImportReport
import com.pilldev.zenith.domain.model.BookmarkImportState
import com.pilldev.zenith.domain.repository.BookmarkImportManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

public class FakeBookmarkImportManager : BookmarkImportManager {
    private val _state = MutableStateFlow(BookmarkImportState())
    override val state: StateFlow<BookmarkImportState> = _state

    public var startImportCalled: Boolean = false
    public var resetCalled: Boolean = false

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

    public fun emitCompleted(report: BookmarkImportReport) {
        _state.value =
            _state.value.copy(
                status = BookmarkImportState.Status.COMPLETED,
                report = report,
            )
    }

    public fun emitError(message: String) {
        _state.value =
            _state.value.copy(
                status = BookmarkImportState.Status.ERROR,
                error = message,
            )
    }
}
