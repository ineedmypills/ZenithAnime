package com.pilldev.zenith.data.repository

import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.notification.AppNotificationManager
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.BookmarkImportState
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.BookmarkImportManager
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.domain.usecase.bookmark.ImportBookmarksUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import me.tatarka.inject.annotations.Inject

@AppScope
public class BookmarkImportManagerImpl
    @Inject
    constructor(
        private val importBookmarksUseCase: ImportBookmarksUseCase,
        private val providerRegistry: ProviderRegistry,
        private val importNotificationManager: AppNotificationManager,
        private val appDispatchers: AppDispatchers,
        private val applicationScope: CoroutineScope,
    ) : BookmarkImportManager {
        private val logger = Logger.withTag("BookmarkImportManager")
        private val _state = MutableStateFlow(BookmarkImportState())
        override val state: StateFlow<BookmarkImportState> = _state.asStateFlow()

        private val mutex = Mutex()

        override fun selectFile(
            fileBytes: ByteArray,
            fileName: String,
            extension: String,
            totalCount: Int,
            sourceName: String?,
        ) {
            val cleanExt = extension.removePrefix(".").trim()
            val provider = providerRegistry.findImportProvider(cleanExt)
            val detectedSource = sourceName ?: provider?.manifest?.name
            _state.update {
                it.copy(
                    status = BookmarkImportState.Status.IDLE,
                    fileBytes = fileBytes,
                    fileName = fileName,
                    fileExtension = cleanExt,
                    sourceName = detectedSource,
                    total = totalCount,
                    progress = 0f,
                    current = 0,
                    currentAnimeName = "",
                    report = null,
                    error = null,
                )
            }
        }

        override fun startImport() {
            val currentState = _state.value
            val fileBytes = currentState.fileBytes ?: return
            val fileExtension = currentState.fileExtension ?: return
            if (currentState.status == BookmarkImportState.Status.IMPORTING) return

            applicationScope.launch(appDispatchers.io) {
                mutex.withLock {
                    if (_state.value.status == BookmarkImportState.Status.IMPORTING) return@launch

                    _state.update {
                        it.copy(
                            status = BookmarkImportState.Status.IMPORTING,
                            progress = 0f,
                            current = 0,
                            currentAnimeName = "Подготовка к импорту…",
                            error = null,
                        )
                    }
                    importNotificationManager.showImportProgress(0, currentState.total, "Подготовка к импорту…")

                    val result =
                        importBookmarksUseCase.invoke(fileBytes, fileExtension) { current, total, name ->
                            val percentage = if (total > 0) current.toFloat() / total else 0f
                            _state.update {
                                it.copy(
                                    progress = percentage,
                                    current = current,
                                    total = total,
                                    currentAnimeName = name,
                                )
                            }
                            importNotificationManager.showImportProgress(current, total, name)
                        }

                    result
                        .onSuccess { report ->
                            logger.i { "Bookmark import finished successfully: ${report.successCount}/${report.totalCount}" }
                            _state.update {
                                it.copy(
                                    status = BookmarkImportState.Status.COMPLETED,
                                    progress = 1f,
                                    total = report.totalCount,
                                    sourceName = report.sourceName,
                                    report = report,
                                    error = null,
                                )
                            }
                            importNotificationManager.showImportSuccess(
                                total = report.totalCount,
                                success = report.successCount,
                                unmatched = report.unmatchedCount,
                                exists = report.existsCount,
                                error = report.errorCount,
                            )
                        }.onFailure { error ->
                            val errorMsg = error.localizedMessage ?: "Ошибка импорта"
                            logger.e(error) { "Bookmark import failed: $errorMsg" }
                            _state.update {
                                it.copy(
                                    status = BookmarkImportState.Status.ERROR,
                                    error = errorMsg,
                                )
                            }
                            importNotificationManager.showImportError(errorMsg)
                        }
                }
            }
        }

        override fun reset() {
            importNotificationManager.dismissImport()
            _state.value = BookmarkImportState()
        }
    }
