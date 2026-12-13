package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.model.VideoOptionsPersistence
import com.pilldev.zenith.feature.player.model.setDebandPreset
import com.pilldev.zenith.feature.player.model.setToneMappingAlgorithm
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.LocalPlatformInfoProvider
import com.pilldev.zenith.ui.components.ExpressiveSectionHeader
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_decoder_chip_auto
import zenith.core.ui.generated.resources.player_decoder_chip_hw
import zenith.core.ui.generated.resources.player_decoder_chip_hw_plus
import zenith.core.ui.generated.resources.player_decoder_chip_sw
import zenith.core.ui.generated.resources.player_video_decoder_auto
import zenith.core.ui.generated.resources.player_video_decoder_hw_copy
import zenith.core.ui.generated.resources.player_video_decoder_mediacodec
import zenith.core.ui.generated.resources.player_video_decoder_sw
import zenith.core.ui.generated.resources.player_video_decoder_type
import zenith.core.ui.generated.resources.player_video_decoding_title
import zenith.core.ui.generated.resources.player_video_quality_title
import zenith.core.ui.generated.resources.setting_skip_mode_smart
import zenith.core.ui.generated.resources.setting_skip_sources_hint
import zenith.core.ui.generated.resources.skip_timings_provider_missing_action
import zenith.core.ui.generated.resources.skip_timings_provider_missing_desc
import zenith.core.ui.generated.resources.skip_timings_provider_missing_title
import zenith.core.ui.generated.resources.skip_type_auto

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayerVideoSettingsTab(
    component: PlayerComponent,
    state: PlayerStore.State,
    modifier: Modifier = Modifier,
    onOpenStore: (() -> Unit)? = null,
) {
    val scrollState = rememberScrollState()
    val platform = LocalPlatformInfoProvider.current.platform
    val isDesktop = platform == AppPlatform.Desktop
    val debandingEnabled by component.playerSettingsManager.debandingEnabled.collectAsState()
    val decoderType by component.playerSettingsManager.decoderType.collectAsState()
    val isHwDecoder = !isDesktop && decoderType == "mediacodec"
    val hwPlusDecoderId = if (isDesktop) "auto-copy" else "mediacodec-copy"
    val switchToHwPlus = {
        component.playerSettingsManager.setDecoderType(hwPlusDecoderId)
        component.player.updateDecoder(hwPlusDecoderId)
    }
    val defaultShaders by component.playerSettingsManager.defaultShaders.collectAsState()
    val debandPreset = VideoOptionsPersistence.readDebandPreset(defaultShaders)
    val toneMappingAlgorithm = VideoOptionsPersistence.readToneMappingAlgorithm(defaultShaders)
    val ambientEnabled by component.playerSettingsManager.ambientModeEnabled.collectAsState()
    val ambientIntensity by component.playerSettingsManager.ambientModeIntensity.collectAsState()
    val ambientType by component.playerSettingsManager.ambientModeType.collectAsState()
    val anamorphicCrop by component.playerSettingsManager.anamorphicCrop.collectAsState()
    val anamorphicSafeZone by component.playerSettingsManager.anamorphicSafeZone.collectAsState()
    val anamorphicExponent by component.playerSettingsManager.anamorphicExponent.collectAsState()
    val skipOpeningEnabled by component.playerSettingsManager.skipOpeningEnabled.collectAsState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.playbackMode == PlaybackMode.STREAMING && state.resolvedQualities.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ExpressiveSectionHeader(
                    text = stringResource(Res.string.player_video_quality_title),
                )

                val sortedQualities = remember(state.resolvedQualities) {
                    state.resolvedQualities.entries.sortedBy { (resolution, _) ->
                        com.pilldev.zenith.domain.model
                            .parseQualityRank(resolution)
                    }
                }
                val cleanResolvedRes = state.resolvedResolution?.removeSuffix("p")?.trim()

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    sortedQualities.forEachIndexed { index, (resolution, url) ->
                        val cleanRes = resolution.removeSuffix("p").trim()
                        val isSelected = cleanRes.equals(cleanResolvedRes, ignoreCase = true) ||
                            (cleanResolvedRes == null && index == 0)
                        val formattedResolution = if (cleanRes.equals("auto", ignoreCase = true)) {
                            stringResource(Res.string.skip_type_auto)
                        } else if (cleanRes.isNotEmpty() && cleanRes.all { it.isDigit() }) {
                            "${cleanRes}p"
                        } else {
                            resolution
                        }
                        PlayerExpressivePillOption(
                            selected = isSelected,
                            label = formattedResolution,
                            onClick = {
                                component.onIntent(
                                    PlayerStore.Intent.ChangeQuality(
                                        resolution = cleanRes,
                                        url = url,
                                        currentPositionMs = component.player.currentPosition.value,
                                    ),
                                )
                            },
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ExpressiveSectionHeader(
                text = stringResource(Res.string.player_video_decoding_title),
            )

            Text(
                text = stringResource(Res.string.player_video_decoder_type),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp),
            )

            val decoderOptions = if (isDesktop) {
                listOf(
                    "auto" to (stringResource(Res.string.player_decoder_chip_auto) to stringResource(Res.string.player_video_decoder_auto)),
                    "auto-copy" to (stringResource(Res.string.player_decoder_chip_hw_plus) to stringResource(Res.string.player_video_decoder_hw_copy)),
                    "no" to (stringResource(Res.string.player_decoder_chip_sw) to stringResource(Res.string.player_video_decoder_sw)),
                )
            } else {
                listOf(
                    "auto" to (stringResource(Res.string.player_decoder_chip_auto) to stringResource(Res.string.player_video_decoder_auto)),
                    "mediacodec-copy" to (stringResource(Res.string.player_decoder_chip_hw_plus) to stringResource(Res.string.player_video_decoder_hw_copy)),
                    "mediacodec" to (stringResource(Res.string.player_decoder_chip_hw) to stringResource(Res.string.player_video_decoder_mediacodec)),
                    "no" to (stringResource(Res.string.player_decoder_chip_sw) to stringResource(Res.string.player_video_decoder_sw)),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                decoderOptions.forEachIndexed { index, (id, texts) ->
                    val isSelected = decoderType == id ||
                        (isDesktop && id == "auto-copy" && decoderType == "mediacodec-copy") ||
                        (isDesktop && id == "auto" && decoderType == "mediacodec")
                    PlayerExpressiveOptionRow(
                        selected = isSelected,
                        title = texts.first,
                        subtitle = texts.second,
                        index = index,
                        count = decoderOptions.size,
                        onClick = {
                            component.playerSettingsManager.setDecoderType(id)
                            component.player.updateDecoder(id)
                        },
                    )
                }
            }

            PlayerSheetCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    PlayerDebandingSection(
                        debandingEnabled = debandingEnabled,
                        debandPreset = debandPreset,
                        isHwDecoder = isHwDecoder,
                        onToggleDebanding = {
                            component.playerSettingsManager.setDebandingEnabled(it)
                            component.player.updateDebanding(it, debandPreset)
                        },
                        onPresetChange = { presetKey ->
                            component.playerSettingsManager.setDebandPreset(presetKey)
                            component.player.updateDebanding(true, presetKey)
                        },
                        onSwitchToHwPlus = switchToHwPlus,
                    )
                }
            }
        }

        PlayerToneMappingCard(
            toneMappingAlgorithm = toneMappingAlgorithm,
            isHwDecoder = isHwDecoder,
            onAlgorithmChange = { algoKey ->
                component.playerSettingsManager.setToneMappingAlgorithm(algoKey)
                component.player.updateToneMapping(algoKey)
            },
            onSwitchToHwPlus = switchToHwPlus,
        )

        PlayerInterpolationEngineSection(component = component)

        PlayerAmbientModeCard(
            ambientEnabled = ambientEnabled,
            ambientType = ambientType,
            ambientIntensity = ambientIntensity,
            anamorphicCrop = anamorphicCrop,
            anamorphicSafeZone = anamorphicSafeZone,
            anamorphicExponent = anamorphicExponent,
            onToggleAmbient = { component.playerSettingsManager.setAmbientModeEnabled(it) },
            onSelectAmbientType = { component.playerSettingsManager.setAmbientModeType(it) },
            onAmbientIntensityChange = { component.playerSettingsManager.setAmbientModeIntensity(it) },
            onAnamorphicCropChange = { component.playerSettingsManager.setAnamorphicCrop(it) },
            onAnamorphicSafeZoneChange = { component.playerSettingsManager.setAnamorphicSafeZone(it) },
            onAnamorphicExponentChange = { component.playerSettingsManager.setAnamorphicExponent(it) },
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ExpressiveSectionHeader(
                text = stringResource(Res.string.setting_skip_mode_smart),
            )

            PlayerSheetCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .zenithFocusRing(
                                shape = RoundedCornerShape(12.dp),
                                enabled = state.hasSkipTimingsProvider,
                                focusable = false,
                            ).toggleable(
                                value = skipOpeningEnabled && state.hasSkipTimingsProvider,
                                enabled = state.hasSkipTimingsProvider,
                                role = Role.Switch,
                                onValueChange = {
                                    component.playerSettingsManager.setSkipOpeningEnabled(it)
                                },
                            ).minimumInteractiveComponentSize()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.setting_skip_mode_smart),
                                style = LocalEmphasizedTypography.current.titleSmall,
                                color = if (state.hasSkipTimingsProvider) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                },
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(Res.string.setting_skip_sources_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (state.hasSkipTimingsProvider) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                },
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Switch(
                            checked = skipOpeningEnabled && state.hasSkipTimingsProvider,
                            enabled = state.hasSkipTimingsProvider,
                            onCheckedChange = null,
                        )
                    }

                    if (!state.hasSkipTimingsProvider) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = stringResource(Res.string.skip_timings_provider_missing_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(Res.string.skip_timings_provider_missing_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                if (onOpenStore != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = onOpenStore,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(stringResource(Res.string.skip_timings_provider_missing_action))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
