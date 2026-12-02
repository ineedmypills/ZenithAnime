package com.pilldev.zenith.data

import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.repository.toAniSkipResult
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.AniSkipResult
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import io.ktor.util.collections.ConcurrentMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import me.tatarka.inject.annotations.Inject

@AppScope
class AnimeSkipManager
    @Inject
    constructor(
        private val playerSettingsManager: PlayerSettingsRepository,
        private val providerRegistry: ProviderRegistry,
    ) : com.pilldev.zenith.domain.repository.AnimeSkipManager {
        private val logger = Logger.withTag("AnimeSkipManager")
        private val cache = ConcurrentMap<String, Deferred<List<AniSkipResult>>>()

        override suspend fun getSkipTimes(
            malId: Int,
            episodeNumber: Int,
            episodeLength: Double?,
            animeId: Int,
            translationName: String?,
        ): List<AniSkipResult> {
            val primaryProvider = playerSettingsManager.skipProvider.value
            val activeSkips = playerSettingsManager.activeSkipProviders.value
            val fallbackOrder = playerSettingsManager.skipFallbackOrder.value

            val activeOrdered = fallbackOrder.filter { activeSkips.contains(it) }
            val providersToTry =
                if (activeSkips.contains(primaryProvider)) {
                    (listOf(primaryProvider) + activeOrdered).distinct()
                } else {
                    activeOrdered.distinct()
                }

            logger.d { "Fetching skip times for MAL ID: $malId, EP: $episodeNumber. Chain: $providersToTry" }

            for (provider in providersToTry) {
                val cacheKey = "${provider}_${malId}_$episodeNumber"
                val results =
                    coroutineScope {
                        val deferred =
                            cache.getOrPut(cacheKey) {
                                async {
                                    try {
                                        val registeredSkip =
                                            providerRegistry.skipProviders().find {
                                                it.manifest.name.equals(provider, ignoreCase = true) ||
                                                    it.manifest.id.value
                                                        .equals(provider, ignoreCase = true)
                                            }
                                        if (registeredSkip != null) {
                                            val res =
                                                registeredSkip.getSkipTimes(
                                                    mediaRef =
                                                        MediaRef(
                                                            id = MediaId(animeId.toString()),
                                                            externalIds = mapOf(ProviderId("mal") to malId.toString()),
                                                        ),
                                                    episodeNumber = episodeNumber,
                                                    episodeLength = episodeLength,
                                                    translationName = translationName,
                                                )
                                            if (res is ProviderResult.Success) {
                                                res.data.map { it.toAniSkipResult() }
                                            } else {
                                                emptyList()
                                            }
                                        } else {
                                            logger.w { "Unknown skip provider: $provider" }
                                            emptyList()
                                        }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        logger.e(e) { "[$provider] Failed to fetch skip times" }
                                        emptyList()
                                    }
                                }
                            }
                        deferred.await()
                    }
                if (results.isNotEmpty()) {
                    logger.d { "[$provider] Found ${results.size} skip segments" }
                    return results
                }
            }
            return emptyList()
        }
    }
