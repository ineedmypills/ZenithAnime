package com.pilldev.zenith.ui.theme

import androidx.compose.ui.graphics.Color
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.repository.AppDispatchers
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject

@AppScope
public class DefaultCoverColorCalculator
    @Inject
    constructor(
        private val context: PlatformContext,
        private val appDispatchers: AppDispatchers,
    ) : CoverColorCalculator {
        override suspend fun calculateColor(url: String): Color? =
            withContext(appDispatchers.io) {
                runCatching {
                    val loader = SingletonImageLoader.get(context)
                    val request = ImageRequest
                        .Builder(context)
                        .data(url)
                        .build()
                    val result = loader.execute(request)
                    if (result is SuccessResult) {
                        PaletteExtractor.extractPalette(result.image)
                    } else {
                        null
                    }
                }.getOrNull()
            }
    }
