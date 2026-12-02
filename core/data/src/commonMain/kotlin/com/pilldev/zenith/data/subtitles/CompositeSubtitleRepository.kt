package com.pilldev.zenith.data.subtitles

import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.repository.toExternalSubtitle
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.ExternalSubtitle
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.domain.repository.SubtitleRepository
import com.pilldev.zenith.provider.model.ProviderResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject

@AppScope
open class CompositeSubtitleRepository
    @Inject
    constructor(
        private val providerRegistry: ProviderRegistry,
        private val playerSettingsManager: PlayerSettingsRepository,
        private val appDispatchers: AppDispatchers,
    ) : SubtitleRepository {
        private val logger = Logger.withTag("CompositeSubtitleRepository")

        override suspend fun searchSubtitles(
            query: String,
            languages: String,
            episodeNumber: Int?,
            seasonNumber: Int?,
        ): List<ExternalSubtitle> =
            withContext(appDispatchers.io) {
                val activeProviders = playerSettingsManager.activeSubtitleProviders.value
                val fallbackOrder = playerSettingsManager.subtitleFallbackOrder.value

                logger.d { "Searching subtitles for '$query' (active: $activeProviders, order: $fallbackOrder)" }

                coroutineScope {
                    val enabledProviders =
                        providerRegistry.subtitleProviders().filter { provider ->
                            activeProviders.contains(provider.manifest.name) ||
                                activeProviders.contains(provider.manifest.id.value)
                        }

                    val deferredMap =
                        enabledProviders.associate { provider ->
                            val providerKey =
                                if (activeProviders.contains(provider.manifest.name)) {
                                    provider.manifest.name
                                } else {
                                    provider.manifest.id.value
                                }
                            providerKey to
                                async {
                                    try {
                                        val res = provider.searchSubtitles(query, languages, episodeNumber, seasonNumber)
                                        if (res is ProviderResult.Success) {
                                            res.data.map { it.toExternalSubtitle() }
                                        } else {
                                            emptyList()
                                        }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        logger.w(e) { "Failed to search subtitles for provider ${provider.manifest.name}" }
                                        emptyList()
                                    }
                                }
                        }

                    val providerMap = deferredMap.mapValues { it.value.await() }

                    val sortedList = mutableListOf<ExternalSubtitle>()
                    fallbackOrder.forEach { providerKey ->
                        if (activeProviders.contains(providerKey)) {
                            providerMap[providerKey]?.let { sortedList.addAll(it) }
                        }
                    }

                    providerMap.forEach { (providerKey, subs) ->
                        if (!fallbackOrder.contains(providerKey) && activeProviders.contains(providerKey)) {
                            sortedList.addAll(subs)
                        }
                    }

                    sortedList
                }
            }

        override suspend fun getDownloadLink(fileId: Long): String? =
            withContext(appDispatchers.io) {
                val activeProviders = playerSettingsManager.activeSubtitleProviders.value
                val fallbackOrder = playerSettingsManager.subtitleFallbackOrder.value
                val providers = providerRegistry.subtitleProviders()

                for (providerKey in fallbackOrder) {
                    val provider =
                        providers.firstOrNull {
                            it.manifest.name == providerKey || it.manifest.id.value == providerKey
                        } ?: continue
                    try {
                        val res = provider.getDownloadLink(fileId)
                        if (res is ProviderResult.Success && !res.data.isNullOrBlank()) {
                            return@withContext res.data
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        logger.w(e) { "Error downloading subtitle link from ${provider.manifest.name}" }
                    }
                }

                for (provider in providers) {
                    val name = provider.manifest.name
                    val id = provider.manifest.id.value
                    if (name in fallbackOrder || id in fallbackOrder) continue
                    if (name in activeProviders || id in activeProviders) {
                        try {
                            val res = provider.getDownloadLink(fileId)
                            if (res is ProviderResult.Success && !res.data.isNullOrBlank()) {
                                return@withContext res.data
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            logger.w(e) { "Error downloading subtitle link from $name" }
                        }
                    }
                }
                null
            }
    }
