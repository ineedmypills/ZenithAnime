package com.pilldev.zenith.feature.settings.ui.sections

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime4kPreset
import com.pilldev.zenith.domain.model.Anime4kUltraMode
import com.pilldev.zenith.domain.model.Anime4kUltraPreset
import com.pilldev.zenith.domain.model.ArtCnnModel
import com.pilldev.zenith.domain.model.EnhancerEngine
import com.pilldev.zenith.domain.model.GpuProfile
import com.pilldev.zenith.domain.model.ShaderAvailabilityValidator
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.ui.components.DialogOption
import com.pilldev.zenith.ui.components.ZenithRadioDialog
import com.pilldev.zenith.ui.components.rememberVulkanSupported
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.format.localizedMessage
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.anime4k_preset_current_format
import zenith.core.ui.generated.resources.anime4k_preset_mode_a
import zenith.core.ui.generated.resources.anime4k_preset_mode_a_desc
import zenith.core.ui.generated.resources.anime4k_preset_mode_aa
import zenith.core.ui.generated.resources.anime4k_preset_mode_aa_desc
import zenith.core.ui.generated.resources.anime4k_preset_mode_b
import zenith.core.ui.generated.resources.anime4k_preset_mode_b_desc
import zenith.core.ui.generated.resources.anime4k_preset_mode_bb
import zenith.core.ui.generated.resources.anime4k_preset_mode_bb_desc
import zenith.core.ui.generated.resources.anime4k_preset_mode_c
import zenith.core.ui.generated.resources.anime4k_preset_mode_c_desc
import zenith.core.ui.generated.resources.anime4k_preset_mode_ca
import zenith.core.ui.generated.resources.anime4k_preset_mode_ca_desc
import zenith.core.ui.generated.resources.anime4k_preset_title
import zenith.core.ui.generated.resources.anime4k_ultra_chip_dbh
import zenith.core.ui.generated.resources.anime4k_ultra_chip_dbh_sharp
import zenith.core.ui.generated.resources.anime4k_ultra_chip_dbl
import zenith.core.ui.generated.resources.anime4k_ultra_chip_dbm
import zenith.core.ui.generated.resources.anime4k_ultra_chip_sh
import zenith.core.ui.generated.resources.anime4k_ultra_chip_ssh
import zenith.core.ui.generated.resources.anime4k_ultra_mode_base
import zenith.core.ui.generated.resources.anime4k_ultra_mode_base_desc
import zenith.core.ui.generated.resources.anime4k_ultra_mode_deblur
import zenith.core.ui.generated.resources.anime4k_ultra_mode_deblur_desc
import zenith.core.ui.generated.resources.anime4k_ultra_mode_sharp
import zenith.core.ui.generated.resources.anime4k_ultra_mode_sharp_desc
import zenith.core.ui.generated.resources.anime4k_ultra_preset_current_format
import zenith.core.ui.generated.resources.anime4k_ultra_preset_title
import zenith.core.ui.generated.resources.anime4k_ultra_sub_deblur_title
import zenith.core.ui.generated.resources.anime4k_ultra_sub_sharp_title
import zenith.core.ui.generated.resources.artcnn_model_c4f16
import zenith.core.ui.generated.resources.artcnn_model_c4f16_desc
import zenith.core.ui.generated.resources.artcnn_model_c4f32
import zenith.core.ui.generated.resources.artcnn_model_c4f32_desc
import zenith.core.ui.generated.resources.artcnn_model_current_format
import zenith.core.ui.generated.resources.artcnn_model_title
import zenith.core.ui.generated.resources.gpu_profile_high
import zenith.core.ui.generated.resources.gpu_profile_light
import zenith.core.ui.generated.resources.gpu_profile_maximum
import zenith.core.ui.generated.resources.gpu_profile_optimal
import zenith.core.ui.generated.resources.gpu_profile_title
import zenith.core.ui.generated.resources.player_shader_engine_hw_disabled_warning
import zenith.core.ui.generated.resources.post_cas_sharpen
import zenith.core.ui.generated.resources.post_cas_sharpen_desc
import zenith.core.ui.generated.resources.post_krig_bilateral
import zenith.core.ui.generated.resources.post_krig_bilateral_desc
import zenith.core.ui.generated.resources.post_processing_title
import zenith.core.ui.generated.resources.post_sharpen_strength_format
import kotlin.math.roundToInt

@Composable
internal fun Anime4kAdvancedConfig(
    component: SettingsComponent,
    activeEngine: EnhancerEngine,
    modifier: Modifier = Modifier,
) {
    val playerSettingsManager = component.playerSettingsManager
    val currentType by playerSettingsManager.anime4kType.collectAsState()
    val currentMode by playerSettingsManager.anime4kMode.collectAsState()
    val decoderType by playerSettingsManager.decoderType.collectAsState()
    val useGpuNext by playerSettingsManager.useGpuNext.collectAsState()
    val useVulkan by playerSettingsManager.useVulkan.collectAsState()
    val isVulkanHardwareSupported = rememberVulkanSupported()

    var showPresetDialog by rememberSaveable { mutableStateOf(false) }
    var showUltraDialog by rememberSaveable { mutableStateOf(false) }
    var showArtCnnDialog by rememberSaveable { mutableStateOf(false) }
    var showGanDialog by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier) {
        when (activeEngine) {
            EnhancerEngine.ANIME4K -> {
                Spacer(modifier = Modifier.height(8.dp))
                ListItem(
                    modifier = Modifier.clip(MaterialTheme.shapes.medium).zenithPointerHand().clickable { showPresetDialog = true },
                    leadingContent = null,
                    trailingContent = null,
                    overlineContent = null,
                    supportingContent = { Text(stringResource(Res.string.anime4k_preset_current_format, currentType)) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    content = {
                        Text(
                            text = stringResource(Res.string.anime4k_preset_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                )

                if (showPresetDialog) {
                    val presets = listOf(
                        DialogOption(Anime4kPreset.MODE_A.rawId, stringResource(Res.string.anime4k_preset_mode_a), stringResource(Res.string.anime4k_preset_mode_a_desc)),
                        DialogOption(Anime4kPreset.MODE_B.rawId, stringResource(Res.string.anime4k_preset_mode_b), stringResource(Res.string.anime4k_preset_mode_b_desc)),
                        DialogOption(Anime4kPreset.MODE_C.rawId, stringResource(Res.string.anime4k_preset_mode_c), stringResource(Res.string.anime4k_preset_mode_c_desc)),
                        DialogOption(Anime4kPreset.MODE_A_A.rawId, stringResource(Res.string.anime4k_preset_mode_aa), stringResource(Res.string.anime4k_preset_mode_aa_desc)),
                        DialogOption(Anime4kPreset.MODE_B_B.rawId, stringResource(Res.string.anime4k_preset_mode_bb), stringResource(Res.string.anime4k_preset_mode_bb_desc)),
                        DialogOption(Anime4kPreset.MODE_C_A.rawId, stringResource(Res.string.anime4k_preset_mode_ca), stringResource(Res.string.anime4k_preset_mode_ca_desc)),
                    )
                    ZenithRadioDialog(
                        title = stringResource(Res.string.anime4k_preset_title),
                        options = presets,
                        selectedOptionId = currentType,
                        onOptionSelected = { playerSettingsManager.setAnime4kType(it) },
                        onDismissRequest = { showPresetDialog = false },
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(Res.string.gpu_profile_title),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                val modes = listOf(
                    GpuProfile.LIGHT.rawId to stringResource(Res.string.gpu_profile_light),
                    GpuProfile.OPTIMAL.rawId to stringResource(Res.string.gpu_profile_optimal),
                    GpuProfile.HIGH.rawId to stringResource(Res.string.gpu_profile_high),
                    GpuProfile.MAXIMUM.rawId to stringResource(Res.string.gpu_profile_maximum),
                )
                com.pilldev.zenith.feature.settings.ui.SettingsSegmentedButtonGroup(
                    options = modes,
                    selectedOption = currentMode,
                    onOptionSelected = { playerSettingsManager.setAnime4kMode(it) },
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }
            EnhancerEngine.ANIME4K_ULTRA -> {
                val selectedUltra = Anime4kUltraPreset.fromRawId(currentMode)
                val selectedModeLabel =
                    when (selectedUltra.mode) {
                        Anime4kUltraMode.BASE -> stringResource(Res.string.anime4k_ultra_mode_base)
                        Anime4kUltraMode.DEBLUR -> stringResource(Res.string.anime4k_ultra_mode_deblur)
                        Anime4kUltraMode.SHARP -> stringResource(Res.string.anime4k_ultra_mode_sharp)
                    }
                Spacer(modifier = Modifier.height(8.dp))
                ListItem(
                    modifier = Modifier.clip(MaterialTheme.shapes.medium).zenithPointerHand().clickable { showUltraDialog = true },
                    leadingContent = null,
                    trailingContent = null,
                    overlineContent = null,
                    supportingContent = { Text(stringResource(Res.string.anime4k_ultra_preset_current_format, selectedModeLabel)) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    content = {
                        Text(
                            text = stringResource(Res.string.anime4k_ultra_preset_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                )

                if (showUltraDialog) {
                    val ultraModeOptions = listOf(
                        DialogOption(Anime4kUltraMode.BASE.name, stringResource(Res.string.anime4k_ultra_mode_base), stringResource(Res.string.anime4k_ultra_mode_base_desc)),
                        DialogOption(Anime4kUltraMode.DEBLUR.name, stringResource(Res.string.anime4k_ultra_mode_deblur), stringResource(Res.string.anime4k_ultra_mode_deblur_desc)),
                        DialogOption(Anime4kUltraMode.SHARP.name, stringResource(Res.string.anime4k_ultra_mode_sharp), stringResource(Res.string.anime4k_ultra_mode_sharp_desc)),
                    )
                    ZenithRadioDialog(
                        title = stringResource(Res.string.anime4k_ultra_preset_title),
                        options = ultraModeOptions,
                        selectedOptionId = selectedUltra.mode.name,
                        onOptionSelected = { modeName ->
                            val mode = Anime4kUltraMode.valueOf(modeName)
                            val target = if (selectedUltra.mode == mode) selectedUltra else Anime4kUltraPreset.defaultFor(mode)
                            playerSettingsManager.setAnime4kMode(target.rawId)
                        },
                        onDismissRequest = { showUltraDialog = false },
                    )
                }

                val subPresets = Anime4kUltraPreset.presetsFor(selectedUltra.mode)
                if (subPresets.size > 1) {
                    val subTitle =
                        if (selectedUltra.mode == Anime4kUltraMode.DEBLUR) {
                            stringResource(Res.string.anime4k_ultra_sub_deblur_title)
                        } else {
                            stringResource(Res.string.anime4k_ultra_sub_sharp_title)
                        }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                    val subOptions =
                        subPresets.map { preset ->
                            val label =
                                when (preset) {
                                    Anime4kUltraPreset.DBL -> stringResource(Res.string.anime4k_ultra_chip_dbl)
                                    Anime4kUltraPreset.DBM -> stringResource(Res.string.anime4k_ultra_chip_dbm)
                                    Anime4kUltraPreset.DBH -> stringResource(Res.string.anime4k_ultra_chip_dbh)
                                    Anime4kUltraPreset.DBH_SHARP -> stringResource(Res.string.anime4k_ultra_chip_dbh_sharp)
                                    Anime4kUltraPreset.SH -> stringResource(Res.string.anime4k_ultra_chip_sh)
                                    Anime4kUltraPreset.SSH -> stringResource(Res.string.anime4k_ultra_chip_ssh)
                                    Anime4kUltraPreset.BASE -> stringResource(Res.string.anime4k_ultra_mode_base)
                                }
                            preset.rawId to label
                        }
                    com.pilldev.zenith.feature.settings.ui.SettingsSegmentedButtonGroup(
                        options = subOptions,
                        selectedOption = selectedUltra.rawId,
                        onOptionSelected = { playerSettingsManager.setAnime4kMode(it) },
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
            }
            EnhancerEngine.ART_CNN -> {
                val artCnnAvailability = ShaderAvailabilityValidator.checkEngine(
                    engine = EnhancerEngine.ART_CNN,
                    decoderType = decoderType,
                    useGpuNext = useGpuNext,
                    useVulkan = useVulkan,
                    isVulkanHardwareSupported = isVulkanHardwareSupported,
                )

                Spacer(modifier = Modifier.height(8.dp))
                ListItem(
                    modifier = Modifier.clip(MaterialTheme.shapes.medium).zenithPointerHand().clickable { showArtCnnDialog = true },
                    leadingContent = null,
                    trailingContent = null,
                    overlineContent = null,
                    supportingContent = {
                        Column {
                            Text(stringResource(Res.string.artcnn_model_current_format, currentMode))
                            val disabledReason = artCnnAvailability.reason?.localizedMessage()
                            if (!artCnnAvailability.isAvailable && disabledReason != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = disabledReason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    content = {
                        Text(
                            text = stringResource(Res.string.artcnn_model_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                )

                if (showArtCnnDialog) {
                    val artCnnOptions = listOf(
                        ArtCnnModel.C4F16_FAST to (Res.string.artcnn_model_c4f16 to Res.string.artcnn_model_c4f16_desc),
                        ArtCnnModel.C4F32_HQ to (Res.string.artcnn_model_c4f32 to Res.string.artcnn_model_c4f32_desc),
                    ).map { (model, textRes) ->
                        val availability = ShaderAvailabilityValidator.checkArtCnnModel(
                            model = model,
                            decoderType = decoderType,
                            useGpuNext = useGpuNext,
                            useVulkan = useVulkan,
                            isVulkanHardwareSupported = isVulkanHardwareSupported,
                        )
                        DialogOption(
                            id = model.rawId,
                            title = stringResource(textRes.first),
                            description = stringResource(textRes.second),
                            isEnabled = availability.isAvailable,
                            disabledReason = availability.reason?.localizedMessage(),
                        )
                    }
                    ZenithRadioDialog(
                        title = stringResource(Res.string.artcnn_model_title),
                        options = artCnnOptions,
                        selectedOptionId = if (currentMode.startsWith("C4F16")) ArtCnnModel.C4F16_FAST.rawId else ArtCnnModel.C4F32_HQ.rawId,
                        onOptionSelected = { playerSettingsManager.setAnime4kMode(it) },
                        onDismissRequest = { showArtCnnDialog = false },
                    )
                }
            }
            else -> Unit
        }

        val isDirectHw = decoderType == "mediacodec"
        val postProcessAlpha by animateFloatAsState(
            targetValue = if (isDirectHw) 0.38f else 1f,
            animationSpec = MaterialTheme.zenithMotion.fastEffects(),
            label = "post_process_alpha",
        )
        val krigEnabled by playerSettingsManager.krigBilateralEnabled.collectAsState()
        val casEnabled by playerSettingsManager.casSharpenEnabled.collectAsState()

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(Res.string.post_processing_title),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
        )
        AnimatedVisibility(visible = isDirectHw) {
            Text(
                text = stringResource(Res.string.player_shader_engine_hw_disabled_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Column(modifier = Modifier.fillMaxWidth().alpha(postProcessAlpha)) {
            PostProcessingSwitchRow(
                title = stringResource(Res.string.post_krig_bilateral),
                subtitle = stringResource(Res.string.post_krig_bilateral_desc),
                checked = krigEnabled,
                enabled = !isDirectHw,
                onCheckedChange = { playerSettingsManager.setKrigBilateralEnabled(it) },
            )
            PostProcessingSwitchRow(
                title = stringResource(Res.string.post_cas_sharpen),
                subtitle = stringResource(Res.string.post_cas_sharpen_desc),
                checked = casEnabled,
                enabled = !isDirectHw,
                onCheckedChange = { playerSettingsManager.setCasSharpenEnabled(it) },
            )
        }

        AnimatedVisibility(visible = casEnabled) {
            val strengthState by playerSettingsManager.anime4kStrength.collectAsState()
            var strength by remember(strengthState) { mutableStateOf(strengthState) }
            val motion = MaterialTheme.zenithMotion
            Column(modifier = Modifier.padding(top = 12.dp, bottom = 8.dp).alpha(postProcessAlpha)) {
                val roundedStrength = ((strength * 10).roundToInt() / 10.0).toString()
                AnimatedContent(
                    targetState = roundedStrength,
                    transitionSpec = {
                        (
                            fadeIn(motion.fastEffects()) +
                                slideInVertically(motion.fastSpatial()) { -it / 4 }
                        ) togetherWith (
                            fadeOut(motion.fastEffects()) +
                                slideOutVertically(motion.fastSpatial()) { it / 4 }
                        ) using SizeTransform(clip = false)
                    },
                    label = "post_sharpen_strength",
                ) { value ->
                    Text(
                        text = stringResource(Res.string.post_sharpen_strength_format, value),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val strengthSliderState = remember {
                    androidx.compose.material3.SliderState(
                        value = strength,
                        steps = 29,
                        trackRange = 0.0f..3.0f,
                    )
                }
                strengthSliderState.value = strength
                Slider(
                    state = strengthSliderState,
                    onValueChange = {
                        strength = it
                        playerSettingsManager.setAnime4kStrength(it)
                    },
                    enabled = !isDirectHw,
                )
            }
        }
    }
}

@Composable
private fun PostProcessingSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clip(MaterialTheme.shapes.medium)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                ).padding(vertical = 8.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
        )
    }
}
