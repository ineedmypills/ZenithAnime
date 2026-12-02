package com.pilldev.zenith.feature.details.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.pilldev.zenith.domain.model.DownloadItem
import com.pilldev.zenith.domain.model.DownloadStatus
import com.pilldev.zenith.domain.model.DubbingStudio
import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.ZenithWidthSizeClass
import com.pilldev.zenith.ui.theme.nestedCornerShape
import com.pilldev.zenith.ui.theme.zenithMotion
import com.pilldev.zenith.ui.theme.zenithShapes
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.content_desc_collapse
import zenith.core.ui.generated.resources.content_desc_expand
import zenith.core.ui.generated.resources.no_cover
import zenith.core.ui.generated.resources.season_episodes_selected_format

internal data class SeasonItem(
    val id: Int,
    val name: String,
    val russian: String?,
    val poster: String?,
    val relation: String,
)

@Composable
internal fun SeasonCard(
    season: SeasonItem,
    expanded: Boolean,
    onExpandToggle: () -> Unit,
    sources: List<VideoSource>,
    isLoading: Boolean,
    selectedVoiceover: String?,
    onVoiceoverSelect: (String) -> Unit,
    selectedQuality: String?,
    onQualitySelect: (String) -> Unit,
    episodes: List<EpisodeSource>,
    checkedEpisodes: Map<String, Boolean>,
    onEpisodeCheck: (Int, Boolean) -> Unit,
    allDownloads: List<DownloadItem>,
    onCancelDownload: (Int) -> Unit,
    primaryColor: Color,
    balancedStudios: Map<String, List<DubbingStudio>> = emptyMap(),
) {
    val seasonCheckedCount = episodes.count { checkedEpisodes["${season.id}-${it.number}"] == true }
    val seasonCheckState =
        when {
            seasonCheckedCount == 0 -> ToggleableState.Off
            seasonCheckedCount == episodes.size -> ToggleableState.On
            else -> ToggleableState.Indeterminate
        }

    val motion = MaterialTheme.zenithMotion
    val cardShape = MaterialTheme.zenithShapes.largeIncreased
    val posterShape = nestedCornerShape(outerRadius = 20.dp, padding = 12.dp)
    val widthSizeClass = LocalZenithWidthSizeClass.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = primaryColor,
                    trackColor = MaterialTheme.colorScheme.secondaryContainer,
                    strokeCap = StrokeCap.Round,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val checkboxInteraction = remember { MutableInteractionSource() }
                    TriStateCheckbox(
                        state = seasonCheckState,
                        interactionSource = checkboxInteraction,
                        onClick = {
                            val target = seasonCheckState != ToggleableState.On
                            episodes.forEach { ep ->
                                onEpisodeCheck(ep.number, target)
                            }
                        },
                        modifier =
                            Modifier
                                .minimumInteractiveComponentSize()
                                .zenithPointerHand()
                                .zenithFocusRing(
                                    shape = CircleShape,
                                    interactionSource = checkboxInteraction,
                                    focusable = false,
                                ),
                    )

                    val headerInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier =
                            Modifier
                                .weight(1f)
                                .zenithFocusRing(
                                    shape = posterShape,
                                    interactionSource = headerInteraction,
                                    focusable = false,
                                ).clip(posterShape)
                                .zenithPointerHand()
                                .clickable(
                                    interactionSource = headerInteraction,
                                    indication = ripple(),
                                    onClick = onExpandToggle,
                                ).padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val fallbackPainter = painterResource(Res.drawable.no_cover)
                        AsyncImage(
                            model = season.poster,
                            contentDescription = null,
                            error = fallbackPainter,
                            fallback = fallbackPainter,
                            modifier =
                                Modifier
                                    .size(50.dp, 75.dp)
                                    .clip(posterShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentScale = ContentScale.Crop,
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = season.russian ?: season.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = season.relation,
                                style = MaterialTheme.typography.labelSmall,
                                color = primaryColor,
                            )
                            if (episodes.isNotEmpty()) {
                                Text(
                                    text =
                                        stringResource(
                                            Res.string.season_episodes_selected_format,
                                            episodes.size,
                                            seasonCheckedCount,
                                        ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            val seasonDownloads =
                                remember(allDownloads, season.id) {
                                    allDownloads.filter {
                                        it.mediaId.value == season.id.toString() &&
                                            (
                                                it.status == DownloadStatus.DOWNLOADING ||
                                                    it.status == DownloadStatus.PENDING ||
                                                    it.status == DownloadStatus.COMPLETED
                                            )
                                    }
                                }
                            val isSeasonDownloading =
                                remember(seasonDownloads) {
                                    seasonDownloads.any { it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.PENDING }
                                }
                            if (isSeasonDownloading) {
                                val overallSeasonProgress =
                                    remember(seasonDownloads) {
                                        seasonDownloads.map { it.progress }.average().toFloat()
                                    }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    LinearProgressIndicator(
                                        progress = { overallSeasonProgress },
                                        color = primaryColor,
                                        trackColor = MaterialTheme.colorScheme.secondaryContainer,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier.weight(1f).height(6.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${(overallSeasonProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primaryColor,
                                    )
                                }
                            }
                        }
                    }

                    val expandInteraction = remember { MutableInteractionSource() }
                    val expandLabel =
                        stringResource(
                            if (expanded) {
                                Res.string.content_desc_collapse
                            } else {
                                Res.string.content_desc_expand
                            },
                        )
                    ZenithTooltip(text = expandLabel) {
                        IconButton(
                            onClick = onExpandToggle,
                            enabled = !isLoading,
                            interactionSource = expandInteraction,
                            modifier =
                                Modifier
                                    .size(48.dp)
                                    .zenithPointerHand(enabled = !isLoading)
                                    .zenithFocusRing(
                                        shape = CircleShape,
                                        interactionSource = expandInteraction,
                                        focusable = false,
                                    ),
                        ) {
                            Icon(
                                imageVector =
                                    if (expanded) {
                                        Icons.Default.KeyboardArrowUp
                                    } else {
                                        Icons.Default.KeyboardArrowDown
                                    },
                                contentDescription = expandLabel,
                            )
                        }
                    }
                }

                Box(modifier = Modifier.padding(start = 48.dp)) {
                    SeasonHeaderSelectors(
                        sources = sources,
                        isLoading = isLoading,
                        selectedVoiceover = selectedVoiceover,
                        onVoiceoverSelect = onVoiceoverSelect,
                        selectedQuality = selectedQuality,
                        onQualitySelect = onQualitySelect,
                        balancedStudios = balancedStudios,
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded && !isLoading,
                enter =
                    expandVertically(motion.defaultSpatial()) +
                        fadeIn(motion.fastEffects()),
                exit =
                    shrinkVertically(motion.defaultSpatial()) +
                        fadeOut(motion.fastEffects()),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 16.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    val columns = resolveSeasonEpisodeColumns(widthSizeClass)
                    val chunks = episodes.chunked(columns)
                    chunks.forEach { chunk ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            chunk.forEach { ep ->
                                val isChecked = checkedEpisodes["${season.id}-${ep.number}"] == true
                                val activeDownload =
                                    allDownloads.find {
                                        it.mediaId.value == season.id.toString() && it.episodeNumber == ep.number
                                    }
                                Box(modifier = Modifier.weight(1f)) {
                                    EpisodeSelectionChip(
                                        episodeNumber = ep.number,
                                        checked = isChecked,
                                        onCheckedChange = { onEpisodeCheck(ep.number, it) },
                                        download = activeDownload,
                                        onCancelDownload = { onCancelDownload(ep.number) },
                                        primaryColor = primaryColor,
                                    )
                                }
                            }
                            repeat(columns - chunk.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

internal fun resolveSeasonEpisodeColumns(widthSizeClass: ZenithWidthSizeClass): Int = if (widthSizeClass == ZenithWidthSizeClass.Compact) 2 else 3
