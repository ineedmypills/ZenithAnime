package com.pilldev.zenith.desktop.test

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import java.io.File
import java.net.URI
import java.security.MessageDigest

internal object ScreenshotPosterLoader {
    private const val CACHE_SIZE_BYTES = 64L * 1024L * 1024L
    private const val CONNECT_TIMEOUT_MS = 4000
    private const val POSTER_W = 420
    private const val POSTER_H = 600

    @OptIn(DelicateCoilApi::class)
    fun install(cacheDir: File): ImageLoader {
        val fetcherFactory =
            Fetcher.Factory<Any> { data, _, _ ->
                val url = data.toString()
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    return@Factory null
                }
                Fetcher {
                    val bitmap = loadOrGenerate(url, cacheDir)
                    ImageFetchResult(
                        image = bitmap.asImage(),
                        isSampled = false,
                        dataSource = DataSource.MEMORY,
                    )
                }
            }
        val loader =
            ImageLoader
                .Builder(PlatformContext.INSTANCE)
                .coroutineContext(Dispatchers.Unconfined)
                .memoryCache {
                    MemoryCache
                        .Builder()
                        .maxSizeBytes(CACHE_SIZE_BYTES)
                        .build()
                }.components {
                    add(fetcherFactory)
                }.build()
        SingletonImageLoader.setUnsafe(loader)
        return loader
    }

    fun preload(
        imageLoader: ImageLoader,
        urls: List<String>,
    ) {
        runBlocking {
            urls.distinct().forEach { url ->
                imageLoader.execute(
                    ImageRequest
                        .Builder(PlatformContext.INSTANCE)
                        .data(url)
                        .build(),
                )
            }
        }
    }

    private fun loadOrGenerate(
        url: String,
        cacheDir: File,
    ): Bitmap {
        val bytes = readOrDownloadBytes(url, cacheDir)
        if (bytes != null && bytes.isNotEmpty()) {
            val decoded = runCatching { Image.makeFromEncoded(bytes) }.getOrNull()
            if (decoded != null) {
                return Bitmap.makeFromImage(decoded)
            }
        }
        return generateFallbackPoster(url)
    }

    private fun readOrDownloadBytes(
        url: String,
        cacheDir: File,
    ): ByteArray? {
        val key =
            MessageDigest
                .getInstance("SHA-256")
                .digest(url.toByteArray())
                .joinToString("") { "%02x".format(it) }
        val cachedFile = File(cacheDir, "$key.img")
        if (cachedFile.exists() && cachedFile.length() > 0L) {
            return cachedFile.readBytes()
        }
        return runCatching {
            val conn = URI(url).toURL().openConnection()
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = CONNECT_TIMEOUT_MS
            conn.setRequestProperty("User-Agent", "Zenith-Screenshot-Runner/1.0")
            conn.getInputStream().use { it.readBytes() }.also { downloaded ->
                if (downloaded.isNotEmpty()) {
                    cachedFile.writeBytes(downloaded)
                }
            }
        }.getOrNull()
    }

    private fun generateFallbackPoster(url: String): Bitmap {
        val surface = Surface.makeRasterN32Premul(POSTER_W, POSTER_H)
        val palettes =
            listOf(
                intArrayOf(0xFF4F46E5.toInt(), 0xFF9333EA.toInt(), 0xFFEC4899.toInt()),
                intArrayOf(0xFF0F766E.toInt(), 0xFF0284C7.toInt(), 0xFF38BDF8.toInt()),
                intArrayOf(0xFFBE123C.toInt(), 0xFFE11D48.toInt(), 0xFFF59E0B.toInt()),
                intArrayOf(0xFF1D4ED8.toInt(), 0xFF4338CA.toInt(), 0xFF7C3AED.toInt()),
            )
        val colors = palettes[(url.hashCode().ushr(1)) % palettes.size]
        val canvas = surface.canvas
        canvas.drawRect(Rect.makeWH(POSTER_W.toFloat(), POSTER_H.toFloat()), Paint().apply { color = colors[0] })
        canvas.drawCircle(POSTER_W * 0.78f, POSTER_H * 0.28f, POSTER_W * 0.55f, Paint().apply { color = colors[1] })
        canvas.drawCircle(POSTER_W * 0.25f, POSTER_H * 0.78f, POSTER_W * 0.45f, Paint().apply { color = colors[2] })
        val img = surface.makeImageSnapshot()
        surface.close()
        return Bitmap.makeFromImage(img)
    }
}
