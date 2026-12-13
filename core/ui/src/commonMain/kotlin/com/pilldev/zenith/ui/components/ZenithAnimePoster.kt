package com.pilldev.zenith.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.zenithMotion
import io.github.kmpbits.skeletal.SkeletonContainer
import io.github.kmpbits.skeletal.SkeletonShape
import org.jetbrains.compose.resources.painterResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.no_cover

/**
 * Anime poster with a synchronized Skeletal shimmer while loading and a [ZenithPosterPlaceholder] fallback on failure or missing URL.
 */
@Composable
public fun ZenithAnimePoster(
    anime: Anime,
    posterUrl: String?,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    contentScale: ContentScale = ContentScale.Crop,
    shape: Shape = MaterialTheme.shapes.large,
    enableBottomBlur: Boolean = false,
    contentDescription: String? = anime.russianTitle ?: anime.englishTitle,
    onSuccess: ((AsyncImagePainter.State.Success) -> Unit)? = null,
) {
    val effectivePosterUrl = posterUrl

    var hasLoadedAtLeastOnce by rememberSaveable(effectivePosterUrl) { mutableStateOf(false) }
    var imageState by remember(effectivePosterUrl) {
        mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty)
    }

    val isCoilSuccess = imageState is AsyncImagePainter.State.Success
    val isCoilError = imageState is AsyncImagePainter.State.Error
    val hasNoUrl = effectivePosterUrl.isNullOrBlank()

    val isPosterError = (isCoilError || (hasNoUrl && !isLoading)) && !hasLoadedAtLeastOnce
    val isPosterLoading = (isLoading || (!isPosterError && !isCoilSuccess)) && !hasLoadedAtLeastOnce

    val motion = MaterialTheme.zenithMotion
    val isLowPerf = LocalIsLowPerf.current
    val reduceMotion = isLowPerf || motion.isReducedMotion
    val imageFilterQuality = if (isLowPerf) FilterQuality.Medium else FilterQuality.High

    Crossfade(
        targetState = isPosterError,
        animationSpec = if (reduceMotion) snap() else motion.defaultEffects(),
        modifier = modifier.clip(shape),
        label = "poster_crossfade",
    ) { hasError ->
        if (hasError) {
            Box(modifier = Modifier.fillMaxSize()) {
                ZenithPosterPlaceholder(
                    modifier = Modifier.fillMaxSize(),
                    contentScale = contentScale,
                    contentDescription = contentDescription,
                )
                if (enableBottomBlur) {
                    PosterBottomBlurLayer(
                        painter = painterResource(Res.drawable.no_cover),
                        contentScale = contentScale,
                    )
                }
            }
        } else {
            SkeletonContainer(
                loading = isPosterLoading,
                modifier = Modifier.fillMaxSize(),
            ) {
                if (!effectivePosterUrl.isNullOrBlank()) {
                    Box(
                        modifier = Modifier.fillMaxSize().clip(shape).skeleton(SkeletonShape.Auto),
                    ) {
                        AsyncImage(
                            model = effectivePosterUrl,
                            contentDescription = contentDescription,
                            contentScale = contentScale,
                            filterQuality = imageFilterQuality,
                            modifier = Modifier.fillMaxSize(),
                            onLoading = { imageState = it },
                            onSuccess = { state ->
                                imageState = state
                                hasLoadedAtLeastOnce = true
                                onSuccess?.invoke(state)
                            },
                            onError = { imageState = it },
                        )
                        val successState = imageState as? AsyncImagePainter.State.Success
                        if (enableBottomBlur && successState != null) {
                            PosterBottomBlurLayer(
                                painter = successState.painter,
                                contentScale = contentScale,
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize().skeleton(SkeletonShape.Auto),
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterBottomBlurLayer(
    painter: androidx.compose.ui.graphics.painter.Painter,
    contentScale: ContentScale,
) {
    Image(
        painter = painter,
        contentDescription = null,
        contentScale = contentScale,
        modifier =
            Modifier
                .fillMaxSize()
                .blur(radius = 18.dp)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush =
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.4f to Color.Transparent,
                                1f to Color.Black,
                            ),
                        blendMode = BlendMode.DstIn,
                    )
                },
    )
}
