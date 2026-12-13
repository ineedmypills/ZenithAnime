package com.pilldev.zenith.feature.settings.ui.sections

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.InterpolationAvailabilityValidator
import com.pilldev.zenith.domain.model.InterpolationConflictResolution
import com.pilldev.zenith.domain.model.InterpolationEngine
import com.pilldev.zenith.domain.model.InterpolationTargetFps
import com.pilldev.zenith.domain.model.MpvTemporalConfig
import com.pilldev.zenith.domain.model.MpvTemporalTscale
import com.pilldev.zenith.domain.model.MvToolsConfig
import com.pilldev.zenith.domain.model.MvToolsPreset
import com.pilldev.zenith.domain.model.RifeConfig
import com.pilldev.zenith.domain.model.RifeModel
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.ui.components.EffectConflictBanner
import com.pilldev.zenith.ui.components.rememberIsMobile
import com.pilldev.zenith.ui.components.rememberVulkanSupported
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.format.localizedMessage
import com.pilldev.zenith.ui.format.localizedSolution
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.SegmentedListGap
import com.pilldev.zenith.ui.theme.animateSegmentedItemShape
import com.pilldev.zenith.ui.theme.zenithExpressivePress
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.interpolation_action_disable
import zenith.core.ui.generated.resources.interpolation_action_switch_to_auto_copy
import zenith.core.ui.generated.resources.interpolation_engine_mpv
import zenith.core.ui.generated.resources.interpolation_engine_mpv_desc
import zenith.core.ui.generated.resources.interpolation_engine_mvtools
import zenith.core.ui.generated.resources.interpolation_engine_mvtools_desc
import zenith.core.ui.generated.resources.interpolation_engine_off
import zenith.core.ui.generated.resources.interpolation_engine_off_desc
import zenith.core.ui.generated.resources.interpolation_engine_rife
import zenith.core.ui.generated.resources.interpolation_engine_rife_desc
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
import zenith.core.ui.generated.resources.interpolation_switch_to_hw_plus
import zenith.core.ui.generated.resources.interpolation_target_fps_2x
import zenith.core.ui.generated.resources.interpolation_target_fps_60
import zenith.core.ui.generated.resources.interpolation_target_fps_title
import zenith.core.ui.generated.resources.interpolation_tscale_antiring_title
import zenith.core.ui.generated.resources.interpolation_tscale_clamp_desc
import zenith.core.ui.generated.resources.interpolation_tscale_clamp_title
import zenith.core.ui.generated.resources.interpolation_tscale_title
import zenith.core.ui.generated.resources.interpolation_warning_mediacodec
import zenith.core.ui.generated.resources.settings_mpv_interpolation_mode_linear
import zenith.core.ui.generated.resources.settings_mpv_interpolation_mode_mitchell
import zenith.core.ui.generated.resources.settings_mpv_interpolation_mode_oversample
import zenith.core.ui.generated.resources.settings_mpv_interpolation_mode_sphinx
import zenith.core.ui.generated.resources.settings_mpv_interpolation_title

private data class SettingsEngineItem(
    val engine: InterpolationEngine,
    val title: String,
    val description: String,
)

@Composable
internal fun InterpolationSettingsSection(
    component: SettingsComponent,
    modifier: Modifier = Modifier,
) {
    val settings = component.playerSettingsManager
    val activeEngine by settings.activeInterpolationEngine.collectAsState()
    val mpvConfig by settings.mpvTemporalConfig.collectAsState()
    val mvToolsConfig by settings.mvToolsConfig.collectAsState()
    val rifeConfig by settings.rifeConfig.collectAsState()
    val decoderType by settings.decoderType.collectAsState()
    val vsStatus by settings.vapourSynthStatus.collectAsState()
    val isMobile = rememberIsMobile()
    val isVulkanSupported = rememberVulkanSupported()
    val deviceCapabilities = com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities.current
    val isDesktopPlatform = deviceCapabilities.platform == com.pilldev.zenith.domain.model.AppPlatform.Desktop

    val activeAvailability =
        InterpolationAvailabilityValidator.checkEngine(
            engine = activeEngine,
            decoderType = decoderType,
            isMobile = isMobile,
            vsStatus = vsStatus,
            isVulkanHardwareSupported = isVulkanSupported,
            rifeModel = rifeConfig.model,
            rifeCustomVpyPath = rifeConfig.customVpyPath,
        )
    val isActiveEngineAvailable = activeAvailability.isAvailable

    val engines = buildList {
        add(
            SettingsEngineItem(
                InterpolationEngine.OFF,
                stringResource(Res.string.interpolation_engine_off),
                stringResource(Res.string.interpolation_engine_off_desc),
            ),
        )
        add(
            SettingsEngineItem(
                InterpolationEngine.MPV_TEMPORAL,
                stringResource(Res.string.interpolation_engine_mpv),
                stringResource(Res.string.interpolation_engine_mpv_desc),
            ),
        )
        if (isDesktopPlatform) {
            add(
                SettingsEngineItem(
                    InterpolationEngine.MOTION_OPTICAL_FLOW,
                    stringResource(Res.string.interpolation_engine_mvtools),
                    stringResource(Res.string.interpolation_engine_mvtools_desc),
                ),
            )
            add(
                SettingsEngineItem(
                    InterpolationEngine.AI_RIFE,
                    stringResource(Res.string.interpolation_engine_rife),
                    stringResource(Res.string.interpolation_engine_rife_desc),
                ),
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.settings_mpv_interpolation_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(SegmentedListGap),
        ) {
            engines.forEachIndexed { index, item ->
                val availability = InterpolationAvailabilityValidator.checkEngine(
                    engine = item.engine,
                    decoderType = decoderType,
                    isMobile = isMobile,
                    vsStatus = vsStatus,
                    isVulkanHardwareSupported = isVulkanSupported,
                    rifeModel = rifeConfig.model,
                    rifeCustomVpyPath = rifeConfig.customVpyPath,
                )
                val isSelected = activeEngine == item.engine
                val isEnabled = availability.isAvailable
                val itemShape = animateSegmentedItemShape(index, engines.size, selected = isSelected)
                val itemInteraction = remember {
                    androidx.compose.foundation.interaction
                        .MutableInteractionSource()
                }
                val itemContainerColor by androidx.compose.animation.animateColorAsState(
                    targetValue =
                        if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                    animationSpec = MaterialTheme.zenithMotion.fastEffects(),
                    label = "interpolation_engine_bg_$index",
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isEnabled) 1f else 0.38f)
                        .zenithExpressivePress(itemInteraction, enabled = isEnabled),
                    shape = itemShape,
                    color = itemContainerColor,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(itemShape)
                            .zenithPointerHand(enabled = isEnabled)
                            .selectable(
                                selected = isSelected,
                                enabled = isEnabled,
                                role = Role.RadioButton,
                                interactionSource = itemInteraction,
                                indication = androidx.compose.foundation.LocalIndication.current,
                                onClick = { settings.setInterpolationEngine(item.engine) },
                            ).padding(vertical = 10.dp, horizontal = 12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            RadioButton(selected = isSelected, onClick = null, enabled = isEnabled)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = if (isSelected) {
                                        LocalEmphasizedTypography.current.bodyMedium
                                    } else {
                                        MaterialTheme.typography.bodyMedium
                                    },
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                        val disabledReason = availability.reason?.localizedMessage()
                        val disabledSolution = availability.resolution?.localizedSolution()
                        if (!isEnabled && disabledReason != null) {
                            Text(
                                text =
                                    if (disabledSolution != null) {
                                        "$disabledReason $disabledSolution"
                                    } else {
                                        disabledReason
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(start = 36.dp, top = 2.dp, bottom = 2.dp),
                            )
                        }
                    }
                }
            }
        }

        val activeConflictReason = activeAvailability.reason?.localizedMessage()
        if (!isActiveEngineAvailable && activeConflictReason != null) {
            val resolution = activeAvailability.resolution
            val primaryAction: Pair<String, () -> Unit>? =
                when (resolution) {
                    InterpolationConflictResolution.SWITCH_TO_HW_COPY -> {
                        val targetDecoder = if (isMobile) "mediacodec-copy" else "auto-copy"
                        val label =
                            if (isMobile) {
                                stringResource(Res.string.interpolation_switch_to_hw_plus)
                            } else {
                                stringResource(Res.string.interpolation_action_switch_to_auto_copy)
                            }
                        label to { settings.setDecoderType(targetDecoder) }
                    }
                    InterpolationConflictResolution.USE_MPV_TEMPORAL ->
                        stringResource(Res.string.interpolation_engine_mpv) to {
                            settings.setInterpolationEngine(InterpolationEngine.MPV_TEMPORAL)
                        }
                    else -> null
                }
            Spacer(modifier = Modifier.height(12.dp))
            EffectConflictBanner(
                reason = activeConflictReason,
                solution = resolution?.localizedSolution(),
                primaryActionLabel = primaryAction?.first,
                onPrimaryAction = primaryAction?.second,
                secondaryActionLabel =
                    if (activeEngine != InterpolationEngine.OFF) {
                        stringResource(Res.string.interpolation_action_disable)
                    } else {
                        null
                    },
                onSecondaryAction =
                    if (activeEngine != InterpolationEngine.OFF) {
                        { settings.setInterpolationEngine(InterpolationEngine.OFF) }
                    } else {
                        null
                    },
            )
        }

        AnimatedVisibility(
            visible = activeEngine == InterpolationEngine.MPV_TEMPORAL && isActiveEngineAvailable,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            SettingsMpvTemporalCard(
                config = mpvConfig,
                onConfigChanged = { settings.setMpvTemporalConfig(it) },
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        AnimatedVisibility(
            visible = activeEngine == InterpolationEngine.MOTION_OPTICAL_FLOW && isActiveEngineAvailable,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            SettingsMvToolsCard(
                config = mvToolsConfig,
                onConfigChanged = { settings.setMvToolsConfig(it) },
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        AnimatedVisibility(
            visible = activeEngine == InterpolationEngine.AI_RIFE && isActiveEngineAvailable,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            SettingsRifeCard(
                config = rifeConfig,
                onConfigChanged = { settings.setRifeConfig(it) },
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun SettingsMpvTemporalCard(
    config: MpvTemporalConfig,
    onConfigChanged: (MpvTemporalConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.zenithMotion
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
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
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tscaleModes.forEachIndexed { index, (mode, labelRes) ->
                    SegmentedButton(
                        modifier = Modifier.zenithPointerHand(),
                        selected = config.tscale == mode,
                        onClick = { onConfigChanged(config.copy(tscale = mode)) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tscaleModes.size),
                    ) {
                        Text(text = stringResource(labelRes), maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .toggleable(
                        value = config.tscaleClamp,
                        role = Role.Switch,
                        onValueChange = { onConfigChanged(config.copy(tscaleClamp = it)) },
                    ).padding(vertical = 4.dp),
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
                Switch(checked = config.tscaleClamp, onCheckedChange = null)
            }
        }
    }
}

@Composable
private fun SettingsMvToolsCard(
    config: MvToolsConfig,
    onConfigChanged: (MvToolsConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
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
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                targetFpsOptions.forEachIndexed { index, (fps, labelRes) ->
                    SegmentedButton(
                        modifier = Modifier.zenithPointerHand(),
                        selected = config.targetFps == fps,
                        onClick = { onConfigChanged(config.copy(targetFps = fps)) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = targetFpsOptions.size),
                    ) {
                        Text(text = stringResource(labelRes), maxLines = 1)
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
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                presets.forEachIndexed { index, (preset, labelRes) ->
                    SegmentedButton(
                        modifier = Modifier.zenithPointerHand(),
                        selected = config.preset == preset,
                        onClick = { onConfigChanged(config.copy(preset = preset)) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = presets.size),
                    ) {
                        Text(text = stringResource(labelRes), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsRifeCard(
    config: RifeConfig,
    onConfigChanged: (RifeConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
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
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                targetFpsOptions.forEachIndexed { index, (fps, labelRes) ->
                    SegmentedButton(
                        modifier = Modifier.zenithPointerHand(),
                        selected = config.targetFps == fps,
                        onClick = { onConfigChanged(config.copy(targetFps = fps)) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = targetFpsOptions.size),
                    ) {
                        Text(text = stringResource(labelRes), maxLines = 1)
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
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                models.forEachIndexed { index, (model, labelRes) ->
                    SegmentedButton(
                        modifier = Modifier.zenithPointerHand(),
                        selected = config.model == model,
                        onClick = { onConfigChanged(config.copy(model = model)) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = models.size),
                    ) {
                        Text(text = stringResource(labelRes), maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .toggleable(value = config.sceneDetect, role = Role.Switch, onValueChange = { onConfigChanged(config.copy(sceneDetect = it)) })
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = stringResource(Res.string.interpolation_rife_scdetect_title), style = MaterialTheme.typography.bodyMedium)
                    Text(text = stringResource(Res.string.interpolation_rife_scdetect_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Switch(checked = config.sceneDetect, onCheckedChange = null)
            }
        }
    }
}
