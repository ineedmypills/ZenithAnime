package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.PosterCacheEntity
import com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.ResolvedPoster
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import me.tatarka.inject.annotations.Inject

@AppScope
class AnimePosterResolver
    @Inject
    constructor(
        private val providerRegistry: ProviderRegistry,
        private val playerSettingsManager: PlayerSettingsRepository,
        private val animeCacheDao: ZenithAnimeCacheDao,
        private val appDispatchers: AppDispatchers,
    ) {
        suspend fun resolvePosterChainWithProvider(
            anime: Anime,
            chain: List<String>,
        ): ResolvedPoster? =
            withContext(appDispatchers.io) {
                if (chain.isEmpty()) return@withContext null

                val now = kotlin.time.Clock.System
                    .now()
                    .toEpochMilliseconds()
                val posterTtlMillis = 7 * 24 * 3600 * 1000L

                for (provider in chain) {
                    val isCatalogProvider =
                        provider.equals("Catalog", ignoreCase = true) ||
                            provider.equals(playerSettingsManager.metadataProvider.value, ignoreCase = true) ||
                            providerRegistry.getCatalogProvider(ProviderId(provider)) != null
                    val normalized = if (provider.equals("catalog", ignoreCase = true)) "Catalog" else provider

                    if (isCatalogProvider) {
                        val catalogPoster = anime.displayPoster
                        if (!catalogPoster.isNullOrBlank()) {
                            runCatching {
                                animeCacheDao.insertPosterCache(
                                    PosterCacheEntity(
                                        mediaId = anime.mediaId.value,
                                        url = catalogPoster,
                                        provider = normalized,
                                        timestamp = now,
                                    ),
                                )
                            }.let { }
                            return@withContext ResolvedPoster(
                                url = catalogPoster,
                                provider = normalized,
                            )
                        }
                    } else {
                        val cached = runCatching { animeCacheDao.getPoster(anime.mediaId.value, normalized) }.getOrNull()
                        if (cached != null && (now - cached.timestamp) <= posterTtlMillis) {
                            return@withContext ResolvedPoster(
                                url = cached.url,
                                provider = normalized,
                            )
                        }

                        val poster = getPoster(anime.id, anime.name, normalized)
                            ?: anime.russian?.takeIf { it.isNotBlank() }?.let { getPoster(anime.id, it, normalized) }
                        if (!poster.isNullOrBlank()) {
                            return@withContext ResolvedPoster(
                                url = poster,
                                provider = normalized,
                            )
                        }
                    }
                }
                null
            }

        suspend fun resolvePosterChain(
            anime: Anime,
            chain: List<String>,
        ): String? = resolvePosterChainWithProvider(anime, chain)?.url

        suspend fun getPoster(
            animeId: Int,
            name: String,
            provider: String,
        ): String? =
            withContext(appDispatchers.io) {
                val isCatalogProvider =
                    provider.equals("Catalog", ignoreCase = true) ||
                        provider.equals(playerSettingsManager.metadataProvider.value, ignoreCase = true) ||
                        providerRegistry.getCatalogProvider(ProviderId(provider)) != null
                if (isCatalogProvider) {
                    val selectedId =
                        if (provider.equals("Catalog", ignoreCase = true)) {
                            playerSettingsManager.metadataProvider.value
                        } else {
                            provider
                        }
                    val active = selectedId.takeIf(String::isNotBlank)?.let { providerRegistry.getCatalogProvider(ProviderId(it)) }
                    val details = active?.getDetails(MediaRef(MediaId(animeId.toString())))
                    return@withContext (details as? ProviderResult.Success)?.data?.posterUrl
                }
                val normalizedProvider = provider

                val cached = runCatching { animeCacheDao.getPoster(animeId.toString(), normalizedProvider) }.getOrNull()
                val now = kotlin.time.Clock.System
                    .now()
                    .toEpochMilliseconds()
                if (cached != null && (now - cached.timestamp) <= 7 * 24 * 3600 * 1000L) {
                    return@withContext cached.url
                }

                val registeredProvider =
                    providerRegistry.posterProviders().find {
                        it.manifest.id.value
                            .equals(provider, ignoreCase = true) ||
                            it.manifest.name.equals(provider, ignoreCase = true) ||
                            it.manifest.name.equals(normalizedProvider, ignoreCase = true) ||
                            it.manifest.id.value
                                .equals(normalizedProvider, ignoreCase = true)
                    }

                val url =
                    if (registeredProvider != null) {
                        try {
                            val result =
                                withTimeoutOrNull(3500L) {
                                    registeredProvider.getPoster(
                                        MediaRef(
                                            id = MediaId(animeId.toString()),
                                            title = name,
                                        ),
                                    )
                                }
                            if (result is ProviderResult.Success) result.data else null
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Throwable) {
                            co.touchlab.kermit.Logger
                                .withTag("AnimePosterResolver")
                                .w(e) { "Poster resolution failed for $normalizedProvider ($animeId): ${e.message}" }
                            null
                        }
                    } else {
                        null
                    }

                if (url != null) {
                    runCatching {
                        animeCacheDao.insertPosterCache(
                            PosterCacheEntity(
                                mediaId = animeId.toString(),
                                url = url,
                                provider = normalizedProvider,
                                timestamp =
                                    kotlin.time.Clock.System
                                        .now()
                                        .toEpochMilliseconds(),
                            ),
                        )
                    }.let { }
                }
                url
            }
    }
