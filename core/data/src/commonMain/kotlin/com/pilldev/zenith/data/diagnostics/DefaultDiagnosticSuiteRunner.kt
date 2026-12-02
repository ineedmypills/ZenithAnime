package com.pilldev.zenith.data.diagnostics

import com.pilldev.zenith.data.network.NetworkErrorExplainer
import com.pilldev.zenith.data.repository.toVideoSource
import com.pilldev.zenith.domain.model.DiagnosticCategory
import com.pilldev.zenith.domain.model.DiagnosticItemResult
import com.pilldev.zenith.domain.model.DiagnosticSuiteProgress
import com.pilldev.zenith.domain.model.DiagnosticSuiteReport
import com.pilldev.zenith.domain.model.PlaybackStatus
import com.pilldev.zenith.domain.model.ResolutionResult
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.DiagnosticSuiteRunner
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.domain.usecase.player.ResolveEpisodeUrlUseCase
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import me.tatarka.inject.annotations.Inject

@Inject
open class DefaultDiagnosticSuiteRunner(
    private val metadataProber: DiagnosticMetadataProber,
    private val postersProber: DiagnosticPostersProber,
    private val timecodesProber: DiagnosticTimecodesProber,
    private val subtitlesProber: DiagnosticSubtitlesProber,
    private val torrentsProber: DiagnosticTorrentsProber,
    private val sourcesProber: DiagnosticSourcesProber,
    private val resolveEpisodeUrlUseCase: ResolveEpisodeUrlUseCase,
    private val headlessMediaProbeEngine: HeadlessMediaProbeEngine,
    private val playerProber: DiagnosticPlayerProber,
    private val appDispatchers: AppDispatchers,
    private val providerRegistry: ProviderRegistry? = null,
    private val providersProber: DiagnosticProvidersProber? = null,
    private val platformInfoProvider: com.pilldev.zenith.domain.model.PlatformInfoProvider? = null,
) : DiagnosticSuiteRunner {
    override fun runDiagnostics(
        targetGroup: com.pilldev.zenith.domain.model.DiagnosticGroup,
        animeId: Int,
        animeTitleEn: String,
        animeTitleRu: String,
    ): Flow<DiagnosticSuiteProgress> =
        flow {
            val results = mutableListOf<DiagnosticItemResult>()
            val resultsMutex = Mutex()
            val categoriesToRun = targetGroup.categories

            emit(DiagnosticSuiteProgress.Running("Запуск диагностики [${targetGroup.displayName}]...", 0, 10, emptyList()))

            coroutineScope {
                val tasks = mutableListOf<kotlinx.coroutines.Deferred<Any>>()

                if (categoriesToRun.contains(DiagnosticCategory.METADATA_API)) {
                    tasks.add(
                        async {
                            val batch = mutableListOf<DiagnosticItemResult>()
                            metadataProber.probeMetadata(animeId, animeTitleEn, animeTitleRu, batch)
                            resultsMutex.withLock { results.addAll(batch) }
                        },
                    )
                }

                if (categoriesToRun.contains(DiagnosticCategory.POSTERS)) {
                    tasks.add(
                        async {
                            val batch = mutableListOf<DiagnosticItemResult>()
                            postersProber.probePosters(animeId, animeTitleEn, animeTitleRu, batch)
                            resultsMutex.withLock { results.addAll(batch) }
                        },
                    )
                }

                if (categoriesToRun.contains(DiagnosticCategory.TIMECODES)) {
                    tasks.add(
                        async {
                            val batch = mutableListOf<DiagnosticItemResult>()
                            timecodesProber.probeTimecodes(animeId, batch)
                            resultsMutex.withLock { results.addAll(batch) }
                        },
                    )
                }

                if (categoriesToRun.contains(DiagnosticCategory.SUBTITLES)) {
                    tasks.add(
                        async {
                            val batch = mutableListOf<DiagnosticItemResult>()
                            subtitlesProber.probeSubtitles(animeTitleEn, animeTitleRu, batch)
                            resultsMutex.withLock { results.addAll(batch) }
                        },
                    )
                }

                if (categoriesToRun.contains(DiagnosticCategory.TORRENT)) {
                    tasks.add(
                        async {
                            val batch = mutableListOf<DiagnosticItemResult>()
                            torrentsProber.probeTorrents(animeTitleEn, animeTitleRu, batch)
                            resultsMutex.withLock { results.addAll(batch) }
                        },
                    )
                }

                if (categoriesToRun.contains(DiagnosticCategory.PARSER) || categoriesToRun.contains(DiagnosticCategory.STREAM_RESOLVER) || categoriesToRun.contains(DiagnosticCategory.MEDIA_SOURCES)) {
                    val mediaProviders = providerRegistry?.mediaSourceProviders() ?: emptyList()
                    for (provider in mediaProviders) {
                        tasks.add(
                            async {
                                val batch = mutableListOf<DiagnosticItemResult>()
                                sourcesProber.probeSources(
                                    provider.manifest.name,
                                    animeId,
                                    {
                                        provider
                                            .getSources(
                                                MediaRef(
                                                    id = MediaId(animeId.toString()),
                                                    title = animeTitleEn,
                                                    alternateTitles = listOfNotNull(animeTitleRu),
                                                ),
                                            ).getOrNull()
                                            .orEmpty()
                                            .map { it.toVideoSource(provider.manifest.id) }
                                    },
                                    provider.manifest.id,
                                    batch,
                                )
                                resultsMutex.withLock { results.addAll(batch) }
                            },
                        )
                    }
                }

                if (categoriesToRun.contains(DiagnosticCategory.PLAYER_ENGINE) || categoriesToRun.contains(DiagnosticCategory.SHADERS)) {
                    tasks.add(
                        async {
                            val batch = playerProber.probePlayerEngine()
                            resultsMutex.withLock { results.addAll(batch) }
                        },
                    )
                }

                if (categoriesToRun.contains(DiagnosticCategory.PROVIDERS) && providersProber != null) {
                    tasks.add(
                        async {
                            val batch = mutableListOf<DiagnosticItemResult>()
                            providersProber.probeAllProviders(batch)
                            resultsMutex.withLock { results.addAll(batch) }
                        },
                    )
                }

                tasks.awaitAll()
            }

            val filteredResults = results.filter { categoriesToRun.contains(it.category) }
            val onlineCount = filteredResults.count { it.playbackStatus == PlaybackStatus.PLAYING }
            val errorCount = filteredResults.count { it.playbackStatus != PlaybackStatus.PLAYING }

            val report =
                DiagnosticSuiteReport(
                    timestamp = kotlin.time.Clock.System
                        .now()
                        .toEpochMilliseconds(),
                    platform = platformInfoProvider?.getRunningPlatformName() ?: "Zenith",
                    canonicalTitle = animeTitleRu,
                    canonicalId = animeId,
                    totalCount = filteredResults.size,
                    onlineCount = onlineCount,
                    errorCount = errorCount,
                    items = filteredResults,
                )

            emit(DiagnosticSuiteProgress.Completed(report))
        }.flowOn(appDispatchers.io)

    override fun runFullDiagnostics(
        animeId: Int,
        animeTitleEn: String,
        animeTitleRu: String,
    ): Flow<DiagnosticSuiteProgress> =
        runDiagnostics(
            targetGroup = com.pilldev.zenith.domain.model.DiagnosticGroup.ALL,
            animeId = animeId,
            animeTitleEn = animeTitleEn,
            animeTitleRu = animeTitleRu,
        )

    override suspend fun probeSpecificEpisode(
        animeId: Int,
        sourceName: String,
        translationName: String?,
        episodeNumber: Int,
        customUrl: String?,
    ): DiagnosticItemResult {
        val startTime = kotlin.time.Clock.System
            .now()
            .toEpochMilliseconds()
        try {
            val urlToProbe: String
            val headersToUse: Map<String, String>

            if (customUrl != null) {
                val resolved = resolveEpisodeUrlUseCase(
                    mediaId = MediaId(animeId.toString()),
                    url = customUrl,
                    episodeNumber = episodeNumber,
                    providerId = ProviderId(sourceName.lowercase().ifBlank { "default" }),
                )
                if (resolved is ResolutionResult.Success) {
                    urlToProbe = resolved.url
                    headersToUse = resolved.headers
                } else {
                    return DiagnosticItemResult(
                        id = "custom_probe_err",
                        name = sourceName,
                        category = DiagnosticCategory.STREAM_RESOLVER,
                        translationName = translationName,
                        episodeNumber = episodeNumber,
                        playbackStatus = PlaybackStatus.FAILED_HTTP_ERROR,
                        latencyMs = kotlin.time.Clock.System
                            .now()
                            .toEpochMilliseconds() - startTime,
                        endpointOrUrl = customUrl,
                        details = "Не удалось разрешить URL видеопотока",
                        errorExplanation = (resolved as? ResolutionResult.Error)?.message,
                    )
                }
            } else {
                urlToProbe = ""
                headersToUse = emptyMap()
            }

            val probe = headlessMediaProbeEngine.probeStream(urlToProbe, headersToUse, "auto")
            return DiagnosticItemResult(
                id = "custom_probe_${sourceName.lowercase()}_ep$episodeNumber",
                name = sourceName,
                category = DiagnosticCategory.STREAM_RESOLVER,
                translationName = translationName,
                episodeNumber = episodeNumber,
                playbackStatus = if (probe.isPlayable) PlaybackStatus.PLAYING else PlaybackStatus.FAILED_HTTP_ERROR,
                latencyMs = probe.latencyMs,
                endpointOrUrl = probe.url,
                details = if (probe.isPlayable) "${probe.format} [${probe.resolution}], HTTP ${probe.httpStatus ?: 200}" else "Поток не отвечает",
                errorExplanation = probe.errorExplanation,
                httpStatus = probe.httpStatus,
                headers = probe.headers,
                requestHeaders = headersToUse,
                format = probe.format,
                resolution = probe.resolution,
            )
        } catch (e: Exception) {
            return DiagnosticItemResult(
                id = "custom_probe_err",
                name = sourceName,
                category = DiagnosticCategory.STREAM_RESOLVER,
                translationName = translationName,
                episodeNumber = episodeNumber,
                playbackStatus = PlaybackStatus.FAILED_HTTP_ERROR,
                latencyMs = kotlin.time.Clock.System
                    .now()
                    .toEpochMilliseconds() - startTime,
                endpointOrUrl = customUrl.orEmpty(),
                details = "Ошибка тестирования плеера",
                errorExplanation = NetworkErrorExplainer.explain(e),
            )
        }
    }
}
