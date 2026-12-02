package com.pilldev.zenith.feature.home.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.ui.components.ZenithAnimePoster
import com.pilldev.zenith.ui.components.ZenithPosterDefaults
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalWindowSizeClass
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.ZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.isAtLeastExpandedWidth
import com.pilldev.zenith.ui.layout.isCompactHeight
import com.pilldev.zenith.ui.layout.isMediumWidth
import com.pilldev.zenith.ui.motion.LocalNavAnimatedContentScope
import com.pilldev.zenith.ui.motion.LocalSharedTransitionScope
import com.pilldev.zenith.ui.motion.LocalTransitioningAnimeId
import com.pilldev.zenith.ui.theme.DynamicPosterTheme
import com.pilldev.zenith.ui.theme.PaletteExtractor
import com.pilldev.zenith.ui.theme.zenithMotion

internal fun heroBannerHeight(
    isCompactHeight: Boolean,
    widthSizeClass: ZenithWidthSizeClass,
): Dp =
    when {
        isCompactHeight -> 240.dp
        widthSizeClass.isAtLeastExpandedWidth -> 410.dp
        widthSizeClass.isMediumWidth -> 420.dp
        else -> 480.dp
    }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
public fun HeroBanner(
    anime: Anime,
    posterUrl: String?,
    heroColor: Color?,
    onUpdateHeroColor: (String, Color) -> Unit,
    onClick: (Anime) -> Unit,
    isLowPerf: Boolean,
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
    isImmersiveEnabled: Boolean = true,
) {
    val sharedTransitionScope = LocalSharedTransitionScope.current
    val animatedContentScope = LocalNavAnimatedContentScope.current
    val transitionKey = "hero_${anime.id}"

    val finalPosterUrl = posterUrl
    val heroClick = remember(anime, onClick) { { onClick(anime) } }
    val motion = MaterialTheme.zenithMotion

    val transitioningAnimeId = LocalTransitioningAnimeId.current
    val isCurrentCardTransitioning = transitioningAnimeId == anime.id
    val showDetails =
        animatedContentScope == null ||
            (
                animatedContentScope.transition.currentState == animatedContentScope.transition.targetState &&
                    !animatedContentScope.transition.isRunning
            ) ||
            !isCurrentCardTransitioning

    val detailsAlpha by animateFloatAsState(
        targetValue = if (showDetails) 1f else 0f,
        animationSpec = motion.defaultEffects(),
        label = "details_alpha",
    )

    val windowSizeClass = LocalWindowSizeClass.current
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val isCompactHeight = windowSizeClass.isCompactHeight
    val isExpanded = widthSizeClass.isAtLeastExpandedWidth

    val baseHeight = heroBannerHeight(isCompactHeight = isCompactHeight, widthSizeClass = widthSizeClass)
    val bannerHeight by animateDpAsState(
        targetValue = baseHeight + topPadding,
        animationSpec = motion.defaultSpatial(),
        label = "hero_banner_height",
    )
    val backdropInteractionSource = remember { MutableInteractionSource() }

    val horizontalPadding by animateDpAsState(
        targetValue = widthSizeClass.horizontalMargin,
        animationSpec = motion.defaultSpatial(),
        label = "hero_horizontal_padding",
    )

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .height(bannerHeight),
    ) {
        val expandedPosterHeight = (bannerHeight - (topPadding + 20.dp) - 24.dp).coerceAtLeast(160.dp)
        val expandedPosterWidth = expandedPosterHeight * ZenithPosterDefaults.ASPECT_RATIO

        val posterWidth by animateDpAsState(
            targetValue = if (isExpanded) expandedPosterWidth else maxWidth,
            animationSpec = motion.defaultSpatial(),
            label = "hero_poster_width",
        )
        val posterHeight by animateDpAsState(
            targetValue = if (isExpanded) expandedPosterHeight else bannerHeight,
            animationSpec = motion.defaultSpatial(),
            label = "hero_poster_height",
        )
        val posterStart by animateDpAsState(
            targetValue = if (isExpanded) horizontalPadding else 0.dp,
            animationSpec = motion.defaultSpatial(),
            label = "hero_poster_start",
        )
        val posterTop by animateDpAsState(
            targetValue = if (isExpanded) topPadding + 20.dp else 0.dp,
            animationSpec = motion.defaultSpatial(),
            label = "hero_poster_top",
        )
        val posterCorner by animateDpAsState(
            targetValue = if (isExpanded) 20.dp else 0.dp,
            animationSpec = motion.defaultSpatial(),
            label = "hero_poster_corner",
        )
        val posterElevation by animateDpAsState(
            targetValue = if (isExpanded) 16.dp else 0.dp,
            animationSpec = motion.defaultSpatial(),
            label = "hero_poster_elevation",
        )
        val overlayStart by animateDpAsState(
            targetValue = if (isExpanded) horizontalPadding + expandedPosterWidth + 32.dp else 0.dp,
            animationSpec = motion.defaultSpatial(),
            label = "hero_overlay_start",
        )
        val overlayEnd by animateDpAsState(
            targetValue = if (isExpanded) horizontalPadding else 0.dp,
            animationSpec = motion.defaultSpatial(),
            label = "hero_overlay_end",
        )
        val overlayTop by animateDpAsState(
            targetValue = if (isExpanded) topPadding + 20.dp else 0.dp,
            animationSpec = motion.defaultSpatial(),
            label = "hero_overlay_top",
        )
        val overlayBottom by animateDpAsState(
            targetValue = if (isExpanded) 24.dp else 0.dp,
            animationSpec = motion.defaultSpatial(),
            label = "hero_overlay_bottom",
        )
        val overlayVerticalBias by animateFloatAsState(
            targetValue = if (isExpanded) 0f else 1f,
            animationSpec = motion.defaultSpatial(),
            label = "hero_overlay_vertical_bias",
        )
        val ambientAlpha by animateFloatAsState(
            targetValue = if (isExpanded) 0.50f else 0f,
            animationSpec = motion.defaultEffects(),
            label = "hero_ambient_alpha",
        )
        val splitScrimAlpha by animateFloatAsState(
            targetValue = if (isExpanded) 1f else 0f,
            animationSpec = motion.defaultEffects(),
            label = "hero_split_scrim_alpha",
        )
        val fullBleedScrimAlpha = (1f - splitScrimAlpha).coerceIn(0f, 1f)

        // Ambient blurred backdrop + atmospheric scrim (drawn BEHIND the split poster card so the poster stays crisp)
        if (ambientAlpha > 0.01f) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .focusProperties { canFocus = false }
                        .then(if (!isLowPerf) Modifier.blur(28.dp) else Modifier)
                        .graphicsLayer { alpha = ambientAlpha },
            ) {
                ZenithAnimePoster(
                    anime = anime,
                    posterUrl = finalPosterUrl,
                    shape = RectangleShape,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        if (splitScrimAlpha > 0.01f) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = detailsAlpha * splitScrimAlpha }
                        .background(
                            Brush.verticalGradient(
                                colorStops =
                                    arrayOf(
                                        0.00f to MaterialTheme.colorScheme.background.copy(alpha = 0.22f),
                                        0.55f to MaterialTheme.colorScheme.background.copy(alpha = 0.58f),
                                        0.85f to MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                                        1.00f to MaterialTheme.colorScheme.background,
                                    ),
                            ),
                        ).background(
                            Brush.horizontalGradient(
                                colorStops =
                                    arrayOf(
                                        0.00f to MaterialTheme.colorScheme.background.copy(alpha = 0.25f),
                                        0.30f to MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                                        0.65f to MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                                        1.00f to MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                                    ),
                            ),
                        ),
            )
        }

        // Single persistent hero poster that smoothly morphs size, position, corner radius, and elevation
        val posterShape = RoundedCornerShape(posterCorner.coerceAtLeast(0.dp))
        Box(
            modifier =
                Modifier
                    .offset(x = posterStart, y = posterTop)
                    .size(width = posterWidth.coerceAtLeast(0.dp), height = posterHeight.coerceAtLeast(0.dp))
                    .shadow(elevation = posterElevation.coerceAtLeast(0.dp), shape = posterShape, clip = false)
                    .clip(posterShape)
                    .focusProperties { canFocus = false }
                    .zenithPointerHand()
                    .clickable(
                        interactionSource = backdropInteractionSource,
                        indication = LocalIndication.current,
                        onClick = heroClick,
                    ),
        ) {
            ZenithAnimePoster(
                anime = anime,
                posterUrl = finalPosterUrl,
                shape = posterShape,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (sharedTransitionScope != null && animatedContentScope != null && !isLowPerf) {
                                with(sharedTransitionScope) {
                                    Modifier.sharedBounds(
                                        rememberSharedContentState(key = transitionKey),
                                        animatedVisibilityScope = animatedContentScope,
                                        boundsTransform = { _, _ -> motion.defaultSpatial() },
                                        resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Crop),
                                        clipInOverlayDuringTransition = OverlayClip(posterShape),
                                    )
                                }
                            } else {
                                Modifier
                            },
                        ),
                onSuccess = { state ->
                    if (heroColor == null && finalPosterUrl != null) {
                        val color = PaletteExtractor.extractPalette(state.result.image)
                        if (color != null) {
                            onUpdateHeroColor(finalPosterUrl, color)
                        }
                    }
                },
            )
        }

        // Full-bleed bottom scrim only active when NOT in split Expanded+ mode
        if (fullBleedScrimAlpha > 0.01f) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = detailsAlpha * fullBleedScrimAlpha }
                        .background(
                            Brush.verticalGradient(
                                colorStops =
                                    arrayOf(
                                        0.00f to Color.Transparent,
                                        0.30f to Color.Transparent,
                                        0.58f to MaterialTheme.colorScheme.background.copy(alpha = 0.62f),
                                        0.82f to MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                                        1.00f to MaterialTheme.colorScheme.background,
                                    ),
                            ),
                        ),
            )
        }

        DynamicPosterTheme(
            seedColor = if (isImmersiveEnabled) heroColor else null,
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(
                            start = overlayStart.coerceAtLeast(0.dp),
                            end = overlayEnd.coerceAtLeast(0.dp),
                            top = overlayTop.coerceAtLeast(0.dp),
                            bottom = overlayBottom.coerceAtLeast(0.dp),
                        ).graphicsLayer { alpha = detailsAlpha },
            ) {
                HeroBannerOverlay(
                    anime = anime,
                    onClick = heroClick,
                    useSplitLayout = isExpanded,
                    modifier = Modifier.align(BiasAlignment(horizontalBias = -1f, verticalBias = overlayVerticalBias)),
                )
            }
        }
    }
}
