package com.pilldev.zenith.data.diagnostics

import com.pilldev.zenith.data.network.NetworkErrorExplainer
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.DiagnosticCategory
import com.pilldev.zenith.domain.model.DiagnosticItemResult
import com.pilldev.zenith.domain.model.PlaybackStatus
import com.pilldev.zenith.domain.model.ResolutionResult
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.domain.usecase.player.ResolveEpisodeUrlUseCase
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.ProviderId
import me.tatarka.inject.annotations.Inject

@AppScope
@Inject
open class DiagnosticSourcesProber(
    private val resolveEpisodeUrlUseCase: ResolveEpisodeUrlUseCase,
    private val headlessMediaProbeEngine: HeadlessMediaProbeEngine,
) {
    suspend fun probeSources(
        parserName: String,
        animeId: Int,
        fetchSources: suspend () -> List<VideoSource>,
        providerId: ProviderId,
        results: MutableList<DiagnosticItemResult>,
    ) {
        val start = kotlin.time.Clock.System
            .now()
            .toEpochMilliseconds()
        try {
            val sources = fetchSources()
            val fetchLatency = kotlin.time.Clock.System
                .now()
                .toEpochMilliseconds() - start
            if (sources.isEmpty()) {
                results.add(
                    DiagnosticItemResult(
                        id = "${parserName.lowercase()}_parser",
                        name = "$parserName Parser",
                        category = DiagnosticCategory.PARSER,
                        playbackStatus = PlaybackStatus.FAILED_NOT_FOUND,
                        latencyMs = fetchLatency,
                        endpointOrUrl = "api/parser/$parserName",
                        details = "Озвучки и релизы не найдены",
                    ),
                )
                return
            }

            val totalEpisodes = sources.maxOfOrNull { it.episodes.size } ?: 0
            results.add(
                DiagnosticItemResult(
                    id = "${parserName.lowercase()}_parser",
                    name = "$parserName Parser",
                    category = DiagnosticCategory.PARSER,
                    playbackStatus = PlaybackStatus.PLAYING,
                    latencyMs = fetchLatency,
                    endpointOrUrl = "api/parser/$parserName",
                    details = "Найдено озвучек: ${sources.size} (эпизодов: $totalEpisodes)",
                ),
            )

            val distinctTranslations = sources.distinctBy { it.translationName }.take(3)
            for (source in distinctTranslations) {
                val ep = source.episodes.firstOrNull() ?: continue
                val epStart = kotlin.time.Clock.System
                    .now()
                    .toEpochMilliseconds()
                val resolution = runCatching {
                    resolveEpisodeUrlUseCase(MediaId(animeId.toString()), ep.url, ep.number, source.providerId)
                }.getOrNull()

                if (resolution is ResolutionResult.Success) {
                    val probe = headlessMediaProbeEngine.probeStream(
                        resolution.url,
                        resolution.headers,
                        resolution.resolution ?: "auto",
                    )
                    results.add(
                        DiagnosticItemResult(
                            id = "${parserName.lowercase()}_${source.translationName}_ep${ep.number}",
                            name = parserName,
                            category = DiagnosticCategory.STREAM_RESOLVER,
                            translationName = source.translationName,
                            episodeNumber = ep.number,
                            playbackStatus = if (probe.isPlayable) PlaybackStatus.PLAYING else PlaybackStatus.FAILED_HTTP_ERROR,
                            latencyMs = probe.latencyMs,
                            endpointOrUrl = probe.url,
                            details = if (probe.isPlayable) "${probe.format} [${probe.resolution}], HTTP ${probe.httpStatus ?: 200}" else "Поток не отвечает",
                            errorExplanation = probe.errorExplanation,
                            httpStatus = probe.httpStatus,
                            headers = probe.headers,
                            requestHeaders = resolution.headers,
                            format = probe.format,
                            resolution = probe.resolution,
                        ),
                    )
                } else {
                    val errorMsg = (resolution as? ResolutionResult.Error)?.message ?: "Не удалось разрешить URL видеопотока"
                    results.add(
                        DiagnosticItemResult(
                            id = "${parserName.lowercase()}_${source.translationName}_ep${ep.number}_err",
                            name = parserName,
                            category = DiagnosticCategory.STREAM_RESOLVER,
                            translationName = source.translationName,
                            episodeNumber = ep.number,
                            playbackStatus = PlaybackStatus.FAILED_HTTP_ERROR,
                            latencyMs = kotlin.time.Clock.System
                                .now()
                                .toEpochMilliseconds() - epStart,
                            endpointOrUrl = ep.url,
                            details = "Сбой резолвера потока",
                            errorExplanation = errorMsg,
                        ),
                    )
                }
            }
        } catch (e: Exception) {
            results.add(
                DiagnosticItemResult(
                    id = "${parserName.lowercase()}_err",
                    name = "$parserName Parser",
                    category = DiagnosticCategory.PARSER,
                    playbackStatus = PlaybackStatus.FAILED_HTTP_ERROR,
                    latencyMs = kotlin.time.Clock.System
                        .now()
                        .toEpochMilliseconds() - start,
                    endpointOrUrl = "parser/$parserName",
                    details = "Ошибка выполнения парсера",
                    errorExplanation = NetworkErrorExplainer.explain(e),
                ),
            )
        }
    }
}
