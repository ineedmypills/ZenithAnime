package com.pilldev.zenith.feature.home.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.ui.components.ZenithAnimePoster
import com.pilldev.zenith.ui.components.ZenithPosterDefaults
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.isAtLeastExpandedWidth
import com.pilldev.zenith.ui.layout.isMediumWidth
import com.pilldev.zenith.ui.motion.LocalNavAnimatedContentScope
import com.pilldev.zenith.ui.motion.LocalSharedTransitionScope
import com.pilldev.zenith.ui.theme.zenithMotion

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
public fun AnimeCardSmall(
    anime: Anime,
    posterUrl: String?,
    posterProvider: String = "",
    onClick: (Anime) -> Unit,
    isLowPerf: Boolean,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
) {
    val sharedTransitionScope = LocalSharedTransitionScope.current
    val animatedContentScope = LocalNavAnimatedContentScope.current
    val transitionKey = remember(anime.id) { "trending_${anime.id}" }

    val finalUrl = posterUrl ?: anime.displayPoster
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val motion = MaterialTheme.zenithMotion
    val targetCardWidth =
        when {
            widthSizeClass.isAtLeastExpandedWidth -> 180.dp
            widthSizeClass.isMediumWidth -> 160.dp
            else -> ZenithPosterDefaults.SmallCardWidth
        }
    val cardWidth by animateDpAsState(
        targetValue = targetCardWidth,
        animationSpec = motion.defaultSpatial(),
        label = "anime_card_small_width",
    )
    val cardShape = MaterialTheme.shapes.large
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier =
            modifier
                .width(cardWidth)
                .zenithFocusRing(
                    shape = cardShape,
                    interactionSource = interactionSource,
                    focusable = false,
                ).clip(cardShape)
                .zenithPointerHand()
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = remember(anime, onClick) { { onClick(anime) } },
                ).padding(bottom = 4.dp),
    ) {
        ZenithAnimePoster(
            anime = anime,
            posterUrl = finalUrl,
            isLoading = isLoading,
            shape = cardShape,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(ZenithPosterDefaults.ASPECT_RATIO)
                    .then(
                        if (sharedTransitionScope != null && animatedContentScope != null && !isLowPerf) {
                            with(sharedTransitionScope) {
                                Modifier
                                    .sharedBounds(
                                        rememberSharedContentState(key = transitionKey),
                                        animatedVisibilityScope = animatedContentScope,
                                        boundsTransform = { _, _ -> motion.defaultSpatial() },
                                        resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Crop),
                                        clipInOverlayDuringTransition = OverlayClip(cardShape),
                                    ).clip(cardShape)
                            }
                        } else {
                            Modifier
                        },
                    ),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = anime.russian ?: anime.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
