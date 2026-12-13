package com.pilldev.zenith.feature.settings.ui.sections

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.ui.components.DialogOption
import com.pilldev.zenith.ui.components.ZenithRadioDialog
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_ambient_intensity_title
import zenith.core.ui.generated.resources.player_ambient_mode_desc
import zenith.core.ui.generated.resources.player_ambient_mode_title
import zenith.core.ui.generated.resources.player_audio_normalization_desc
import zenith.core.ui.generated.resources.player_audio_normalization_title
import zenith.core.ui.generated.resources.player_shader_action_switch_to_hw_copy
import zenith.core.ui.generated.resources.player_shader_engine_hw_disabled_warning
import zenith.core.ui.generated.resources.player_video_debanding_desc
import zenith.core.ui.generated.resources.player_video_debanding_title
import zenith.core.ui.generated.resources.player_video_decoder_auto
import zenith.core.ui.generated.resources.player_video_decoder_hw_copy
import zenith.core.ui.generated.resources.player_video_decoder_mediacodec
import zenith.core.ui.generated.resources.player_video_decoder_sw
import zenith.core.ui.generated.resources.player_video_decoder_type
import zenith.core.ui.generated.resources.settings_player_current_decoder_format
import zenith.core.ui.generated.resources.settings_player_playback_desc
import zenith.core.ui.generated.resources.settings_section_player_title

@Composable
internal fun PlayerVideoProcessingSettings(
    component: SettingsComponent,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.zenithMotion
    val deviceCapabilities = com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities.current
    val mpvAvailability = remember(deviceCapabilities) {
        com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
            optionId = com.pilldev.zenith.domain.model.AppOptionId.MPV_ENGINE_SECTION,
            capabilities = deviceCapabilities,
            providers = com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
            input = com.pilldev.zenith.domain.model.OptionCompatibilityInput(),
        )
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (mpvAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Blocked) {
            com.pilldev.zenith.ui.compatibility.GroupBlockBanner(
                availability = mpvAvailability,
                testTag = "notice_mpv_missing",
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth().animateContentSize(motion.defaultSpatial()),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Anime4kSettingsSection(
                component = component,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth().animateContentSize(motion.defaultSpatial()),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            PlayerDecoderAndAudioCard(component = component)
        }

        Surface(
            modifier = Modifier.fillMaxWidth().animateContentSize(motion.defaultSpatial()),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            ColorCorrectionSettingsSection(
                component = component,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth().animateContentSize(motion.defaultSpatial()),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            MpvDeepSettingsSection(
                component = component,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun PlayerDecoderAndAudioCard(component: SettingsComponent) {
    val playerSettingsManager = component.playerSettingsManager
    val motion = MaterialTheme.zenithMotion
    val currentDecoder by playerSettingsManager.decoderType.collectAsState()
    val deviceCapabilities = com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities.current
    val decoderOptions = remember(deviceCapabilities.platform) {
        if (deviceCapabilities.platform == com.pilldev.zenith.domain.model.AppPlatform.Desktop) {
            listOf(
                DialogOption("auto", "Auto", "Automatic hardware/software decoding"),
                DialogOption("auto-copy", "HW+", "Hardware decode with copy-back for shaders & filters"),
                DialogOption("no", "SW", "Software CPU decoding"),
            )
        } else {
            listOf(
                DialogOption("auto", "Auto", "Automatic"),
                DialogOption("mediacodec-copy", "HW+", "Hardware+ (Copy)"),
                DialogOption("mediacodec", "HW", "Direct MediaCodec"),
                DialogOption("no", "SW", "Software"),
            )
        }
    }
    val currentDecoderTitle = decoderOptions.find { it.id == currentDecoder }?.title ?: "Auto"
    val isDecoderDialogVisible = remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(Res.string.settings_section_player_title),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Text(
            text = stringResource(Res.string.settings_player_playback_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )

        ListItem(
            modifier = Modifier
                .clip(MaterialTheme.shapes.medium)
                .zenithPointerHand()
                .clickable { isDecoderDialogVisible.value = true },
            content = { Text(stringResource(Res.string.player_video_decoder_type)) },
            supportingContent = {
                Text(stringResource(Res.string.settings_player_current_decoder_format, currentDecoderTitle))
            },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )

        if (isDecoderDialogVisible.value) {
            ZenithRadioDialog(
                title = stringResource(Res.string.player_video_decoder_type),
                options = decoderOptions,
                selectedOptionId = currentDecoder,
                onOptionSelected = { playerSettingsManager.setDecoderType(it) },
                onDismissRequest = { isDecoderDialogVisible.value = false },
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )

        val isDirectHw = currentDecoder == "mediacodec"
        val isDebandingEnabled by playerSettingsManager.debandingEnabled.collectAsState()
        val debandingAlpha by animateFloatAsState(
            targetValue = if (isDirectHw) 0.38f else 1f,
            animationSpec = motion.fastEffects(),
            label = "debanding_alpha",
        )
        ListItem(
            modifier = Modifier
                .alpha(debandingAlpha)
                .clip(MaterialTheme.shapes.medium)
                .zenithPointerHand(enabled = !isDirectHw)
                .toggleable(
                    value = isDebandingEnabled,
                    enabled = !isDirectHw,
                    role = Role.Switch,
                    onValueChange = { playerSettingsManager.setDebandingEnabled(it) },
                ),
            content = { Text(stringResource(Res.string.player_video_debanding_title)) },
            supportingContent = {
                Text(
                    text = if (isDirectHw) {
                        stringResource(Res.string.player_shader_engine_hw_disabled_warning)
                    } else {
                        stringResource(Res.string.player_video_debanding_desc)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDirectHw) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            },
            trailingContent = {
                Switch(
                    checked = isDebandingEnabled,
                    onCheckedChange = null,
                    enabled = !isDirectHw,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
        AnimatedVisibility(
            visible = isDirectHw,
            enter = fadeIn(motion.fastEffects()) + androidx.compose.animation.expandVertically(motion.defaultSpatial()),
            exit = fadeOut(motion.fastEffects()) + androidx.compose.animation.shrinkVertically(motion.defaultSpatial()),
        ) {
            OutlinedButton(
                onClick = { playerSettingsManager.setDecoderType("mediacodec-copy") },
                shape = CircleShape,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .defaultMinSize(minHeight = 44.dp)
                    .zenithPointerHand(),
            ) {
                Text(stringResource(Res.string.player_shader_action_switch_to_hw_copy))
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )

        val isVolumeNormEnabled by playerSettingsManager.volumeNormalization.collectAsState()
        ListItem(
            modifier = Modifier
                .clip(MaterialTheme.shapes.medium)
                .zenithPointerHand()
                .toggleable(
                    value = isVolumeNormEnabled,
                    role = Role.Switch,
                    onValueChange = { playerSettingsManager.setVolumeNormalization(it) },
                ),
            content = { Text(stringResource(Res.string.player_audio_normalization_title)) },
            supportingContent = {
                Text(
                    stringResource(Res.string.player_audio_normalization_desc),
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            trailingContent = { Switch(checked = isVolumeNormEnabled, onCheckedChange = null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )

        val isAmbientEnabled by playerSettingsManager.ambientModeEnabled.collectAsState()
        val ambientIntensity by playerSettingsManager.ambientModeIntensity.collectAsState()
        ListItem(
            modifier = Modifier
                .clip(MaterialTheme.shapes.medium)
                .zenithPointerHand()
                .toggleable(
                    value = isAmbientEnabled,
                    role = Role.Switch,
                    onValueChange = { playerSettingsManager.setAmbientModeEnabled(it) },
                ),
            content = { Text(stringResource(Res.string.player_ambient_mode_title)) },
            supportingContent = {
                Text(
                    stringResource(Res.string.player_ambient_mode_desc),
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            trailingContent = { Switch(checked = isAmbientEnabled, onCheckedChange = null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
        AnimatedVisibility(
            visible = isAmbientEnabled,
            enter = fadeIn(motion.fastEffects()) + androidx.compose.animation.expandVertically(motion.defaultSpatial()),
            exit = fadeOut(motion.fastEffects()) + androidx.compose.animation.shrinkVertically(motion.defaultSpatial()),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                val intensityPercent = (ambientIntensity * 100).toInt()
                val intensityTitle = stringResource(Res.string.player_ambient_intensity_title)
                AnimatedContent(
                    targetState = intensityPercent,
                    transitionSpec = {
                        (
                            fadeIn(motion.fastEffects()) +
                                slideInVertically(motion.fastSpatial()) { -it / 4 }
                        ) togetherWith (
                            fadeOut(motion.fastEffects()) +
                                slideOutVertically(motion.fastSpatial()) { it / 4 }
                        ) using SizeTransform(clip = false)
                    },
                    label = "ambient_intensity_label",
                ) { percent ->
                    Text(
                        text = "$intensityTitle: $percent%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                val ambientSliderState = remember {
                    androidx.compose.material3.SliderState(
                        value = ambientIntensity,
                        trackRange = 0.2f..1.0f,
                    )
                }
                ambientSliderState.value = ambientIntensity
                Slider(
                    state = ambientSliderState,
                    onValueChange = { playerSettingsManager.setAmbientModeIntensity(it) },
                )
            }
        }
    }
}
