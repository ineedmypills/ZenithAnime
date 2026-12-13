package com.pilldev.zenith.feature.settings.ui.sections

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.MpvRxColorPreset
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.ui.components.DialogOption
import com.pilldev.zenith.ui.components.ZenithRadioDialog
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.settings_player_brightness_format
import zenith.core.ui.generated.resources.settings_player_color_correction_desc
import zenith.core.ui.generated.resources.settings_player_color_correction_title
import zenith.core.ui.generated.resources.settings_player_color_preset_format
import zenith.core.ui.generated.resources.settings_player_color_preset_title
import zenith.core.ui.generated.resources.settings_player_contrast_format
import zenith.core.ui.generated.resources.settings_player_gamma_format
import zenith.core.ui.generated.resources.settings_player_hue_format
import zenith.core.ui.generated.resources.settings_player_saturation_format
import zenith.core.ui.generated.resources.settings_player_sharpness_format
import kotlin.math.roundToInt

@Composable
internal fun ColorCorrectionSettingsSection(
    component: SettingsComponent,
    modifier: Modifier = Modifier,
) {
    val playerSettingsManager = component.playerSettingsManager
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(Res.string.settings_player_color_correction_title),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Text(
            text = stringResource(Res.string.settings_player_color_correction_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )

        val currentColorPreset = playerSettingsManager.colorPreset.collectAsState().value
        val selectedPresetEnum = MpvRxColorPreset.fromDisplayName(currentColorPreset)
        var isPresetDialogVisible by rememberSaveable { mutableStateOf(false) }

        ListItem(
            modifier =
                Modifier
                    .clip(MaterialTheme.shapes.medium)
                    .zenithPointerHand()
                    .clickable { isPresetDialogVisible = true },
            trailingContent = {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            supportingContent = { Text(selectedPresetEnum.descriptionRu) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            content = {
                Text(
                    text = stringResource(Res.string.settings_player_color_preset_format, currentColorPreset),
                )
            },
        )

        if (isPresetDialogVisible) {
            val presetOptions =
                MpvRxColorPreset.entries.map {
                    DialogOption(
                        id = it.displayNameRu,
                        title = it.displayNameRu,
                        description = it.descriptionRu,
                    )
                }
            ZenithRadioDialog(
                title = stringResource(Res.string.settings_player_color_preset_title),
                options = presetOptions,
                selectedOptionId = currentColorPreset,
                onOptionSelected = { presetName ->
                    val preset = MpvRxColorPreset.fromDisplayName(presetName)
                    playerSettingsManager.setColorPreset(preset.displayNameRu)
                    if (preset != MpvRxColorPreset.CUSTOM) {
                        playerSettingsManager.setBrightnessVal(preset.brightness)
                        playerSettingsManager.setSaturationVal(preset.saturation)
                        playerSettingsManager.setContrastVal(preset.contrast)
                        playerSettingsManager.setGammaVal(preset.gamma)
                        playerSettingsManager.setHueVal(preset.hue)
                        playerSettingsManager.setSharpnessVal(preset.sharpness)
                    }
                },
                onDismissRequest = { isPresetDialogVisible = false },
            )
        }

        if (currentColorPreset == MpvRxColorPreset.CUSTOM.displayNameRu) {
            val useGpuNext by playerSettingsManager.useGpuNext.collectAsState()
            val decoderType by playerSettingsManager.decoderType.collectAsState()
            val deviceCapabilities = com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities.current
            val compatInput = androidx.compose.runtime.remember(decoderType, useGpuNext) {
                com.pilldev.zenith.domain.model.OptionCompatibilityInput(
                    hwdec = decoderType,
                    videoRenderer = if (useGpuNext) "gpu-next" else "gpu",
                )
            }
            val hwdecAvail = androidx.compose.runtime.remember(deviceCapabilities, compatInput) {
                com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
                    com.pilldev.zenith.domain.model.AppOptionId.HWDEC_POST_PROCESSING,
                    deviceCapabilities,
                    com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
                    compatInput,
                )
            }
            val sharpnessAvail = androidx.compose.runtime.remember(deviceCapabilities, compatInput) {
                com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
                    com.pilldev.zenith.domain.model.AppOptionId.SHARPNESS_SLIDER,
                    deviceCapabilities,
                    com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
                    compatInput,
                )
            }
            val postProcessingEnabled = hwdecAvail is com.pilldev.zenith.domain.model.OptionAvailability.Available
            val sharpnessEnabled = sharpnessAvail is com.pilldev.zenith.domain.model.OptionAvailability.Available
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                if (hwdecAvail is com.pilldev.zenith.domain.model.OptionAvailability.Blocked) {
                    com.pilldev.zenith.ui.compatibility.GroupBlockBanner(
                        availability = hwdecAvail,
                        onResolve = { res ->
                            if (res is com.pilldev.zenith.domain.model.OptionResolution.SwitchHwdecCopy) {
                                playerSettingsManager.setDecoderType("mediacodec-copy")
                            }
                        },
                        modifier = Modifier.padding(bottom = 8.dp),
                        testTag = "notice_color_hwdec",
                    )
                }
                ColorParamSlider(
                    currentValue = playerSettingsManager.brightnessVal.collectAsState().value,
                    formatRes = Res.string.settings_player_brightness_format,
                    label = "color_brightness_val",
                    valueRange = -100f..100f,
                    enabled = postProcessingEnabled,
                    onValueChanged = playerSettingsManager::setBrightnessVal,
                )
                ColorParamSlider(
                    currentValue = playerSettingsManager.saturationVal.collectAsState().value,
                    formatRes = Res.string.settings_player_saturation_format,
                    label = "color_saturation_val",
                    valueRange = -100f..100f,
                    enabled = postProcessingEnabled,
                    onValueChanged = playerSettingsManager::setSaturationVal,
                )
                ColorParamSlider(
                    currentValue = playerSettingsManager.contrastVal.collectAsState().value,
                    formatRes = Res.string.settings_player_contrast_format,
                    label = "color_contrast_val",
                    valueRange = -100f..100f,
                    enabled = postProcessingEnabled,
                    onValueChanged = playerSettingsManager::setContrastVal,
                )
                ColorParamSlider(
                    currentValue = playerSettingsManager.gammaVal.collectAsState().value,
                    formatRes = Res.string.settings_player_gamma_format,
                    label = "color_gamma_val",
                    valueRange = -100f..100f,
                    enabled = postProcessingEnabled,
                    onValueChanged = playerSettingsManager::setGammaVal,
                )
                ColorParamSlider(
                    currentValue = playerSettingsManager.hueVal.collectAsState().value,
                    formatRes = Res.string.settings_player_hue_format,
                    label = "color_hue_val",
                    valueRange = -100f..100f,
                    enabled = postProcessingEnabled,
                    onValueChanged = playerSettingsManager::setHueVal,
                )
                ColorParamSlider(
                    currentValue = playerSettingsManager.sharpnessVal
                        .collectAsState()
                        .value
                        .coerceIn(-5, 5),
                    formatRes = Res.string.settings_player_sharpness_format,
                    label = "color_sharpness_val",
                    valueRange = -5f..5f,
                    steps = 9,
                    enabled = sharpnessEnabled,
                    onValueChanged = playerSettingsManager::setSharpnessVal,
                )
                if (postProcessingEnabled && sharpnessAvail is com.pilldev.zenith.domain.model.OptionAvailability.Blocked) {
                    com.pilldev.zenith.ui.compatibility.OptionBlockNotice(
                        availability = sharpnessAvail,
                        onResolve = { res ->
                            if (res is com.pilldev.zenith.domain.model.OptionResolution.SwitchRendererGpu) {
                                playerSettingsManager.setUseGpuNext(false)
                            }
                        },
                        modifier = Modifier.padding(top = 6.dp),
                        testTag = "notice_sharpness_gpu_next",
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorParamSlider(
    currentValue: Int,
    formatRes: StringResource,
    label: String,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChanged: (Int) -> Unit,
    steps: Int = 0,
    enabled: Boolean = true,
) {
    val motion = MaterialTheme.zenithMotion
    var sliderVal by remember(currentValue) { mutableIntStateOf(currentValue) }
    AnimatedContent(
        targetState = sliderVal,
        transitionSpec = {
            (
                fadeIn(motion.fastEffects()) +
                    slideInVertically(motion.fastSpatial()) { -it / 4 }
            ) togetherWith (
                fadeOut(motion.fastEffects()) +
                    slideOutVertically(motion.fastSpatial()) { it / 4 }
            ) using SizeTransform(clip = false)
        },
        label = label,
    ) { value ->
        Text(
            text = stringResource(formatRes, if (value > 0) "+$value" else value.toString()),
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val colorSliderState = remember(steps, valueRange) {
        androidx.compose.material3.SliderState(
            value = sliderVal.toFloat(),
            steps = steps,
            trackRange = valueRange,
        )
    }
    colorSliderState.value = sliderVal.toFloat()
    Slider(
        state = colorSliderState,
        onValueChange = {
            val rounded = it.roundToInt()
            sliderVal = rounded
            onValueChanged(rounded)
        },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
}
