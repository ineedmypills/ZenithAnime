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
import com.pilldev.zenith.provider.model.ProviderResult
import me.tatarka.inject.annotations.Inject

@AppScope
@Inject
public open class DiagnosticTorrentsProber(
    private val playerSettingsRepository: PlayerSettingsRepository? = null,
    private val providerRegistry: ProviderRegistry? = null,
) {
    public suspend fun probeTorrents(
        titleEn: String,
        titleRu: String?,
        results: MutableList<DiagnosticItemResult>,
    ) {
        val torrentProviders = providerRegistry?.torrentProviders().orEmpty()
        for (tracker in torrentProviders) {
            val start = kotlin.time.Clock.System
                .now()
                .toEpochMilliseconds()
            val trackerName = tracker.manifest.name
            val trackerId = tracker.manifest.id.value
            try {
                val res =
                    tracker.search(
                        MediaRef(
                            id = MediaId(titleEn),
                            title = titleEn,
                            alternateTitles = listOfNotNull(titleRu),
                        ),
                    )
                val latency = kotlin.time.Clock.System
                    .now()
                    .toEpochMilliseconds() - start
                val count = if (res is ProviderResult.Success) res.data.size else 0
                val isSuccess = count > 0

                results.add(
                    DiagnosticItemResult(
                        id = "${trackerId}_tracker",
                        name = "$trackerName Tracker",
                        category = DiagnosticCategory.TORRENT,
                        playbackStatus = if (isSuccess) PlaybackStatus.PLAYING else PlaybackStatus.FAILED_NOT_FOUND,
                        latencyMs = latency,
                        endpointOrUrl = tracker.manifest.homepage ?: trackerId,
                        details = if (isSuccess) "Найдено раздач: $count" else "Раздачи не найдены в поиске",
                    ),
                )
            } catch (e: Exception) {
                results.add(
                    DiagnosticItemResult(
                        id = "${trackerId}_tracker",
                        name = "$trackerName Tracker",
                        category = DiagnosticCategory.TORRENT,
                        playbackStatus = PlaybackStatus.FAILED_HTTP_ERROR,
                        latencyMs = kotlin.time.Clock.System
                            .now()
                            .toEpochMilliseconds() - start,
                        endpointOrUrl = tracker.manifest.homepage ?: trackerId,
                        details = "Ошибка поиска на $trackerName",
                        errorExplanation = NetworkErrorExplainer.explain(e),
                    ),
                )
            }
        }
    }
}
