package com.pilldev.zenith.ui.components

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.ui.motion.LocalNavAnimatedContentScope
import com.pilldev.zenith.ui.motion.LocalSharedTransitionScope
import com.pilldev.zenith.ui.motion.LocalTransitioningAnimeId
import com.pilldev.zenith.ui.system.SystemStatusManager
import com.pilldev.zenith.ui.theme.zenithMotion

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AnimeGridItem(
    anime: Anime,
    onClick: () -> Unit,
    transitionKey: String,
    posterUrl: String?,
    posterProvider: String = "",
    isLowPerf: Boolean,
    modifier: Modifier = Modifier,
    systemStatusManager: SystemStatusManager? = null,
    isLoading: Boolean = posterUrl == null,
) {
    val sharedTransitionScope = LocalSharedTransitionScope.current
    val animatedContentScope = LocalNavAnimatedContentScope.current

    val finalPosterUrl = posterUrl

    val gridItemClick = remember(onClick) { { onClick() } }

    val isBlurEnabled = com.pilldev.zenith.ui.theme.LocalBlurSettings.current.cards

    val transitioningAnimeId = LocalTransitioningAnimeId.current
    val isCurrentCardTransitioning = transitioningAnimeId == anime.id
    val showDetails =
        animatedContentScope == null ||
            (
                animatedContentScope.transition.currentState == animatedContentScope.transition.targetState &&
                    !animatedContentScope.transition.isRunning
            ) ||
            !isCurrentCardTransitioning

    val motion = MaterialTheme.zenithMotion
    val detailsAlpha by animateFloatAsState(
        targetValue = if (showDetails) 1f else 0f,
        animationSpec = motion.defaultEffects(),
        label = "details_alpha",
    )

    val cardCornerRadius by if (isCurrentCardTransitioning && animatedContentScope != null && !isLowPerf) {
        animatedContentScope.transition.animateDp(
            transitionSpec = { motion.defaultSpatial() },
            label = "grid_item_corner_radius",
        ) { state ->
            when (state) {
                EnterExitState.Visible -> 16.dp
                EnterExitState.PreEnter, EnterExitState.PostExit -> 28.dp
            }
        }
    } else {
        remember { mutableStateOf(16.dp) }
    }
    val cardShape = RoundedCornerShape(cardCornerRadius)

    ZenithGlassCard(
        modifier = modifier.fillMaxWidth(),
        onClick = gridItemClick,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = cardShape,
        systemStatusManager = systemStatusManager,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(ZenithPosterDefaults.ASPECT_RATIO)
                    .clip(cardShape),
        ) {
            ZenithAnimePoster(
                anime = anime,
                posterUrl = finalPosterUrl,
                isLoading = isLoading,
                shape = cardShape,
                enableBottomBlur = isBlurEnabled && !isLowPerf,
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
                                        clipInOverlayDuringTransition = OverlayClip(cardShape),
                                    )
                                }
                            } else {
                                Modifier
                            },
                        ),
            )

            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .alpha(detailsAlpha),
            ) {
                AnimeGridItemOverlay(
                    anime = anime,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }
    }
}

@Composable
public fun AnimeGridItem(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimeGridItem(
        anime = anime,
        onClick = onClick,
        transitionKey = "anime_${anime.id}",
        posterUrl = null,
        posterProvider = "",
        isLowPerf = false,
        modifier = modifier,
    )
}
