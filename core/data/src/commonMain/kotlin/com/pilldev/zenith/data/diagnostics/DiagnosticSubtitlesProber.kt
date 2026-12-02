package com.pilldev.zenith.data.diagnostics

import com.pilldev.zenith.data.network.NetworkErrorExplainer
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.DiagnosticCategory
import com.pilldev.zenith.domain.model.DiagnosticItemResult
import com.pilldev.zenith.domain.model.PlaybackStatus
import com.pilldev.zenith.domain.repository.SubtitleRepository
import me.tatarka.inject.annotations.Inject

@AppScope
@Inject
open class DiagnosticSubtitlesProber(
    private val subtitleRepository: SubtitleRepository? = null,
) {
    suspend fun probeSubtitles(
        titleEn: String,
        titleRu: String?,
        results: MutableList<DiagnosticItemResult>,
    ) {
        val start = kotlin.time.Clock.System
            .now()
            .toEpochMilliseconds()
        val repo = subtitleRepository
        if (repo == null) {
            results.add(
                DiagnosticItemResult(
                    id = "subtitles_api",
                    name = "Внешние субтитры",
                    category = DiagnosticCategory.SUBTITLES,
                    playbackStatus = PlaybackStatus.FAILED_NOT_FOUND,
                    latencyMs = 0L,
                    endpointOrUrl = "subtitles/provider",
                    details = "Репозиторий субтитров не подключен",
                ),
            )
            return
        }
        try {
            val query = titleEn.ifBlank { titleRu ?: "" }
            val subs = repo.searchSubtitles(query = query, languages = "ru,en", episodeNumber = 1)
            val latency = kotlin.time.Clock.System
                .now()
                .toEpochMilliseconds() - start
            val isSuccess = subs.isNotEmpty()
            val ruCount = subs.count { it.language.startsWith("ru", ignoreCase = true) }
            val enCount = subs.count { it.language.startsWith("en", ignoreCase = true) }
            val details =
                if (isSuccess) {
                    "Найдено субтитров: ${subs.size} (RU: $ruCount, EN: $enCount)"
                } else {
                    "Провайдер субтитров не настроен или субтитры не найдены"
                }
            results.add(
                DiagnosticItemResult(
                    id = "subtitles_api",
                    name = "External Subtitles",
                    category = DiagnosticCategory.SUBTITLES,
                    playbackStatus = PlaybackStatus.PLAYING,
                    latencyMs = latency,
                    endpointOrUrl = "subtitles/provider",
                    details = details,
                ),
            )
        } catch (e: Exception) {
            results.add(
                DiagnosticItemResult(
                    id = "subtitles_api",
                    name = "External Subtitles",
                    category = DiagnosticCategory.SUBTITLES,
                    playbackStatus = PlaybackStatus.FAILED_HTTP_ERROR,
                    latencyMs = kotlin.time.Clock.System
                        .now()
                        .toEpochMilliseconds() - start,
                    endpointOrUrl = "subtitles/provider",
                    details = "Сбой поиска субтитров",
                    errorExplanation = NetworkErrorExplainer.explain(e),
                ),
            )
        }
    }
}
