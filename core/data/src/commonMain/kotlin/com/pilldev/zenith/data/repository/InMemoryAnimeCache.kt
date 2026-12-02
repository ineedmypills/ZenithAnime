package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.AnimeCacheEntity
import com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.repository.AppDispatchers
import io.github.reactivecircus.cache4k.Cache
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import me.tatarka.inject.annotations.Inject
import kotlin.time.Duration.Companion.hours

@AppScope
class InMemoryAnimeCache
    @Inject
    constructor(
        private val animeCacheDao: ZenithAnimeCacheDao,
        private val json: Json,
        private val appDispatchers: AppDispatchers,
    ) {
        val detailCache: Cache<Int, Anime> =
            Cache
                .Builder<Int, Anime>()
                .maximumCacheSize(500)
                .expireAfterWrite(24.hours)
                .build()

        private val fullDetailsCache: Cache<Pair<String, Int>, Anime> =
            Cache
                .Builder<Pair<String, Int>, Anime>()
                .maximumCacheSize(500)
                .expireAfterWrite(24.hours)
                .build()

        fun preCacheDetails(anime: Anime) {
            // Only populate the lightweight summary cache; fullDetailsCache stays reserved for catalog.getDetails()
            detailCache.put(anime.id, anime)
        }

        suspend fun getAnimeDetails(
            animeId: Int,
            maxAgeMillis: Long = 24 * 3600 * 1000L,
        ): Pair<Anime, Boolean>? =
            getAnimeDetailsForProvider(
                animeId = animeId,
                providerId = null,
                maxAgeMillis = maxAgeMillis,
            )

        internal suspend fun getAnimeDetailsForProvider(
            animeId: Int,
            providerId: String?,
            maxAgeMillis: Long = 24 * 3600 * 1000L,
        ): Pair<Anime, Boolean>? =
            withContext(appDispatchers.io) {
                val resolvedKey = providerId?.takeIf { it.isNotBlank() }
                val cacheKey = resolvedKey ?: DEFAULT_DETAILS_PROVIDER
                fullDetailsCache.get(cacheKey to animeId)?.let { memAnime ->
                    return@withContext memAnime to false
                }
                val cacheType = detailsCacheType(resolvedKey)
                val entity = animeCacheDao.getAnimeCacheByIdAndType(animeId, cacheType) ?: return@withContext null
                val anime = runCatching { json.decodeFromString<Anime>(entity.json) }.getOrNull() ?: return@withContext null
                fullDetailsCache.put(cacheKey to animeId, anime)
                val now = kotlin.time.Clock.System
                    .now()
                    .toEpochMilliseconds()
                val isStale = (now - entity.timestamp) > maxAgeMillis
                anime to isStale
            }

        suspend fun setAnimeDetails(anime: Anime) =
            setAnimeDetailsForProvider(
                anime = anime,
                providerId = null,
            )

        internal suspend fun setAnimeDetailsForProvider(
            anime: Anime,
            providerId: String?,
        ) = withContext(appDispatchers.io) {
            val resolvedKey = providerId?.takeIf { it.isNotBlank() } ?: anime.sourceCatalogProviderId()
            val cacheKey = resolvedKey ?: DEFAULT_DETAILS_PROVIDER
            detailCache.put(anime.id, anime)
            fullDetailsCache.put(cacheKey to anime.id, anime)
            animeCacheDao.insertAnimeCache(
                listOf(
                    AnimeCacheEntity(
                        id = anime.id,
                        json = json.encodeToString(anime),
                        type = detailsCacheType(resolvedKey),
                        timestamp = kotlin.time.Clock.System
                            .now()
                            .toEpochMilliseconds(),
                    ),
                ),
            )
        }

        suspend fun getCache(
            type: String,
            maxAgeMillis: Long = Long.MAX_VALUE,
        ): List<Anime>? =
            withContext(appDispatchers.io) {
                val minTimestamp =
                    if (maxAgeMillis == Long.MAX_VALUE) {
                        0L
                    } else {
                        kotlin.time.Clock.System
                            .now()
                            .toEpochMilliseconds() - maxAgeMillis
                    }
                val cache = animeCacheDao.getAnimeCacheByTypeAndMinTimestamp(type, minTimestamp)
                if (cache.isNotEmpty()) {
                    cache.mapNotNull {
                        runCatching { json.decodeFromString<Anime>(it.json) }.getOrNull()
                    }
                } else {
                    null
                }
            }

        suspend fun setCache(
            type: String,
            list: List<Anime>,
        ) = withContext(appDispatchers.io) {
            animeCacheDao.clearAnimeCacheByType(type)
            val now = kotlin.time.Clock.System
                .now()
                .toEpochMilliseconds()
            animeCacheDao.insertAnimeCache(list.map { AnimeCacheEntity(it.id, json.encodeToString(it), type, timestamp = now) })
        }

        suspend fun getSearchCache(
            query: String,
            maxAgeMillis: Long = 12 * 3600 * 1000L,
        ): List<Anime>? =
            withContext(appDispatchers.io) {
                try {
                    val cache = animeCacheDao.getSearchCache(query)
                    val now = kotlin.time.Clock.System
                        .now()
                        .toEpochMilliseconds()
                    val validEntries = cache.filter { (now - it.timestamp) <= maxAgeMillis }
                    if (validEntries.isNotEmpty()) {
                        validEntries.mapNotNull {
                            runCatching { json.decodeFromString<Anime>(it.json) }.getOrNull()
                        }
                    } else {
                        null
                    }
                } catch (_: Exception) {
                    null
                }
            }

        suspend fun setSearchCache(
            query: String,
            list: List<Anime>,
        ) = withContext(appDispatchers.io) {
            val now = kotlin.time.Clock.System
                .now()
                .toEpochMilliseconds()
            animeCacheDao.insertAnimeCache(list.map { AnimeCacheEntity(it.id, json.encodeToString(it), "search", query, timestamp = now) })
        }

        fun clearMemoryCache() {
            detailCache.invalidateAll()
            fullDetailsCache.invalidateAll()
        }

        private fun detailsCacheType(providerId: String?): String = if (providerId.isNullOrBlank()) "details" else "details_$providerId"

        private companion object {
            private const val DEFAULT_DETAILS_PROVIDER = "default"
        }
    }
