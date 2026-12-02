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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.InterpolationTargetFps
import com.pilldev.zenith.domain.model.MpvTemporalConfig
import com.pilldev.zenith.domain.model.MpvTemporalTscale
import com.pilldev.zenith.domain.model.MvToolsConfig
import com.pilldev.zenith.domain.model.MvToolsPreset
import com.pilldev.zenith.domain.model.RifeConfig
import com.pilldev.zenith.domain.model.RifeModel
import com.pilldev.zenith.ui.components.zenithFocusRing
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.interpolation_mvtools_preset_anime
import zenith.core.ui.generated.resources.interpolation_mvtools_preset_balanced
import zenith.core.ui.generated.resources.interpolation_mvtools_preset_max
import zenith.core.ui.generated.resources.interpolation_mvtools_preset_title
import zenith.core.ui.generated.resources.interpolation_rife_model_anime
import zenith.core.ui.generated.resources.interpolation_rife_model_lite
import zenith.core.ui.generated.resources.interpolation_rife_model_title
import zenith.core.ui.generated.resources.interpolation_rife_model_v4
import zenith.core.ui.generated.resources.interpolation_rife_scdetect_desc
import zenith.core.ui.generated.resources.interpolation_rife_scdetect_title
import zenith.core.ui.generated.resources.interpolation_target_fps_2x
import zenith.core.ui.generated.resources.interpolation_target_fps_60
import zenith.core.ui.generated.resources.interpolation_target_fps_title
import zenith.core.ui.generated.resources.interpolation_tscale_antiring_title
import zenith.core.ui.generated.resources.interpolation_tscale_clamp_desc
import zenith.core.ui.generated.resources.interpolation_tscale_clamp_title
import zenith.core.ui.generated.resources.interpolation_tscale_title
import zenith.core.ui.generated.resources.settings_mpv_interpolation_mode_linear
import zenith.core.ui.generated.resources.settings_mpv_interpolation_mode_mitchell
import zenith.core.ui.generated.resources.settings_mpv_interpolation_mode_oversample
import zenith.core.ui.generated.resources.settings_mpv_interpolation_mode_sphinx

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MpvTemporalOptionsCard(
    config: MpvTemporalConfig,
    onConfigChanged: (MpvTemporalConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(Res.string.interpolation_tscale_title),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            val tscaleModes = listOf(
                MpvTemporalTscale.OVERSAMPLE to Res.string.settings_mpv_interpolation_mode_oversample,
                MpvTemporalTscale.SPHINX to Res.string.settings_mpv_interpolation_mode_sphinx,
                MpvTemporalTscale.MITCHELL to Res.string.settings_mpv_interpolation_mode_mitchell,
                MpvTemporalTscale.LINEAR to Res.string.settings_mpv_interpolation_mode_linear,
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tscaleModes.forEach { (mode, labelRes) ->
                    FilterChip(
                        selected = config.tscale == mode,
                        onClick = { onConfigChanged(config.copy(tscale = mode)) },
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

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false)
                    .toggleable(
                        value = config.tscaleClamp,
                        role = Role.Switch,
                        onValueChange = { onConfigChanged(config.copy(tscaleClamp = it)) },
                    ).minimumInteractiveComponentSize()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.interpolation_tscale_clamp_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(Res.string.interpolation_tscale_clamp_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Switch(
                    checked = config.tscaleClamp,
                    onCheckedChange = null,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val antiringText = stringResource(
                Res.string.interpolation_tscale_antiring_title,
                (config.tscaleAntiring * 100).toInt().toString() + "%",
            )
            Text(
                text = antiringText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = config.tscaleAntiring,
                onValueChange = { onConfigChanged(config.copy(tscaleAntiring = it)) },
                valueRange = 0.0f..1.0f,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MvToolsOptionsCard(
    config: MvToolsConfig,
    onConfigChanged: (MvToolsConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(Res.string.interpolation_target_fps_title),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            val targetFpsOptions = listOf(
                InterpolationTargetFps.FPS_2X to Res.string.interpolation_target_fps_2x,
                InterpolationTargetFps.FPS_60 to Res.string.interpolation_target_fps_60,
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
            ) {
                targetFpsOptions.forEachIndexed { index, (fps, labelRes) ->
                    val shape = SegmentedButtonDefaults.itemShape(index = index, count = targetFpsOptions.size)
                    SegmentedButton(
                        selected = config.targetFps == fps,
                        onClick = { onConfigChanged(config.copy(targetFps = fps)) },
                        shape = shape,
                        modifier = Modifier.zenithFocusRing(shape = shape, focusable = false),
                    ) {
                        Text(text = stringResource(labelRes), maxLines = 1, softWrap = false)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(Res.string.interpolation_mvtools_preset_title),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            val presets = listOf(
                MvToolsPreset.BALANCED to Res.string.interpolation_mvtools_preset_balanced,
                MvToolsPreset.ANIME_SMOOTH to Res.string.interpolation_mvtools_preset_anime,
                MvToolsPreset.MAX_SMOOTH to Res.string.interpolation_mvtools_preset_max,
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                presets.forEach { (preset, labelRes) ->
                    FilterChip(
                        selected = config.preset == preset,
                        onClick = { onConfigChanged(config.copy(preset = preset)) },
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
}

@Composable
internal fun RifeOptionsCard(
    config: RifeConfig,
    onConfigChanged: (RifeConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(Res.string.interpolation_target_fps_title),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            val targetFpsOptions = listOf(
                InterpolationTargetFps.FPS_2X to Res.string.interpolation_target_fps_2x,
                InterpolationTargetFps.FPS_60 to Res.string.interpolation_target_fps_60,
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
            ) {
                targetFpsOptions.forEachIndexed { index, (fps, labelRes) ->
                    val shape = SegmentedButtonDefaults.itemShape(index = index, count = targetFpsOptions.size)
                    SegmentedButton(
                        selected = config.targetFps == fps,
                        onClick = { onConfigChanged(config.copy(targetFps = fps)) },
                        shape = shape,
                        modifier = Modifier.zenithFocusRing(shape = shape, focusable = false),
                    ) {
                        Text(text = stringResource(labelRes), maxLines = 1, softWrap = false)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(Res.string.interpolation_rife_model_title),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            val models = listOf(
                RifeModel.RIFE_ANIME to Res.string.interpolation_rife_model_anime,
                RifeModel.RIFE_V4_6 to Res.string.interpolation_rife_model_v4,
                RifeModel.RIFE_LITE to Res.string.interpolation_rife_model_lite,
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
            ) {
                models.forEachIndexed { index, (model, labelRes) ->
                    val shape = SegmentedButtonDefaults.itemShape(index = index, count = models.size)
                    SegmentedButton(
                        selected = config.model == model,
                        onClick = { onConfigChanged(config.copy(model = model)) },
                        shape = shape,
                        modifier = Modifier.zenithFocusRing(shape = shape, focusable = false),
                    ) {
                        Text(text = stringResource(labelRes), maxLines = 1, softWrap = false)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false)
                    .toggleable(
                        value = config.sceneDetect,
                        role = Role.Switch,
                        onValueChange = { onConfigChanged(config.copy(sceneDetect = it)) },
                    ).minimumInteractiveComponentSize()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.interpolation_rife_scdetect_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(Res.string.interpolation_rife_scdetect_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Switch(
                    checked = config.sceneDetect,
                    onCheckedChange = null,
                )
            }
        }
    }
}
