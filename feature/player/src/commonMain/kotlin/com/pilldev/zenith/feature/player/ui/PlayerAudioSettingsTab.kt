package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.TranslationGroup
import com.pilldev.zenith.domain.model.TranslationType
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.components.DubbingStudioLogo
import com.pilldev.zenith.ui.components.DubbingStudioLogos
import com.pilldev.zenith.ui.components.zenithFocusRing
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.episodes_count_format
import zenith.core.ui.generated.resources.player_audio_detecting_tracks
import zenith.core.ui.generated.resources.player_audio_effects_title
import zenith.core.ui.generated.resources.player_audio_embedded_tracks_title
import zenith.core.ui.generated.resources.player_audio_normalization_desc
import zenith.core.ui.generated.resources.player_audio_normalization_title
import zenith.core.ui.generated.resources.player_audio_section_title
import zenith.core.ui.generated.resources.player_audio_stream_source
import zenith.core.ui.generated.resources.player_audio_subtitles_count_format
import zenith.core.ui.generated.resources.player_audio_subtitles_not_found
import zenith.core.ui.generated.resources.player_audio_tag_dub
import zenith.core.ui.generated.resources.player_audio_tag_original
import zenith.core.ui.generated.resources.player_audio_tag_subtitles
import zenith.core.ui.generated.resources.player_audio_tag_voiceover
import zenith.core.ui.generated.resources.player_audio_track_format
import zenith.core.ui.generated.resources.player_audio_voiceover_count_format
import zenith.core.ui.generated.resources.player_audio_voiceover_not_found

@Composable
internal fun PlayerAudioSettingsTab(
    component: PlayerComponent,
    state: PlayerStore.State,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val volumeNorm by component.playerSettingsManager.volumeNormalization.collectAsState()
    val audioTracks by component.player.audioTracks.collectAsState()

    val dubGroups = remember(state.translationGroups) {
        state.translationGroups.filter { it.type != TranslationType.SUB }
    }
    val subGroups = remember(state.translationGroups) {
        state.translationGroups.filter { it.type == TranslationType.SUB }
    }

    var selectedTab by remember(state.selectedTranslation) {
        mutableIntStateOf(
            if (state.selectedTranslation?.type == TranslationType.SUB && subGroups.isNotEmpty()) 1 else 0,
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.playbackMode == PlaybackMode.STREAMING) {
            Text(
                text = stringResource(Res.string.player_audio_section_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )

            if (subGroups.isNotEmpty() && dubGroups.isNotEmpty()) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                ) {
                    val dubShape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    val subShape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = dubShape,
                        modifier = Modifier.zenithFocusRing(shape = dubShape, focusable = false),
                        label = {
                            Text(
                                text = stringResource(Res.string.player_audio_voiceover_count_format, dubGroups.size),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = subShape,
                        modifier = Modifier.zenithFocusRing(shape = subShape, focusable = false),
                        label = {
                            Text(
                                text = stringResource(Res.string.player_audio_subtitles_count_format, subGroups.size),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }

            val activeGroups = if (selectedTab == 1 && subGroups.isNotEmpty()) subGroups else dubGroups
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (activeGroups.isEmpty()) {
                        Text(
                            text = if (selectedTab == 1) {
                                stringResource(Res.string.player_audio_subtitles_not_found)
                            } else {
                                stringResource(Res.string.player_audio_voiceover_not_found)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    } else {
                        activeGroups.forEach { group ->
                            TranslationGroupRow(
                                group = group,
                                isSelected = group.name == state.selectedTranslation?.name,
                                selectedPlayer = state.selectedPlayer,
                                onSelectTranslation = {
                                    component.onIntent(
                                        PlayerStore.Intent.SelectTranslation(
                                            translation = group,
                                            currentPositionMs = component.player.currentPosition.value,
                                        ),
                                    )
                                },
                                onSelectPlayer = { player ->
                                    component.onIntent(
                                        PlayerStore.Intent.SelectPlayer(
                                            player = player,
                                            currentPositionMs = component.player.currentPosition.value,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        } else {
            Text(
                text = stringResource(Res.string.player_audio_embedded_tracks_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup()
                        .padding(8.dp),
                ) {
                    if (audioTracks.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.player_audio_detecting_tracks),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp),
                        )
                    } else {
                        audioTracks.forEach { track ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false)
                                    .selectable(
                                        selected = track.isSelected,
                                        role = Role.RadioButton,
                                        onClick = { component.player.selectAudioTrack(track.index) },
                                    ).minimumInteractiveComponentSize()
                                    .padding(vertical = 4.dp, horizontal = 8.dp),
                            ) {
                                RadioButton(
                                    selected = track.isSelected,
                                    onClick = null,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = track.name.ifBlank {
                                        stringResource(Res.string.player_audio_track_format, track.index)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (track.isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = stringResource(Res.string.player_audio_effects_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            shape = MaterialTheme.shapes.medium,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .zenithFocusRing(shape = MaterialTheme.shapes.medium, focusable = false)
                    .toggleable(
                        value = volumeNorm,
                        role = Role.Switch,
                        onValueChange = {
                            component.playerSettingsManager.setVolumeNormalization(it)
                            component.player.updateVolumeNormalization(it)
                        },
                    ).minimumInteractiveComponentSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.player_audio_normalization_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(Res.string.player_audio_normalization_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Switch(
                    checked = volumeNorm,
                    onCheckedChange = null,
                )
            }
        }
    }
}

@Composable
private fun TranslationGroupRow(
    group: TranslationGroup,
    isSelected: Boolean,
    selectedPlayer: VideoSource?,
    onSelectTranslation: () -> Unit,
    onSelectPlayer: (VideoSource) -> Unit,
) {
    val providers = remember(group.players) {
        group.players.map { it.name.ifBlank { it.providerId.value } }.distinct()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .then(
                if (isSelected) {
                    Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
                } else {
                    Modifier
                },
            ).padding(vertical = 4.dp, horizontal = 4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false)
                .selectable(
                    selected = isSelected,
                    role = Role.RadioButton,
                    onClick = onSelectTranslation,
                ).minimumInteractiveComponentSize()
                .padding(vertical = 6.dp, horizontal = 8.dp),
        ) {
            RadioButton(
                selected = isSelected,
                onClick = null,
            )
            Spacer(modifier = Modifier.width(8.dp))
            val logoCutoutColor =
                if (isSelected) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                }
            if (group.studios.isNotEmpty()) {
                DubbingStudioLogos(
                    studios = group.studios,
                    size = 32.dp,
                    cutoutColor = logoCutoutColor,
                )
            } else {
                DubbingStudioLogo(
                    translationName = group.name,
                    size = 32.dp,
                    cutoutColor = logoCutoutColor,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    TypeBadge(group.type)
                }

                Spacer(modifier = Modifier.height(4.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    providers.forEach { providerName ->
                        ProviderBadge(name = providerName)
                    }
                }
            }
        }

        AnimatedVisibility(visible = isSelected && group.players.size > 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 44.dp, end = 8.dp, bottom = 6.dp, top = 2.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = MaterialTheme.shapes.small,
                    ).selectableGroup()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(Res.string.player_audio_stream_source),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
                group.players.forEach { player ->
                    val isPlayerSelected = selectedPlayer != null && selectedPlayer.name == player.name && selectedPlayer.providerId == player.providerId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.extraSmall)
                            .zenithFocusRing(shape = MaterialTheme.shapes.extraSmall, focusable = false)
                            .selectable(
                                selected = isPlayerSelected,
                                role = Role.RadioButton,
                                onClick = { onSelectPlayer(player) },
                            ).minimumInteractiveComponentSize()
                            .padding(vertical = 4.dp, horizontal = 6.dp),
                    ) {
                        RadioButton(
                            selected = isPlayerSelected,
                            onClick = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = player.name.ifBlank { player.providerId.value },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isPlayerSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isPlayerSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        if (player.episodes.isNotEmpty()) {
                            Text(
                                text = stringResource(Res.string.episodes_count_format, player.episodes.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TypeBadge(type: TranslationType) {
    val (label, containerColor, contentColor) = when (type) {
        TranslationType.DUB -> Triple(stringResource(Res.string.player_audio_tag_dub), MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
        TranslationType.VO -> Triple(stringResource(Res.string.player_audio_tag_voiceover), MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
        TranslationType.SUB -> Triple(stringResource(Res.string.player_audio_tag_subtitles), MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant)
        TranslationType.ORIGINAL -> Triple(stringResource(Res.string.player_audio_tag_original), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
        TranslationType.UNKNOWN -> return
    }

    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(containerColor)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun ProviderBadge(name: String) {
    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
