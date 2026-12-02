package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.torrent.TorrentResult
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.SourceFetchResult
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.provider.MediaSourceProvider
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderVideoSource
import me.tatarka.inject.annotations.Inject

@AppScope
class AnimeSourceResolver
    @Inject
    constructor(
        private val playerSettingsManager: PlayerSettingsRepository,
        private val providerRegistry: ProviderRegistry,
    ) {
        fun getEnabledMediaProviders(): List<MediaSourceProvider> {
            val activeSourceIds = playerSettingsManager.activeStreamingSources.value
            return providerRegistry.mediaSourceProviders().filter { provider ->
                activeSourceIds.contains(provider.manifest.name) ||
                    activeSourceIds.contains(provider.manifest.id.value)
            }
        }

        fun combineAndMapSources(
            providerResults: List<Pair<MediaSourceProvider, ProviderResult<List<ProviderVideoSource>>?>>,
            torrentResults: List<TorrentResult>,
            hasTorrentFailures: Boolean = false,
        ): SourceFetchResult {
            val torrentSources = torrentResults.map { it.toVideoSource() }
            val hasFailures = hasTorrentFailures || providerResults.any { it.second == null || it.second is ProviderResult.Failure }

            val providerSources =
                providerResults.flatMap { (provider, result) ->
                    if (result is ProviderResult.Success) {
                        result.data.map { it.toVideoSource(provider.manifest.id) }
                    } else {
                        emptyList()
                    }
                }

            val combinedResults =
                (providerSources + torrentSources)
                    .filter { it.episodes.isNotEmpty() }
                    .sortedBy { it.translationName.ifBlank { it.name }.lowercase() }
                    .distinctBy { it.name + it.translationName + it.translationType.toString() }

            return SourceFetchResult(combinedResults, hasFailures)
        }
    }
