package com.pilldev.zenith.feature.home.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.ui.components.ZenithBadge
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.isAtLeastExpandedWidth
import com.pilldev.zenith.ui.layout.isAtLeastMediumWidth
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.action_details
import zenith.core.ui.generated.resources.action_watch
import zenith.core.ui.generated.resources.episodes_count_format
import zenith.core.ui.generated.resources.kind_movie
import zenith.core.ui.generated.resources.kind_music
import zenith.core.ui.generated.resources.kind_ona
import zenith.core.ui.generated.resources.kind_ova
import zenith.core.ui.generated.resources.kind_special
import zenith.core.ui.generated.resources.kind_tv
import zenith.core.ui.generated.resources.soon

private val BbCodeRegex = Regex("\\[/?[a-zA-Z0-9_-]+(=[^\\]]+)?\\]")

@Composable
public fun HeroBannerOverlay(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useSplitLayout: Boolean = false,
) {
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val motion = MaterialTheme.zenithMotion
    val isExpanded = widthSizeClass.isAtLeastExpandedWidth
    val showDetailsButton = widthSizeClass.isAtLeastMediumWidth
    val targetPadding =
        when {
            useSplitLayout -> 0.dp
            isExpanded -> 36.dp
            else -> widthSizeClass.horizontalMargin
        }
    val contentPadding by animateDpAsState(
        targetValue = targetPadding,
        animationSpec = motion.defaultSpatial(),
        label = "hero_overlay_padding",
    )

    Column(
        modifier = modifier.padding(contentPadding.coerceAtLeast(0.dp)),
    ) {
        AnimatedContent(
            targetState = anime.russian ?: anime.name,
            transitionSpec = {
                (slideInVertically(motion.defaultSpatial()) { it / 2 } + fadeIn(motion.defaultEffects()))
                    .togetherWith(slideOutVertically(motion.defaultSpatial()) { -it / 2 } + fadeOut(motion.defaultEffects()))
                    .using(SizeTransform(clip = false))
            },
            label = "HeroBannerTitleTransition",
        ) { title ->
            Text(
                text = title,
                style =
                    if (isExpanded) {
                        LocalEmphasizedTypography.current.headlineLarge
                    } else {
                        LocalEmphasizedTypography.current.headlineMedium
                    },
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 640.dp),
            )
        }

        val secondaryTitle =
            remember(anime.russian, anime.name) {
                anime.name.takeIf { !anime.russian.isNullOrBlank() && !it.equals(anime.russian, ignoreCase = true) }
            }
        AnimatedVisibility(
            visible = isExpanded && secondaryTitle != null,
            enter = expandVertically(motion.defaultSpatial()) + fadeIn(motion.defaultEffects()),
            exit = shrinkVertically(motion.defaultSpatial()) + fadeOut(motion.defaultEffects()),
        ) {
            Column {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = secondaryTitle.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 580.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            com.pilldev.zenith.ui.components.formatAnimeScore(anime.score)?.let { score ->
                ZenithBadge(
                    text = score,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            val localizedKind =
                when (anime.kind?.lowercase()) {
                    "tv" -> stringResource(Res.string.kind_tv)
                    "movie" -> stringResource(Res.string.kind_movie)
                    "ova" -> stringResource(Res.string.kind_ova)
                    "ona" -> stringResource(Res.string.kind_ona)
                    "special" -> stringResource(Res.string.kind_special)
                    "music" -> stringResource(Res.string.kind_music)
                    else -> anime.kind ?: ""
                }
            val episodesText =
                if (anime.status == "anons") {
                    stringResource(Res.string.soon)
                } else if (anime.episodes > 0) {
                    stringResource(Res.string.episodes_count_format, anime.episodes)
                } else {
                    null
                }
            val metaLine =
                listOfNotNull(
                    localizedKind.takeIf { it.isNotEmpty() },
                    episodesText,
                ).joinToString(" • ")
            if (metaLine.isNotEmpty()) {
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        val genresList = anime.genres.orEmpty()
        AnimatedVisibility(
            visible = isExpanded && genresList.isNotEmpty(),
            enter = expandVertically(motion.defaultSpatial()) + fadeIn(motion.defaultEffects()),
            exit = shrinkVertically(motion.defaultSpatial()) + fadeOut(motion.defaultEffects()),
        ) {
            Column {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = genresList.take(4).joinToString(" • ") { it.russian ?: it.name },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 720.dp),
                )
            }
        }

        val cleanDescription =
            remember(anime.description) {
                anime.description?.replace(BbCodeRegex, "")?.trim() ?: ""
            }
        AnimatedVisibility(
            visible = isExpanded && cleanDescription.isNotEmpty(),
            enter = expandVertically(motion.defaultSpatial()) + fadeIn(motion.defaultEffects()),
            exit = shrinkVertically(motion.defaultSpatial()) + fadeOut(motion.defaultEffects()),
        ) {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = cleanDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 720.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(if (isExpanded) 20.dp else 28.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val watchInteractionSource = remember { MutableInteractionSource() }
            Button(
                onClick = onClick,
                shape = CircleShape,
                interactionSource = watchInteractionSource,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                modifier =
                    Modifier
                        .heightIn(min = 44.dp)
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = CircleShape,
                            interactionSource = watchInteractionSource,
                            focusable = false,
                        ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(Res.string.action_watch),
                        style = LocalEmphasizedTypography.current.labelLarge,
                    )
                }
            }

            AnimatedVisibility(
                visible = showDetailsButton,
                enter = expandHorizontally(motion.defaultSpatial(), expandFrom = Alignment.Start) + fadeIn(motion.defaultEffects()),
                exit = shrinkHorizontally(motion.defaultSpatial(), shrinkTowards = Alignment.Start) + fadeOut(motion.defaultEffects()),
            ) {
                val detailsInteractionSource = remember { MutableInteractionSource() }
                FilledTonalButton(
                    onClick = onClick,
                    shape = CircleShape,
                    interactionSource = detailsInteractionSource,
                    colors =
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                    modifier =
                        Modifier
                            .heightIn(min = 44.dp)
                            .zenithPointerHand()
                            .zenithFocusRing(
                                shape = CircleShape,
                                interactionSource = detailsInteractionSource,
                                focusable = false,
                            ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(Res.string.action_details),
                            style = LocalEmphasizedTypography.current.labelLarge,
                        )
                    }
                }
            }
        }
    }
}
