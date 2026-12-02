package com.pilldev.zenith.data.diagnostics

import com.pilldev.zenith.data.network.NetworkErrorExplainer
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.DiagnosticCategory
import com.pilldev.zenith.domain.model.DiagnosticItemResult
import com.pilldev.zenith.domain.model.PlaybackStatus
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import me.tatarka.inject.annotations.Inject

@AppScope
@Inject
public open class DiagnosticTimecodesProber(
    private val providerRegistry: ProviderRegistry? = null,
) {
    public suspend fun probeTimecodes(
        animeId: Int,
        results: MutableList<DiagnosticItemResult>,
    ) {
        val skipProviders = providerRegistry?.skipProviders().orEmpty()
        for (provider in skipProviders) {
            val start = kotlin.time.Clock.System
                .now()
                .toEpochMilliseconds()
            val providerName = provider.manifest.name
            val providerId = provider.manifest.id.value
            try {
                val skipTimes =
                    provider.getSkipTimes(
                        mediaRef =
                            MediaRef(
                                id = MediaId(animeId.toString()),
                                externalIds = mapOf(ProviderId("catalog") to animeId.toString()),
                            ),
                        episodeNumber = 1,
                        episodeLength = 1420.0,
                    )
                val latency = kotlin.time.Clock.System
                    .now()
                    .toEpochMilliseconds() - start
                val intervals = if (skipTimes is ProviderResult.Success) skipTimes.data else emptyList()
                val isSuccess = intervals.isNotEmpty()
                val opResult = intervals.firstOrNull { it.skipType == "op" }
                val edResult = intervals.firstOrNull { it.skipType == "ed" }
                val details = if (opResult != null || edResult != null) {
                    listOfNotNull(
                        opResult?.let { "OP: ${it.startTime.toInt()}с-${it.endTime.toInt()}с" },
                        edResult?.let { "ED: ${it.startTime.toInt()}с-${it.endTime.toInt()}с" },
                    ).joinToString(", ")
                } else if (isSuccess) {
                    "Таймкоды получены (${intervals.size})"
                } else {
                    "Таймкоды для серии отсутствуют"
                }

                results.add(
                    DiagnosticItemResult(
                        id = "${providerId}_api",
                        name = "$providerName API",
                        category = DiagnosticCategory.TIMECODES,
                        playbackStatus = if (isSuccess) PlaybackStatus.PLAYING else PlaybackStatus.FAILED_NOT_FOUND,
                        latencyMs = latency,
                        endpointOrUrl = provider.manifest.homepage ?: providerId,
                        details = details,
                    ),
                )
            } catch (e: Exception) {
                results.add(
                    DiagnosticItemResult(
                        id = "${providerId}_api",
                        name = "$providerName API",
                        category = DiagnosticCategory.TIMECODES,
                        playbackStatus = PlaybackStatus.FAILED_HTTP_ERROR,
                        latencyMs = kotlin.time.Clock.System
                            .now()
                            .toEpochMilliseconds() - start,
                        endpointOrUrl = provider.manifest.homepage ?: providerId,
                        details = "Ошибка получения таймкодов $providerName",
                        errorExplanation = NetworkErrorExplainer.explain(e),
                    ),
                )
            }
        }
    }
}
