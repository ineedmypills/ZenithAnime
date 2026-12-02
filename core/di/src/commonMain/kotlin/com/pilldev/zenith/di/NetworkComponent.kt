package com.pilldev.zenith.di

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import com.pilldev.zenith.domain.repository.AppDispatchers
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import me.tatarka.inject.annotations.Provides

public interface NetworkComponent {
    @Provides
    @AppScope
    public fun provideJson(): Json =
        Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            isLenient = true
            encodeDefaults = true
        }

    @Provides
    @AppScope
    public fun provideIoDispatcher(appDispatchers: AppDispatchers): CoroutineDispatcher = appDispatchers.io

    @Provides
    @AppScope
    public fun provideApplicationScope(appDispatchers: AppDispatchers): CoroutineScope = CoroutineScope(SupervisorJob() + appDispatchers.default)

    @Provides
    @AppScope
    public fun provideBootstrapHttpClient(
        engine: HttpClientEngine,
        json: Json,
    ): BootstrapHttpClient =
        HttpClient(engine) {
            install(ContentNegotiation) { json(json) }
            install(HttpTimeout) {
                requestTimeoutMillis = 15000L
                connectTimeoutMillis = 8000L
                socketTimeoutMillis = 15000L
            }
            followRedirects = true
        }

    @Provides
    @AppScope
    public fun provideDefaultHttpClient(
        engine: HttpClientEngine,
        json: Json,
    ): HttpClient =
        HttpClient(engine) {
            install(ContentNegotiation) { json(json) }
            install(HttpTimeout) {
                requestTimeoutMillis = 15000L
                connectTimeoutMillis = 8000L
                socketTimeoutMillis = 15000L
            }
            followRedirects = true
        }

    @Provides
    @AppScope
    public fun provideImageHttpClient(
        engine: HttpClientEngine,
    ): ImageHttpClient =
        HttpClient(engine) {
            followRedirects = true
            install(HttpTimeout) {
                requestTimeoutMillis = 15000L
                connectTimeoutMillis = 8000L
                socketTimeoutMillis = 15000L
            }
            install(DefaultRequest) {
                header(
                    HttpHeaders.UserAgent,
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
                )
            }
        }

    @Provides
    @AppScope
    public fun provideImageLoader(
        context: PlatformContext,
        httpClient: ImageHttpClient,
        cacheDir: ImageCacheDir,
    ): ImageLoader =
        ImageLoader
            .Builder(context)
            .memoryCache {
                MemoryCache
                    .Builder()
                    .maxSizePercent(context, 0.25)
                    .strongReferencesEnabled(true)
                    .build()
            }.diskCache {
                runCatching {
                    DiskCache
                        .Builder()
                        .directory(cacheDir.path)
                        .maxSizeBytes(512L * 1024L * 1024L)
                        .build()
                }.getOrNull()
            }.components {
                add(KtorNetworkFetcherFactory(httpClient = { httpClient }))
            }.build()
}
