package com.pilldev.zenith.data.diagnostics

import com.pilldev.zenith.data.network.NetworkErrorExplainer
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.DiagnosticCategory
import com.pilldev.zenith.domain.model.DiagnosticItemResult
import com.pilldev.zenith.domain.model.PlaybackStatus
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import me.tatarka.inject.annotations.Inject

@AppScope
@Inject
open class DiagnosticMetadataProber(
    private val providerRegistry: ProviderRegistry,
    private val playerSettingsRepository: PlayerSettingsRepository,
) {
    suspend fun probeMetadata(
        animeId: Int,
        titleEn: String,
        titleRu: String?,
        results: MutableList<DiagnosticItemResult>,
    ) {
        val selectedId = playerSettingsRepository.metadataProvider.value
        val catalog = selectedId.takeIf(String::isNotBlank)?.let { providerRegistry.getCatalogProvider(ProviderId(it)) }
        val catalogName = catalog?.manifest?.name ?: "Каталог"

        // 1. Catalog Search
        val searchStart = kotlin.time.Clock.System
            .now()
            .toEpochMilliseconds()
        try {
            if (catalog != null) {
                val searchResult = catalog.search(titleEn, 1, 1)
                val searchLatency = kotlin.time.Clock.System
                    .now()
                    .toEpochMilliseconds() - searchStart
                if (searchResult is ProviderResult.Success && searchResult.data.items.isNotEmpty()) {
                    val item = searchResult.data.items.first()
                    results.add(
                        DiagnosticItemResult(
                            id = "catalog_search",
                            name = "$catalogName Search",
                            category = DiagnosticCategory.METADATA_API,
                            playbackStatus = PlaybackStatus.PLAYING,
                            latencyMs = searchLatency,
                            endpointOrUrl = catalog.manifest.id.value,
                            details = "Найдено: ${item.title} (эпизодов: ${item.totalEpisodes ?: 0})",
                        ),
                    )
                } else {
                    results.add(
                        DiagnosticItemResult(
                            id = "catalog_search",
                            name = "$catalogName Search",
                            category = DiagnosticCategory.METADATA_API,
                            playbackStatus = PlaybackStatus.FAILED_NOT_FOUND,
                            latencyMs = searchLatency,
                            endpointOrUrl = catalog.manifest.id.value,
                            details = "Тайтл не найден в поиске",
                        ),
                    )
                }
            } else {
                results.add(
                    DiagnosticItemResult(
                        id = "catalog_search",
                        name = "Каталог не установлен",
                        category = DiagnosticCategory.METADATA_API,
                        playbackStatus = PlaybackStatus.FAILED_NOT_FOUND,
                        latencyMs = 0,
                        endpointOrUrl = "none",
                        details = "Нет активного каталога",
                    ),
                )
            }
        } catch (e: Exception) {
            results.add(
                DiagnosticItemResult(
                    id = "catalog_search",
                    name = "$catalogName Search",
                    category = DiagnosticCategory.METADATA_API,
                    playbackStatus = PlaybackStatus.FAILED_HTTP_ERROR,
                    latencyMs = kotlin.time.Clock.System
                        .now()
                        .toEpochMilliseconds() - searchStart,
                    endpointOrUrl = catalog?.manifest?.id?.value ?: "none",
                    details = "Сбой поиска в каталоге",
                    errorExplanation = NetworkErrorExplainer.explain(e),
                ),
            )
        }

        // 2. Catalog Details
        val detailsStart = kotlin.time.Clock.System
            .now()
            .toEpochMilliseconds()
        try {
            if (catalog != null) {
                val detailsResult = catalog.getDetails(MediaRef(MediaId(animeId.toString())))
                val detailsLatency = kotlin.time.Clock.System
                    .now()
                    .toEpochMilliseconds() - detailsStart
                if (detailsResult is ProviderResult.Success) {
                    val data = detailsResult.data
                    results.add(
                        DiagnosticItemResult(
                            id = "catalog_details",
                            name = "$catalogName Details",
                            category = DiagnosticCategory.METADATA_API,
                            playbackStatus = PlaybackStatus.PLAYING,
                            latencyMs = detailsLatency,
                            endpointOrUrl = catalog.manifest.id.value,
                            details = "Данные получены (рейтинг: ${data.score ?: "N/A"}, статус: ${data.status ?: "N/A"})",
                        ),
                    )
                } else {
                    results.add(
                        DiagnosticItemResult(
                            id = "catalog_details",
                            name = "$catalogName Details",
                            category = DiagnosticCategory.METADATA_API,
                            playbackStatus = PlaybackStatus.FAILED_NOT_FOUND,
                            latencyMs = detailsLatency,
                            endpointOrUrl = catalog.manifest.id.value,
                            details = "Детали тайтла не найдены",
                        ),
                    )
                }
            }
        } catch (e: Exception) {
            results.add(
                DiagnosticItemResult(
                    id = "catalog_details",
                    name = "$catalogName Details",
                    category = DiagnosticCategory.METADATA_API,
                    playbackStatus = PlaybackStatus.FAILED_HTTP_ERROR,
                    latencyMs = kotlin.time.Clock.System
                        .now()
                        .toEpochMilliseconds() - detailsStart,
                    endpointOrUrl = catalog?.manifest?.id?.value ?: "none",
                    details = "Сбой получения деталей в каталоге",
                    errorExplanation = NetworkErrorExplainer.explain(e),
                ),
            )
        }
    }
}
