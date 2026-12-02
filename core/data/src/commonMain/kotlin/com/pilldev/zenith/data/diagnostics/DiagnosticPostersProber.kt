package com.pilldev.zenith.data.diagnostics

import com.pilldev.zenith.data.network.NetworkErrorExplainer
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.di.BootstrapHttpClient
import com.pilldev.zenith.domain.model.DiagnosticCategory
import com.pilldev.zenith.domain.model.DiagnosticItemResult
import com.pilldev.zenith.domain.model.PlaybackStatus
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import io.ktor.client.request.head
import io.ktor.client.request.header
import io.ktor.http.HttpStatusCode
import me.tatarka.inject.annotations.Inject

@AppScope
@Inject
open class DiagnosticPostersProber(
    private val client: BootstrapHttpClient,
    private val providerRegistry: ProviderRegistry,
    private val playerSettingsRepository: PlayerSettingsRepository,
) {
    suspend fun probePosters(
        animeId: Int,
        titleEn: String,
        titleRu: String?,
        results: MutableList<DiagnosticItemResult>,
    ) {
        val selectedId = playerSettingsRepository.metadataProvider.value
        val catalog = selectedId.takeIf(String::isNotBlank)?.let { providerRegistry.getCatalogProvider(ProviderId(it)) }
        val catalogName = catalog?.manifest?.name ?: "Catalog"

        // 1. Catalog Poster
        probeSinglePoster(
            id = "poster_catalog",
            providerName = "$catalogName Poster",
            results = results,
            fetchUrl = {
                val details = catalog?.getDetails(MediaRef(MediaId(animeId.toString())))
                (details as? ProviderResult.Success)?.data?.posterUrl?.let { url ->
                    if (url.startsWith("//")) "https:$url" else url
                }
            },
        )
    }

    private suspend fun probeSinglePoster(
        id: String,
        providerName: String,
        results: MutableList<DiagnosticItemResult>,
        fetchUrl: suspend () -> String?,
    ) {
        val start = kotlin.time.Clock.System
            .now()
            .toEpochMilliseconds()
        try {
            val url = fetchUrl()
            if (url.isNullOrBlank()) {
                results.add(
                    DiagnosticItemResult(
                        id = id,
                        name = providerName,
                        category = DiagnosticCategory.POSTERS,
                        playbackStatus = PlaybackStatus.FAILED_NOT_FOUND,
                        latencyMs = kotlin.time.Clock.System
                            .now()
                            .toEpochMilliseconds() - start,
                        endpointOrUrl = "N/A",
                        details = "URL постера не найден",
                    ),
                )
                return
            }

            val headResponse = client.head(url) {
                header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
            }
            val latency = kotlin.time.Clock.System
                .now()
                .toEpochMilliseconds() - start
            val isOk = headResponse.status == HttpStatusCode.OK

            results.add(
                DiagnosticItemResult(
                    id = id,
                    name = providerName,
                    category = DiagnosticCategory.POSTERS,
                    playbackStatus = if (isOk) PlaybackStatus.PLAYING else PlaybackStatus.FAILED_HTTP_ERROR,
                    latencyMs = latency,
                    endpointOrUrl = url,
                    details = if (isOk) "Постер доступен (${latency}ms)" else "HTTP ${headResponse.status.value}",
                ),
            )
        } catch (e: Exception) {
            results.add(
                DiagnosticItemResult(
                    id = id,
                    name = providerName,
                    category = DiagnosticCategory.POSTERS,
                    playbackStatus = PlaybackStatus.FAILED_HTTP_ERROR,
                    latencyMs = kotlin.time.Clock.System
                        .now()
                        .toEpochMilliseconds() - start,
                    endpointOrUrl = "N/A",
                    details = "Ошибка подключения к CDN",
                    errorExplanation = NetworkErrorExplainer.explain(e),
                ),
            )
        }
    }
}
