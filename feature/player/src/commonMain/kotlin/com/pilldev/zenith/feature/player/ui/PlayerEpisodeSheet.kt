package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.preview.FormFactorPreviews
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.ZenithTheme
import dev.chrisbanes.haze.HazeState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_controls_close
import zenith.core.ui.generated.resources.player_episode_format
import zenith.core.ui.generated.resources.player_episode_select_title

@Composable
public fun PlayerEpisodeSheet(
    currentEpisode: Int,
    episodes: ImmutableList<EpisodeSource>,
    totalEpisodes: Int,
    watchedPositions: ImmutableMap<Int, Long>,
    episodeDurations: ImmutableMap<Int, Long>,
    onEpisodeSelected: (Int) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    isPortrait: Boolean = false,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val effectiveCount = maxOf(episodes.size, totalEpisodes).coerceAtLeast(1)
    val episodeNumbers = remember(effectiveCount, searchQuery) {
        val list = if (episodes.isNotEmpty()) episodes.map { it.number } else (1..effectiveCount).toList()
        list.filter { ep ->
            searchQuery.isBlank() || ep.toString().contains(searchQuery.trim())
        }
    }

    val closeInteractionSource = remember { MutableInteractionSource() }

    PlayerAdaptiveSheetContainer(
        isPortrait = isPortrait,
        hazeState = hazeState,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.player_episode_select_title),
                    style = LocalEmphasizedTypography.current.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                val closeDesc = stringResource(Res.string.player_controls_close)
                PlayerTooltipAnchor(tooltipText = closeDesc) {
                    IconButton(
                        onClick = onDismissRequest,
                        interactionSource = closeInteractionSource,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .zenithPointerHand()
                            .zenithFocusRing(
                                shape = CircleShape,
                                interactionSource = closeInteractionSource,
                                focusedScale = 1.15f,
                                focusable = false,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = closeDesc,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = {
                    Text(
                        text = stringResource(Res.string.player_episode_select_title),
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                placeholder = {
                    Text(
                        text = stringResource(Res.string.player_episode_format, currentEpisode),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        val clearSearchDesc = stringResource(Res.string.player_controls_close)
                        ZenithTooltip(text = clearSearchDesc) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .zenithPointerHand(),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = clearSearchDesc,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    null
                },
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                singleLine = true,
            )

            Spacer(modifier = Modifier.height(12.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 64.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize().weight(1f),
            ) {
                items(episodeNumbers, key = { it }) { ep ->
                    val isSelected = ep == currentEpisode
                    val pos = watchedPositions[ep] ?: 0L
                    val dur = episodeDurations[ep] ?: 0L
                    val isWatched = dur > 0L && (pos >= dur - 15000L || pos >= (dur * 0.9).toLong())

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .animateItem()
                            .height(48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(
                                when {
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                                    isWatched -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    else -> MaterialTheme.colorScheme.surfaceContainer
                                },
                            ).zenithPointerHand()
                            .clickable {
                                onEpisodeSelected(ep)
                                onDismissRequest()
                            },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = ep.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            if (isWatched && !isSelected) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@FormFactorPreviews
@Composable
private fun PlayerEpisodeSheetPreview() {
    ZenithTheme {
        PlayerEpisodeSheet(
            currentEpisode = 4,
            episodes = persistentListOf(
                EpisodeSource(number = 1, url = ""),
                EpisodeSource(number = 2, url = ""),
                EpisodeSource(number = 3, url = ""),
                EpisodeSource(number = 4, url = ""),
                EpisodeSource(number = 5, url = ""),
                EpisodeSource(number = 6, url = ""),
            ),
            totalEpisodes = 12,
            watchedPositions = persistentMapOf(1 to 1_380_000L, 2 to 1_390_000L),
            episodeDurations = persistentMapOf(1 to 1_400_000L, 2 to 1_400_000L),
            onEpisodeSelected = {},
            onDismissRequest = {},
        )
    }
}
