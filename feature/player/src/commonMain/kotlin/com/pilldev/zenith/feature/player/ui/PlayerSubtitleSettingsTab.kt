package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.components.zenithFocusRing
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_subtitles_delay
import zenith.core.ui.generated.resources.player_subtitles_delay_format
import zenith.core.ui.generated.resources.player_subtitles_disabled
import zenith.core.ui.generated.resources.player_subtitles_display_title
import zenith.core.ui.generated.resources.player_subtitles_external_title
import zenith.core.ui.generated.resources.player_subtitles_font_size
import zenith.core.ui.generated.resources.player_subtitles_search_external
import zenith.core.ui.generated.resources.player_subtitles_track_format
import zenith.core.ui.generated.resources.player_subtitles_tracks_title
import zenith.core.ui.generated.resources.subtitle_provider_missing_action
import zenith.core.ui.generated.resources.subtitle_provider_missing_desc
import zenith.core.ui.generated.resources.subtitle_provider_missing_title

@Composable
internal fun PlayerSubtitleSettingsTab(
    component: PlayerComponent,
    state: PlayerStore.State,
    modifier: Modifier = Modifier,
    onOpenStore: (() -> Unit)? = null,
) {
    val scrollState = rememberScrollState()
    val subtitleTracks by component.player.subtitleTracks.collectAsState()
    val scale by component.player.subtitleScale.collectAsState()
    val delay by component.player.subtitleDelay.collectAsState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(Res.string.player_subtitles_tracks_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
                    .padding(8.dp),
            ) {
                val isNoneSelected = subtitleTracks.none { it.isSelected }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false)
                        .selectable(
                            selected = isNoneSelected,
                            role = Role.RadioButton,
                            onClick = { component.player.selectSubtitleTrack(-1) },
                        ).minimumInteractiveComponentSize()
                        .padding(vertical = 4.dp, horizontal = 8.dp),
                ) {
                    RadioButton(
                        selected = isNoneSelected,
                        onClick = null,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(Res.string.player_subtitles_disabled),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isNoneSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }

                subtitleTracks.forEach { track ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false)
                            .selectable(
                                selected = track.isSelected,
                                role = Role.RadioButton,
                                onClick = { component.player.selectSubtitleTrack(track.index) },
                            ).minimumInteractiveComponentSize()
                            .padding(vertical = 4.dp, horizontal = 8.dp),
                    ) {
                        RadioButton(
                            selected = track.isSelected,
                            onClick = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = track.name.ifBlank { stringResource(Res.string.player_subtitles_track_format, track.index) },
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

        Text(
            text = stringResource(Res.string.player_subtitles_display_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(Res.string.player_subtitles_font_size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${(scale * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = scale,
                    onValueChange = {
                        component.player.setSubtitleScale(it)
                        component.playerSettingsManager.setSubtitleFontScale(it)
                    },
                    valueRange = 0.5f..2.5f,
                )
                val deviceCapabilities = com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities.current
                val subtitleCompat = remember(deviceCapabilities, scale) {
                    com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
                        optionId = com.pilldev.zenith.domain.model.AppOptionId.SUBTITLE_SCALE,
                        capabilities = deviceCapabilities,
                        providers = com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
                        input = com.pilldev.zenith.domain.model
                            .OptionCompatibilityInput(subtitleScale = scale),
                    )
                }
                val advisories = (subtitleCompat as? com.pilldev.zenith.domain.model.OptionAvailability.Available)?.advisories.orEmpty()
                if (advisories.isNotEmpty()) {
                    com.pilldev.zenith.ui.compatibility.OptionAdvisoryBanner(
                        advisories = advisories,
                        onResolve = { res ->
                            if (res is com.pilldev.zenith.domain.model.OptionResolution.ReduceSubtitleScale) {
                                component.player.setSubtitleScale(1.0f)
                                component.playerSettingsManager.setSubtitleFontScale(1.0f)
                            }
                        },
                        modifier = Modifier.padding(top = 6.dp),
                        testTag = "player_advisory_subtitle_scale",
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(Res.string.player_subtitles_delay),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.player_subtitles_delay_format, ((delay * 10).toInt() / 10.0).toString()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = delay.toFloat(),
                    onValueChange = {
                        component.player.setSubtitleDelay(it.toDouble())
                        component.playerSettingsManager.setSubtitleDelay(it.toDouble())
                    },
                    valueRange = -5.0f..5.0f,
                )
            }
        }

        Text(
            text = stringResource(Res.string.player_subtitles_external_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )

        if (!state.hasSubtitleProvider) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(Res.string.subtitle_provider_missing_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(Res.string.subtitle_provider_missing_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    if (onOpenStore != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onOpenStore,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .zenithFocusRing(shape = MaterialTheme.shapes.extraLarge, focusable = false),
                        ) {
                            Text(stringResource(Res.string.subtitle_provider_missing_action))
                        }
                    }
                }
            }
        }

        Button(
            onClick = { component.onIntent(PlayerStore.Intent.SearchExternalSubtitles()) },
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .zenithFocusRing(
                    shape = MaterialTheme.shapes.extraLarge,
                    enabled = !state.isSearchingSubtitles && state.hasSubtitleProvider,
                    focusable = false,
                ),
            enabled = !state.isSearchingSubtitles && state.hasSubtitleProvider,
        ) {
            if (state.isSearchingSubtitles) {
                PlayerLoadingIndicator(
                    size = 18.dp,
                    contained = false,
                    indicatorColor = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                )
            } else {
                Text(stringResource(Res.string.player_subtitles_search_external))
            }
        }

        if (state.externalSubtitles.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    state.externalSubtitles.forEach { sub ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false)
                                .clickable {
                                    component.onIntent(
                                        PlayerStore.Intent.LoadExternalSubtitle(
                                            fileId = sub.fileId,
                                            releaseName = sub.releaseName,
                                        ),
                                    )
                                }.minimumInteractiveComponentSize()
                                .padding(vertical = 4.dp, horizontal = 8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sub.releaseName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = sub.language,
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
}
