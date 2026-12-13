package com.pilldev.zenith.feature.details.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.ui.components.ZenithAnimePoster
import com.pilldev.zenith.ui.components.ZenithPosterDefaults
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalWindowSizeClass
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.isCompactHeight
import com.pilldev.zenith.ui.motion.LocalNavAnimatedContentScope
import com.pilldev.zenith.ui.motion.LocalSharedTransitionScope
import com.pilldev.zenith.ui.theme.PaletteExtractor
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.back_content_description
import zenith.core.ui.generated.resources.share_content_description

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
public fun DetailsHeroHeader(
    scrollValue: () -> Int,
    displayPoster: String?,
    animeId: Int,
    animeName: String,
    transitionKey: String?,
    detailPrimary: Color,
    isLowPerf: Boolean,
    onBack: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
    posterModifier: Modifier = Modifier,
    onPosterClick: () -> Unit = {},
    onPosterBoundsChanged: (Rect) -> Unit = {},
    onUpdateImmersiveColor: ((String, Color) -> Unit)? = null,
) {
    val sharedTransitionScope = LocalSharedTransitionScope.current
    val animatedContentScope = LocalNavAnimatedContentScope.current
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val windowSizeClass = LocalWindowSizeClass.current
    val viewportHeight = LocalDetailsViewportHeight.current
    val isShortHeight = shouldUseShortHeightDetailsLayout(viewportHeight, windowSizeClass.isCompactHeight)
    val heroHeight = calculateHeroHeaderHeight(viewportHeight, isShortHeight)
    val posterHeight = calculateHeroPosterHeight(heroHeight, isShortHeight)
    val motion = MaterialTheme.zenithMotion
    val spatialBoundsSpec = motion.defaultSpatial<Rect>()

    Box(modifier = modifier.fillMaxWidth().height(heroHeight)) {
        AsyncImage(
            model = displayPoster,
            contentDescription = null,
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (!isLowPerf) {
                            alpha = 1f - (scrollValue() / 1200f).coerceIn(0f, 0.7f)
                        }
                    }.then(if (!isLowPerf) Modifier.blur(20.dp) else Modifier),
            contentScale = ContentScale.Crop,
            alpha = 0.5f,
        )
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.8f),
                                    MaterialTheme.colorScheme.background,
                                ),
                            startY = 300f,
                        ),
                    ),
        )

        val density = LocalDensity.current
        val posterShape = MaterialTheme.shapes.extraLarge
        val animeModel = remember(animeId, animeName) { Anime(id = animeId, name = animeName, russian = animeName) }
        val defaultKey = transitionKey ?: "anime_$animeId"
        val posterInteraction = remember { MutableInteractionSource() }

        Box(
            modifier =
                Modifier
                    .align(Alignment.Center)
                    .padding(top = if (isShortHeight) 36.dp else 48.dp, bottom = 12.dp)
                    .height(posterHeight)
                    .aspectRatio(ZenithPosterDefaults.ASPECT_RATIO)
                    .zenithFocusRing(
                        shape = posterShape,
                        interactionSource = posterInteraction,
                        focusable = false,
                    ).graphicsLayer {
                        shadowElevation = with(density) { if (isLowPerf) 3.dp.toPx() else 12.dp.toPx() }
                        shape = posterShape
                        clip = true
                    }.clip(posterShape)
                    .zenithPointerHand()
                    .clickable(
                        interactionSource = posterInteraction,
                        indication = ripple(),
                        onClick = onPosterClick,
                    ),
        ) {
            ZenithAnimePoster(
                anime = animeModel,
                posterUrl = displayPoster,
                contentScale = ContentScale.Crop,
                shape = posterShape,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { onPosterBoundsChanged(it.boundsInRoot()) }
                        .then(
                            if (sharedTransitionScope != null && animatedContentScope != null && !isLowPerf) {
                                with(sharedTransitionScope) {
                                    Modifier
                                        .sharedBounds(
                                            rememberSharedContentState(key = defaultKey),
                                            animatedVisibilityScope = animatedContentScope,
                                            boundsTransform = { _, _ -> spatialBoundsSpec },
                                            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Crop),
                                            clipInOverlayDuringTransition = OverlayClip(posterShape),
                                        )
                                }
                            } else {
                                Modifier
                            },
                        ).then(posterModifier),
                onSuccess = { state ->
                    if (onUpdateImmersiveColor != null && displayPoster != null) {
                        val color = PaletteExtractor.extractPalette(state.result.image)
                        if (color != null) {
                            onUpdateImmersiveColor.invoke(displayPoster, color)
                        }
                    }
                },
            )
        }

        val backInteraction = remember { MutableInteractionSource() }
        val shareInteraction = remember { MutableInteractionSource() }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(
                        horizontal = widthSizeClass.horizontalMargin,
                        vertical = 8.dp,
                    ).then(
                        if (sharedTransitionScope != null && animatedContentScope != null && !isLowPerf) {
                            with(sharedTransitionScope) {
                                Modifier.renderInSharedTransitionScopeOverlay(
                                    zIndexInOverlay = 10f,
                                )
                            }
                        } else {
                            Modifier
                        },
                    ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val backLabel = stringResource(Res.string.back_content_description)
            ZenithTooltip(text = backLabel) {
                IconButton(
                    onClick = onBack,
                    interactionSource = backInteraction,
                    colors =
                        IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    modifier =
                        Modifier
                            .zenithPointerHand()
                            .zenithFocusRing(
                                shape = CircleShape,
                                interactionSource = backInteraction,
                                focusable = false,
                            ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = backLabel,
                    )
                }
            }
            val shareLabel = stringResource(Res.string.share_content_description)
            ZenithTooltip(text = shareLabel) {
                IconButton(
                    onClick = onShareClick,
                    interactionSource = shareInteraction,
                    colors =
                        IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    modifier =
                        Modifier
                            .zenithPointerHand()
                            .zenithFocusRing(
                                shape = CircleShape,
                                interactionSource = shareInteraction,
                                focusable = false,
                            ),
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = shareLabel,
                    )
                }
            }
        }
    }
}

internal fun calculateHeroHeaderHeight(
    viewportHeight: androidx.compose.ui.unit.Dp,
    isShortHeight: Boolean,
): androidx.compose.ui.unit.Dp =
    if (isShortHeight) {
        (viewportHeight * 0.56f).coerceIn(220.dp, 320.dp)
    } else {
        500.dp
    }

internal fun calculateHeroPosterHeight(
    heroHeight: androidx.compose.ui.unit.Dp,
    isShortHeight: Boolean,
): androidx.compose.ui.unit.Dp =
    if (isShortHeight) {
        (heroHeight - 72.dp).coerceIn(148.dp, ZenithPosterDefaults.DetailsPosterHeight)
    } else {
        ZenithPosterDefaults.DetailsPosterHeight
    }
