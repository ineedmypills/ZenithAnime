package com.pilldev.zenith.di

import io.ktor.client.HttpClient
import okio.Path

public typealias BootstrapHttpClient = HttpClient

public typealias ImageHttpClient = HttpClient

public data class ImageCacheDir(
    public val path: Path
)
