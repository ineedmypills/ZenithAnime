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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.ExpressiveSectionHeader
import com.pilldev.zenith.ui.components.zenithFocusRing
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_ambient_anamorphic_crop
import zenith.core.ui.generated.resources.player_ambient_anamorphic_desc
import zenith.core.ui.generated.resources.player_ambient_anamorphic_exponent
import zenith.core.ui.generated.resources.player_ambient_anamorphic_safe_zone
import zenith.core.ui.generated.resources.player_ambient_intensity_title
import zenith.core.ui.generated.resources.player_ambient_mode_desc
import zenith.core.ui.generated.resources.player_ambient_mode_title
import zenith.core.ui.generated.resources.player_ambient_type_anamorphic
import zenith.core.ui.generated.resources.player_ambient_type_blob
import zenith.core.ui.generated.resources.player_ambient_type_blur
import zenith.core.ui.generated.resources.player_deband_light
import zenith.core.ui.generated.resources.player_deband_medium
import zenith.core.ui.generated.resources.player_deband_strong
import zenith.core.ui.generated.resources.player_shader_action_switch_to_hw_copy
import zenith.core.ui.generated.resources.player_tone_mapping_auto
import zenith.core.ui.generated.resources.player_tone_mapping_bt2446a
import zenith.core.ui.generated.resources.player_tone_mapping_mobius
import zenith.core.ui.generated.resources.player_tone_mapping_reinhard
import zenith.core.ui.generated.resources.player_tone_mapping_spline
import zenith.core.ui.generated.resources.player_video_debanding_desc
import zenith.core.ui.generated.resources.player_video_debanding_hw_warning
import zenith.core.ui.generated.resources.player_video_debanding_mode_title
import zenith.core.ui.generated.resources.player_video_debanding_title
import zenith.core.ui.generated.resources.player_video_tone_mapping_desc
import zenith.core.ui.generated.resources.player_video_tone_mapping_hw_warning
import zenith.core.ui.generated.resources.player_video_tone_mapping_title

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayerDebandingSection(
    debandingEnabled: Boolean,
    debandPreset: String,
    isHwDecoder: Boolean,
    onToggleDebanding: (Boolean) -> Unit,
    onPresetChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onSwitchToHwPlus: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .zenithFocusRing(shape = MaterialTheme.shapes.small, enabled = !isHwDecoder, focusable = false)
            .toggleable(
                value = debandingEnabled,
                enabled = !isHwDecoder,
                role = Role.Switch,
                onValueChange = onToggleDebanding,
            ).minimumInteractiveComponentSize()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.player_video_debanding_title),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (!isHwDecoder) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(Res.string.player_video_debanding_desc),
                style = MaterialTheme.typography.bodySmall,
                color = if (!isHwDecoder) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
            )
            if (isHwDecoder) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(Res.string.player_video_debanding_hw_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                if (onSwitchToHwPlus != null) {
                    TextButton(
                        onClick = onSwitchToHwPlus,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false),
                    ) {
                        Text(text = stringResource(Res.string.player_shader_action_switch_to_hw_copy))
                    }
                }
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Switch(
            checked = debandingEnabled,
            enabled = !isHwDecoder,
            onCheckedChange = null,
        )
    }

    if (debandingEnabled && !isHwDecoder) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(Res.string.player_video_debanding_mode_title),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        val debandPresets = listOf(
            "light" to Res.string.player_deband_light,
            "medium" to Res.string.player_deband_medium,
            "strong" to Res.string.player_deband_strong,
        )
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            debandPresets.forEach { (presetKey, labelRes) ->
                FilterChip(
                    selected = debandPreset == presetKey,
                    onClick = { onPresetChange(presetKey) },
                    label = {
                        Text(
                            text = stringResource(labelRes),
                            maxLines = 1,
                            softWrap = false,
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayerToneMappingCard(
    toneMappingAlgorithm: String,
    isHwDecoder: Boolean,
    onAlgorithmChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onSwitchToHwPlus: (() -> Unit)? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ExpressiveSectionHeader(
            text = stringResource(Res.string.player_video_tone_mapping_title),
        )

        PlayerSheetCard(modifier = modifier) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(Res.string.player_video_tone_mapping_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (!isHwDecoder) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                )
                if (isHwDecoder) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(Res.string.player_video_tone_mapping_hw_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    if (onSwitchToHwPlus != null) {
                        TextButton(
                            onClick = onSwitchToHwPlus,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false),
                        ) {
                            Text(text = stringResource(Res.string.player_shader_action_switch_to_hw_copy))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                val toneMappingAlgorithms = listOf(
                    "auto" to Res.string.player_tone_mapping_auto,
                    "spline" to Res.string.player_tone_mapping_spline,
                    "bt.2446a" to Res.string.player_tone_mapping_bt2446a,
                    "mobius" to Res.string.player_tone_mapping_mobius,
                    "reinhard" to Res.string.player_tone_mapping_reinhard,
                )
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    toneMappingAlgorithms.forEach { (algoKey, labelRes) ->
                        FilterChip(
                            selected = toneMappingAlgorithm == algoKey,
                            enabled = !isHwDecoder,
                            onClick = { onAlgorithmChange(algoKey) },
                            label = {
                                Text(
                                    text = stringResource(labelRes),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .zenithFocusRing(
                                    shape = MaterialTheme.shapes.small,
                                    enabled = !isHwDecoder,
                                    focusable = false,
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlayerAmbientModeCard(
    ambientEnabled: Boolean,
    ambientType: String,
    ambientIntensity: Float,
    anamorphicCrop: Float,
    anamorphicSafeZone: Float,
    anamorphicExponent: Float,
    onToggleAmbient: (Boolean) -> Unit,
    onSelectAmbientType: (String) -> Unit,
    onAmbientIntensityChange: (Float) -> Unit,
    onAnamorphicCropChange: (Float) -> Unit,
    onAnamorphicSafeZoneChange: (Float) -> Unit,
    onAnamorphicExponentChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ExpressiveSectionHeader(
            text = stringResource(Res.string.player_ambient_mode_title),
        )

        PlayerSheetCard(modifier = modifier) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false)
                        .toggleable(
                            value = ambientEnabled,
                            role = Role.Switch,
                            onValueChange = onToggleAmbient,
                        ).minimumInteractiveComponentSize()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.player_ambient_mode_title),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(Res.string.player_ambient_mode_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Switch(
                        checked = ambientEnabled,
                        onCheckedChange = null,
                    )
                }

                if (ambientEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))

                    val ambientModes = listOf("BLOB", "BLUR", "ANAMORPHIC")
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup(),
                    ) {
                        ambientModes.forEachIndexed { index, modeKey ->
                            val isSelected = ambientType == modeKey
                            val labelRes = when (modeKey) {
                                "BLOB" -> Res.string.player_ambient_type_blob
                                "BLUR" -> Res.string.player_ambient_type_blur
                                else -> Res.string.player_ambient_type_anamorphic
                            }
                            val shape = SegmentedButtonDefaults.itemShape(index = index, count = ambientModes.size)
                            SegmentedButton(
                                selected = isSelected,
                                onClick = { onSelectAmbientType(modeKey) },
                                shape = shape,
                                colors = playerSheetSegmentedColors(),
                                modifier = Modifier.zenithFocusRing(shape = shape, focusable = false),
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (ambientType == "ANAMORPHIC") {
                        Text(
                            text = stringResource(Res.string.player_ambient_anamorphic_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "${stringResource(Res.string.player_ambient_anamorphic_crop)}: ${(anamorphicCrop * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val cropSliderState = androidx.compose.runtime.remember {
                            androidx.compose.material3.SliderState(
                                value = anamorphicCrop,
                                trackRange = 0.0f..0.08f,
                            )
                        }
                        cropSliderState.value = anamorphicCrop
                        Slider(
                            state = cropSliderState,
                            onValueChange = onAnamorphicCropChange,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "${stringResource(Res.string.player_ambient_anamorphic_safe_zone)}: ${(anamorphicSafeZone * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val safeZoneSliderState = androidx.compose.runtime.remember {
                            androidx.compose.material3.SliderState(
                                value = anamorphicSafeZone,
                                trackRange = 0.50f..0.90f,
                            )
                        }
                        safeZoneSliderState.value = anamorphicSafeZone
                        Slider(
                            state = safeZoneSliderState,
                            onValueChange = onAnamorphicSafeZoneChange,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "${stringResource(Res.string.player_ambient_anamorphic_exponent)}: ${(anamorphicExponent * 10).toInt() / 10f}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val exponentSliderState = androidx.compose.runtime.remember {
                            androidx.compose.material3.SliderState(
                                value = anamorphicExponent,
                                trackRange = 1.2f..3.5f,
                            )
                        }
                        exponentSliderState.value = anamorphicExponent
                        Slider(
                            state = exponentSliderState,
                            onValueChange = onAnamorphicExponentChange,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Text(
                            text = "${stringResource(Res.string.player_ambient_intensity_title)}: ${(ambientIntensity * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val intensitySliderState = androidx.compose.runtime.remember {
                            androidx.compose.material3.SliderState(
                                value = ambientIntensity,
                                trackRange = 0.2f..1.0f,
                            )
                        }
                        intensitySliderState.value = ambientIntensity
                        Slider(
                            state = intensitySliderState,
                            onValueChange = onAmbientIntensityChange,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
