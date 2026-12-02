package com.pilldev.zenith.data.diagnostics

import com.pilldev.zenith.domain.model.DiagnosticCategory
import com.pilldev.zenith.domain.model.DiagnosticGroup
import com.pilldev.zenith.domain.model.DiagnosticItemResult
import com.pilldev.zenith.domain.model.DiagnosticSuiteProgress
import com.pilldev.zenith.domain.model.PlaybackStatus
import com.pilldev.zenith.domain.repository.DiagnosticSuiteRunner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

public class NoOpDiagnosticSuiteRunner : DiagnosticSuiteRunner {
    override fun runDiagnostics(
        targetGroup: DiagnosticGroup,
        animeId: Int,
        animeTitleEn: String,
        animeTitleRu: String,
    ): Flow<DiagnosticSuiteProgress> = emptyFlow()

    override suspend fun probeSpecificEpisode(
        animeId: Int,
        sourceName: String,
        translationName: String?,
        episodeNumber: Int,
        customUrl: String?,
    ): DiagnosticItemResult =
        DiagnosticItemResult(
            id = "noop",
            name = "NoOp",
            category = DiagnosticCategory.METADATA_API,
            playbackStatus = PlaybackStatus.FAILED_NOT_FOUND,
            latencyMs = 0,
            endpointOrUrl = "",
            details = "Disabled in release build",
        )
}
