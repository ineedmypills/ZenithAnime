package com.pilldev.zenith.data.torrent

import co.touchlab.kermit.Logger
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.provider.TorrentSourceProvider
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.ProviderResult
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import me.tatarka.inject.annotations.Inject

@AppScope
public class TorrentSearcher
    @Inject
    constructor(
        private val settings: PlayerSettingsRepository,
        private val providerRegistry: ProviderRegistry? = null,
    ) {
        public suspend fun searchAll(
            query: String,
            russianName: String? = null,
        ): List<TorrentResult> =
            coroutineScope {
                val enabledTrackers = settings.activeTorrentSources.value
                val allTrackers: List<TorrentSourceProvider> = providerRegistry?.torrentProviders().orEmpty()

                val targetTrackers =
                    allTrackers.filter { tracker ->
                        enabledTrackers.contains(tracker.manifest.name) ||
                            enabledTrackers.contains(tracker.manifest.id.value)
                    }

                targetTrackers
                    .map { tracker ->
                        async {
                            try {
                                val res =
                                    tracker.search(
                                        MediaRef(
                                            id = MediaId(query),
                                            title = query,
                                            alternateTitles = listOfNotNull(russianName),
                                        ),
                                    )
                                if (res is ProviderResult.Success) {
                                    res.data.map { it.toTorrentResult() }
                                } else {
                                    emptyList()
                                }
                            } catch (e: Exception) {
                                Logger.withTag("TorrentSearcher").e(e) { "Error searching in ${tracker.manifest.name}: ${e.message}" }
                                emptyList()
                            }
                        }
                    }.awaitAll()
                    .flatten()
                    .sortedWith(
                        compareByDescending<TorrentResult> {
                            com.pilldev.zenith.domain.model.TorrentTitleParser
                                .qualityScore(it.quality)
                        }.thenByDescending { it.seeders },
                    )
            }
    }
