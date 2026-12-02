package com.pilldev.zenith.feature.search.ui

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.ui.components.ZenithAnimePoster
import com.pilldev.zenith.ui.components.ZenithBadge
import com.pilldev.zenith.ui.components.ZenithPosterDefaults
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.motion.LocalNavAnimatedContentScope
import com.pilldev.zenith.ui.motion.LocalSharedTransitionScope
import com.pilldev.zenith.ui.motion.LocalTransitioningAnimeId
import com.pilldev.zenith.ui.system.SystemStatusManager
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.nestedCornerRadius
import com.pilldev.zenith.ui.theme.zenithMotion
import com.pilldev.zenith.ui.theme.zenithShapes
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.episodes_count_format
import zenith.core.ui.generated.resources.kind_movie
import zenith.core.ui.generated.resources.kind_ona
import zenith.core.ui.generated.resources.kind_ova
import zenith.core.ui.generated.resources.kind_special
import zenith.core.ui.generated.resources.kind_tv
import zenith.core.ui.generated.resources.soon
import zenith.core.ui.generated.resources.status_ongoing

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
public fun AnimeSearchItem(
    anime: Anime,
    posterUrl: String?,
    transitionKey: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER")
    systemStatusManager: SystemStatusManager? = null,
    isLoading: Boolean = posterUrl == null,
) {
    val sharedTransitionScope = LocalSharedTransitionScope.current
    val animatedContentScope = LocalNavAnimatedContentScope.current
    val transitioningAnimeId = LocalTransitioningAnimeId.current
    val isCurrentCardTransitioning = transitioningAnimeId == anime.id
    val isLowPerf = LocalIsLowPerf.current
    val motion = MaterialTheme.zenithMotion

    val cardOuterRadius = 20.dp
    val cardPadding = 12.dp
    val restingPosterRadius = nestedCornerRadius(outerRadius = cardOuterRadius, padding = cardPadding)
    val cardShape = MaterialTheme.zenithShapes.largeIncreased
    val cardInteraction = remember { MutableInteractionSource() }

    Card(
        onClick = onClick,
        interactionSource = cardInteraction,
        shape = cardShape,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        modifier =
            modifier
                .fillMaxWidth()
                .zenithPointerHand()
                .zenithFocusRing(
                    shape = cardShape,
                    interactionSource = cardInteraction,
                    focusable = false,
                ),
    ) {
        Row(
            modifier = Modifier.padding(cardPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val itemCornerRadius by if (isCurrentCardTransitioning && animatedContentScope != null && !isLowPerf) {
                animatedContentScope.transition.animateDp(
                    transitionSpec = { motion.defaultSpatial() },
                    label = "search_item_corner_radius",
                ) { enterExitState ->
                    when (enterExitState) {
                        EnterExitState.Visible -> restingPosterRadius
                        EnterExitState.PreEnter, EnterExitState.PostExit -> 28.dp
                    }
                }
            } else {
                remember(restingPosterRadius) { mutableStateOf(restingPosterRadius) }
            }
            val itemShape = RoundedCornerShape(itemCornerRadius)

            ZenithAnimePoster(
                anime = anime,
                posterUrl = posterUrl,
                isLoading = isLoading,
                shape = itemShape,
                modifier =
                    Modifier
                        .size(
                            width = ZenithPosterDefaults.SearchThumbnailWidth,
                            height = ZenithPosterDefaults.SearchThumbnailHeight,
                        ).then(
                            if (sharedTransitionScope != null && animatedContentScope != null) {
                                with(sharedTransitionScope) {
                                    Modifier.sharedBounds(
                                        rememberSharedContentState(key = transitionKey),
                                        animatedVisibilityScope = animatedContentScope,
                                        boundsTransform = { _, _ -> motion.defaultSpatial() },
                                        resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Crop),
                                        clipInOverlayDuringTransition = OverlayClip(itemShape),
                                    )
                                }
                            } else {
                                Modifier
                            },
                        ),
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = anime.russian ?: anime.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                anime.name.let { eng ->
                    if (eng != anime.russian) {
                        Text(
                            text = eng,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                anime.score?.let { score ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = score,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                val episodesText =
                    if (anime.status == "ongoing") {
                        stringResource(Res.string.status_ongoing)
                    } else if (anime.status == "anons") {
                        stringResource(Res.string.soon)
                    } else if (anime.episodes > 0) {
                        stringResource(Res.string.episodes_count_format, anime.episodes)
                    } else {
                        val kind = anime.kind ?: ""
                        when (kind.lowercase()) {
                            "tv" -> stringResource(Res.string.kind_tv)
                            "movie" -> stringResource(Res.string.kind_movie)
                            "ova" -> stringResource(Res.string.kind_ova)
                            "ona" -> stringResource(Res.string.kind_ona)
                            "special" -> stringResource(Res.string.kind_special)
                            else -> kind
                        }
                    }
                if (episodesText.isNotBlank()) {
                    ZenithBadge(
                        text = episodesText,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}
