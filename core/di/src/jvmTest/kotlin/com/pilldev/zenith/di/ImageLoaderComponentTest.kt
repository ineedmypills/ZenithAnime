package com.pilldev.zenith.di

import coil3.PlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

public class ImageLoaderComponentTest {
    private val component = object : NetworkComponent {}

    private val transparentPng =
        byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D,
            0x49, 0x48, 0x44, 0x52, 0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
            0x08, 0x06, 0x00, 0x00, 0x00, 0x1F, 0x15, 0xC4.toByte(), 0x89.toByte(), 0x00, 0x00,
            0x00, 0x0A, 0x49, 0x44, 0x41, 0x54, 0x78, 0x9C.toByte(), 0x63, 0x00, 0x01, 0x00, 0x00,
            0x05, 0x00, 0x01, 0x0D, 0x0A, 0x2D, 0xB4.toByte(), 0x00, 0x00, 0x00, 0x00,
            0x49, 0x45, 0x4E, 0x44, 0xAE.toByte(), 0x42, 0x60, 0x82.toByte(),
        )

    @Test
    fun provideImageLoader_buildsConfiguredLoader() {
        val mockEngine = MockEngine { respond("ok", HttpStatusCode.OK) }
        val imageClient = component.provideImageHttpClient(mockEngine)
        val cacheDir = ImageCacheDir("/tmp/zenith_test_image_cache".toPath())

        val imageLoader =
            component.provideImageLoader(
                context = PlatformContext.INSTANCE,
                httpClient = imageClient,
                cacheDir = cacheDir,
            )

        assertNotNull(imageLoader.memoryCache)
        assertNotNull(imageLoader.diskCache)
        assertEquals(cacheDir.path, imageLoader.diskCache?.directory)
    }

    @Test
    fun provideImageLoader_executesRequestThroughKtorPipeline() =
        runTest {
            var urlRequested: String? = null
            var userAgentHeader: String? = null
            val mockEngine =
                MockEngine { request ->
                    urlRequested = request.url.toString()
                    userAgentHeader = request.headers[HttpHeaders.UserAgent]
                    respond(
                        content = transparentPng,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "image/png"),
                    )
                }
            val imageClient = component.provideImageHttpClient(mockEngine)
            val cacheDir = ImageCacheDir("/tmp/zenith_test_exec_cache_${System.currentTimeMillis()}".toPath())

            val imageLoader =
                component.provideImageLoader(
                    context = PlatformContext.INSTANCE,
                    httpClient = imageClient,
                    cacheDir = cacheDir,
                )

            val dummyDecoder =
                coil3.decode.Decoder {
                    coil3.decode.DecodeResult(
                        image =
                            object : coil3.Image {
                                override val width = 1
                                override val height = 1
                                override val size = 4L
                                override val shareable = true

                                override fun draw(canvas: coil3.Canvas) {}
                            },
                        isSampled = false,
                    )
                }

            val request =
                ImageRequest
                    .Builder(PlatformContext.INSTANCE)
                    .data("https://cdn.example.com/poster.png")
                    .decoderFactory { _, _, _ -> dummyDecoder }
                    .build()

            val networkResult = imageLoader.execute(request)
            assertTrue(networkResult is SuccessResult, "Expected SuccessResult but was: $networkResult")
            assertEquals(coil3.decode.DataSource.NETWORK, networkResult.dataSource)
            assertEquals("https://cdn.example.com/poster.png", urlRequested)
            assertTrue(userAgentHeader?.contains("Mozilla/5.0") == true)

            // Second execution should hit the memory cache
            val memoryCachedResult = imageLoader.execute(request)
            assertTrue(memoryCachedResult is SuccessResult)
            assertEquals(coil3.decode.DataSource.MEMORY_CACHE, memoryCachedResult.dataSource)

            // Execution bypassing memory cache should hit disk cache
            val diskRequest =
                request
                    .newBuilder()
                    .memoryCachePolicy(coil3.request.CachePolicy.DISABLED)
                    .build()
            val diskCachedResult = imageLoader.execute(diskRequest)
            assertTrue(diskCachedResult is SuccessResult)
            assertEquals(coil3.decode.DataSource.DISK, diskCachedResult.dataSource)
        }

    @Test
    fun provideImageLoader_gracefullyHandlesInaccessibleDiskCache() {
        val mockEngine = MockEngine { respond("ok", HttpStatusCode.OK) }
        val imageClient = component.provideImageHttpClient(mockEngine)
        val invalidCacheDir = ImageCacheDir("/dev/null/forbidden_cache_path".toPath())

        val imageLoader =
            component.provideImageLoader(
                context = PlatformContext.INSTANCE,
                httpClient = imageClient,
                cacheDir = invalidCacheDir,
            )

        assertNotNull(imageLoader.memoryCache)
    }
}
