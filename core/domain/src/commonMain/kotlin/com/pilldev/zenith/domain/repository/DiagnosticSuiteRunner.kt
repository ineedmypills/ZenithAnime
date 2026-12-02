package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.DiagnosticGroup
import com.pilldev.zenith.domain.model.DiagnosticItemResult
import com.pilldev.zenith.domain.model.DiagnosticSuiteProgress
import kotlinx.coroutines.flow.Flow

public interface DiagnosticSuiteRunner {
    public fun runDiagnostics(
        targetGroup: DiagnosticGroup = DiagnosticGroup.ALL,
        animeId: Int = 54856,
        animeTitleEn: String = "Horimiya: Piece",
        animeTitleRu: String = "Хоримия: Кусочек",
    ): Flow<DiagnosticSuiteProgress>

    public fun runFullDiagnostics(
        animeId: Int = 54856,
        animeTitleEn: String = "Horimiya: Piece",
        animeTitleRu: String = "Хоримия: Кусочек",
    ): Flow<DiagnosticSuiteProgress> =
        runDiagnostics(
            targetGroup = DiagnosticGroup.ALL,
            animeId = animeId,
            animeTitleEn = animeTitleEn,
            animeTitleRu = animeTitleRu,
        )

    public suspend fun probeSpecificEpisode(
        animeId: Int,
        sourceName: String,
        translationName: String?,
        episodeNumber: Int,
        customUrl: String? = null,
    ): DiagnosticItemResult
}
