package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.components.ExpressiveSectionHeader
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ExpressiveSectionHeader(
                text = stringResource(Res.string.player_subtitles_tracks_title),
            )

            val totalItems = 1 + subtitleTracks.size
            val isNoneSelected = subtitleTracks.none { it.isSelected }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                PlayerExpressiveOptionRow(
                    selected = isNoneSelected,
                    title = stringResource(Res.string.player_subtitles_disabled),
                    index = 0,
                    count = totalItems,
                    onClick = { component.player.selectSubtitleTrack(-1) },
                )

                subtitleTracks.forEachIndexed { idx, track ->
                    PlayerExpressiveOptionRow(
                        selected = track.isSelected,
                        title = track.name.ifBlank { stringResource(Res.string.player_subtitles_track_format, track.index) },
                        index = idx + 1,
                        count = totalItems,
                        onClick = { component.player.selectSubtitleTrack(track.index) },
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ExpressiveSectionHeader(
                text = stringResource(Res.string.player_subtitles_display_title),
            )

            PlayerSheetCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.player_subtitles_font_size),
                            style = LocalEmphasizedTypography.current.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        SubtitleValuePill(text = "${(scale * 100).toInt()}%")
                    }
                    val scaleSliderState = remember {
                        androidx.compose.material3.SliderState(
                            value = scale,
                            trackRange = 0.5f..2.5f,
                        )
                    }
                    scaleSliderState.value = scale
                    Slider(
                        state = scaleSliderState,
                        onValueChange = {
                            component.player.setSubtitleScale(it)
                            component.playerSettingsManager.setSubtitleFontScale(it)
                        },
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

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.player_subtitles_delay),
                            style = LocalEmphasizedTypography.current.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        SubtitleValuePill(
                            text = stringResource(Res.string.player_subtitles_delay_format, ((delay * 10).toInt() / 10.0).toString()),
                        )
                    }
                    val delaySliderState = remember {
                        androidx.compose.material3.SliderState(
                            value = delay.toFloat(),
                            trackRange = -5.0f..5.0f,
                        )
                    }
                    delaySliderState.value = delay.toFloat()
                    Slider(
                        state = delaySliderState,
                        onValueChange = {
                            component.player.setSubtitleDelay(it.toDouble())
                            component.playerSettingsManager.setSubtitleDelay(it.toDouble())
                        },
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ExpressiveSectionHeader(
                text = stringResource(Res.string.player_subtitles_external_title),
            )

            if (!state.hasSubtitleProvider) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                    shape = RoundedCornerShape(20.dp),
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
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(Res.string.player_subtitles_search_external),
                        style = LocalEmphasizedTypography.current.labelLarge,
                    )
                }
            }

            if (state.externalSubtitles.isNotEmpty()) {
                PlayerSheetCard {
                    Column(modifier = Modifier.padding(8.dp)) {
                        state.externalSubtitles.forEachIndexed { index, sub ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .zenithPointerHand()
                                    .zenithFocusRing(shape = RoundedCornerShape(12.dp), focusable = false)
                                    .clickable {
                                        component.onIntent(
                                            PlayerStore.Intent.LoadExternalSubtitle(
                                                fileId = sub.fileId,
                                                releaseName = sub.releaseName,
                                            ),
                                        )
                                    }.minimumInteractiveComponentSize()
                                    .padding(vertical = 8.dp, horizontal = 10.dp),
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
}

@Composable
private fun SubtitleValuePill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.80f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = LocalEmphasizedTypography.current.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}
