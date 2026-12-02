package com.pilldev.zenith.ui.theme

import androidx.compose.ui.graphics.Color
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.CoverColorRepository
import io.github.reactivecircus.cache4k.Cache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import me.tatarka.inject.annotations.Inject
import kotlin.time.Duration.Companion.hours

@AppScope
public open class PaletteCache
    @Inject
    constructor(
        private val colorCalculator: CoverColorCalculator? = null,
        private val coverColorRepository: CoverColorRepository? = null,
        private val appDispatchers: AppDispatchers? = null,
    ) {
        private val cache: Cache<String, Color> =
            Cache
                .Builder<String, Color>()
                .maximumCacheSize(500)
                .expireAfterAccess(2.hours)
                .build()

        public open fun cacheKey(
            provider: String,
            url: String,
        ): String = "${provider.lowercase().trim()}|$url"

        public open fun getColor(
            provider: String?,
            url: String,
        ): Color? {
            if (provider != null) {
                val key = cacheKey(provider, url)
                val color = cache.get(key)
                if (color != null) return color
            }
            return cache.get(url)
        }

        public open fun getColor(key: String): Color? = cache.get(key)

        public open fun getColorArgb(
            provider: String?,
            url: String,
        ): Long? = getColor(provider, url)?.value?.toLong()

        public open fun getColorArgb(key: String): Long? = getColor(key)?.value?.toLong()

        public open fun setColor(
            provider: String,
            url: String,
            color: Color,
        ) {
            val key = cacheKey(provider, url)
            cache.put(key, color)
            cache.put(url, color)
            persistColor(provider, url, color)
        }

        public open fun setColor(
            key: String,
            color: Color,
        ) {
            cache.put(key, color)
            if (key.contains("|")) {
                val parts = key.split("|", limit = 2)
                if (parts.size == 2) {
                    val provider = parts[0]
                    val url = parts[1]
                    cache.put(url, color)
                    persistColor(provider, url, color)
                }
            }
        }

        public open suspend fun getOrCalculateColor(
            provider: String?,
            url: String,
        ): Color? {
            val memoryColor = getColor(provider, url)
            if (memoryColor != null) return memoryColor

            if (provider != null) {
                val persistedArgb = coverColorRepository?.getColor(provider, url)
                if (persistedArgb != null) {
                    val color = Color(persistedArgb.toULong())
                    val key = cacheKey(provider, url)
                    cache.put(key, color)
                    cache.put(url, color)
                    return color
                }
            }

            val calculated = colorCalculator?.calculateColor(url)
            if (calculated != null) {
                if (provider != null) {
                    setColor(provider, url, calculated)
                } else {
                    setColor(url, calculated)
                }
                return calculated
            }
            return null
        }

        public open suspend fun getOrCalculateColorArgb(
            provider: String?,
            url: String,
        ): Long? = getOrCalculateColor(provider, url)?.value?.toLong()

        public open fun setColor(
            provider: String,
            url: String,
            colorArgb: Long,
        ) {
            setColor(provider, url, Color(colorArgb.toULong()))
        }

        public open fun setColor(
            key: String,
            colorArgb: Long,
        ) {
            setColor(key, Color(colorArgb.toULong()))
        }

        public open fun precalculate(
            provider: String?,
            url: String,
            scope: CoroutineScope,
        ) {
            if (getColor(provider, url) != null) return
            scope.launch {
                getOrCalculateColor(provider, url)
            }
        }

        public open suspend fun clearAll() {
            cache.invalidateAll()
            coverColorRepository?.clear()
        }

        private fun persistColor(
            provider: String,
            url: String,
            color: Color,
        ) {
            val repository = coverColorRepository ?: return
            val dispatchers = appDispatchers
            val argbLong = color.value.toLong()
            if (dispatchers != null) {
                CoroutineScope(dispatchers.io).launch {
                    repository.saveColor(provider, url, argbLong)
                }
            }
        }

        public open fun clear() {
            cache.invalidateAll()
            val repository = coverColorRepository ?: return
            val dispatchers = appDispatchers
            if (dispatchers != null) {
                CoroutineScope(dispatchers.io).launch {
                    repository.clear()
                }
            }
        }
    }
