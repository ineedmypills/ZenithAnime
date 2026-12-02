package com.pilldev.zenith.feature.details.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.SeedHealthGreenContainer
import com.pilldev.zenith.ui.theme.SeedHealthGreenContent
import com.pilldev.zenith.ui.theme.SeedHealthRedContainer
import com.pilldev.zenith.ui.theme.SeedHealthRedContent
import com.pilldev.zenith.ui.theme.SeedHealthYellowContainer
import com.pilldev.zenith.ui.theme.SeedHealthYellowContent
import com.pilldev.zenith.ui.theme.zenithMotion
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.episodes_in_release
import zenith.core.ui.generated.resources.seeds_short
import zenith.core.ui.generated.resources.torrent_releases_empty
import zenith.core.ui.generated.resources.torrent_releases_loading
import zenith.core.ui.generated.resources.torrent_releases_title

@Composable
internal fun DetailsTorrentReleasesSection(
    anime: Anime,
    releases: ImmutableList<VideoSource>,
    selectedRelease: VideoSource?,
    isLoading: Boolean,
    onSelectRelease: (VideoSource?) -> Unit,
    onPlayEpisode: (Anime, Int, VideoSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.torrent_releases_title),
                style = MaterialTheme.typography.titleMedium,
            )
            if (releases.isNotEmpty()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = releases.size.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (isLoading) {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = stringResource(Res.string.torrent_releases_loading),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else if (releases.isEmpty()) {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(Res.string.torrent_releases_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            releases.forEach { release ->
                val isSelected = selectedRelease == release
                TorrentReleaseItemCard(
                    anime = anime,
                    release = release,
                    isSelected = isSelected,
                    onCardClick = { onSelectRelease(if (isSelected) null else release) },
                    onPlayEpisode = { epNum -> onPlayEpisode(anime, epNum, release) },
                )
            }
        }
    }
}

@Composable
private fun TorrentReleaseItemCard(
    anime: Anime,
    release: VideoSource,
    isSelected: Boolean,
    onCardClick: () -> Unit,
    onPlayEpisode: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = MaterialTheme.shapes.medium
    val cardInteraction = remember { MutableInteractionSource() }
    val motion = MaterialTheme.zenithMotion
    ElevatedCard(
        shape = cardShape,
        modifier = modifier
            .fillMaxWidth()
            .zenithFocusRing(
                shape = cardShape,
                interactionSource = cardInteraction,
                focusable = false,
            ).clip(cardShape)
            .zenithPointerHand()
            .clickable(
                interactionSource = cardInteraction,
                indication = ripple(),
                onClick = onCardClick,
            ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = release.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = if (isSelected) 4 else 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SeedHealthBadge(seeders = release.seeders ?: 0)

                val quality = release.quality
                if (quality != null) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = quality,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                val formattedSize = formatFileSize(release.size)
                if (formattedSize != null) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Text(
                            text = formattedSize,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                if (release.translationName.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = release.translationName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isSelected,
                enter = expandVertically(motion.defaultSpatial()) + fadeIn(motion.defaultEffects()),
                exit = shrinkVertically(motion.defaultSpatial()) + fadeOut(motion.fastEffects()),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.episodes_in_release, release.episodes.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (release.episodes.isEmpty()) {
                            val epInteraction = remember { MutableInteractionSource() }
                            FilledTonalButton(
                                onClick = { onPlayEpisode(1) },
                                interactionSource = epInteraction,
                                modifier =
                                    Modifier
                                        .zenithPointerHand()
                                        .zenithFocusRing(
                                            shape = CircleShape,
                                            interactionSource = epInteraction,
                                            focusable = false,
                                        ),
                            ) {
                                Text(
                                    text = "1",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        } else {
                            release.episodes.forEach { episode ->
                                val epInteraction = remember { MutableInteractionSource() }
                                FilledTonalButton(
                                    onClick = { onPlayEpisode(episode.number) },
                                    interactionSource = epInteraction,
                                    modifier =
                                        Modifier
                                            .zenithPointerHand()
                                            .zenithFocusRing(
                                                shape = CircleShape,
                                                interactionSource = epInteraction,
                                                focusable = false,
                                            ),
                                ) {
                                    Text(
                                        text = "${episode.number}",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeedHealthBadge(
    seeders: Int,
    modifier: Modifier = Modifier,
) {
    val (containerColor, contentColor) = when {
        seeders > 20 -> SeedHealthGreenContainer to SeedHealthGreenContent
        seeders >= 5 -> SeedHealthYellowContainer to SeedHealthYellowContent
        else -> SeedHealthRedContainer to SeedHealthRedContent
    }

    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = containerColor,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudDownload,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = stringResource(Res.string.seeds_short, seeders),
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
            )
        }
    }
}

private fun formatFileSize(bytes: Long?): String? {
    if (bytes == null || bytes <= 0L) return null
    val gb = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
    if (gb >= 1.0) {
        val rounded = (gb * 10).toLong() / 10.0
        return "$rounded GB"
    }
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return "${mb.toLong()} MB"
}
