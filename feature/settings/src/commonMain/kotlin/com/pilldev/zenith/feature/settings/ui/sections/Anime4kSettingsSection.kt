package com.pilldev.zenith.feature.settings.ui.sections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime4kPreset
import com.pilldev.zenith.domain.model.EnhancerEngine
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
import zenith.core.ui.generated.resources.enhancer_engine_3dcgi
import zenith.core.ui.generated.resources.enhancer_engine_3dcgi_desc
import zenith.core.ui.generated.resources.enhancer_engine_anime4k
import zenith.core.ui.generated.resources.enhancer_engine_anime4k_desc
import zenith.core.ui.generated.resources.enhancer_engine_artcnn
import zenith.core.ui.generated.resources.enhancer_engine_artcnn_desc
import zenith.core.ui.generated.resources.enhancer_engine_cas
import zenith.core.ui.generated.resources.enhancer_engine_cas_desc
import zenith.core.ui.generated.resources.enhancer_engine_gan
import zenith.core.ui.generated.resources.enhancer_engine_gan_desc
import zenith.core.ui.generated.resources.enhancer_engine_off
import zenith.core.ui.generated.resources.enhancer_engine_ravu
import zenith.core.ui.generated.resources.enhancer_engine_ravu_desc
import zenith.core.ui.generated.resources.enhancer_engine_selected_format
import zenith.core.ui.generated.resources.enhancer_engine_title
import zenith.core.ui.generated.resources.player_shader_action_switch_to_hw_copy
import zenith.core.ui.generated.resources.settings_anime4k_active_desc
import zenith.core.ui.generated.resources.settings_anime4k_active_title
import zenith.core.ui.generated.resources.settings_anime4k_gpu_load_warning
import zenith.core.ui.generated.resources.settings_anime4k_hw_disabled_desc
import zenith.core.ui.generated.resources.settings_anime4k_section_desc
import zenith.core.ui.generated.resources.settings_anime4k_section_title

@Composable
internal fun Anime4kSettingsSection(
    component: SettingsComponent,
    modifier: Modifier = Modifier,
) {
    val playerSettingsManager = component.playerSettingsManager
    val currentType by playerSettingsManager.anime4kType.collectAsState()
    val decoderType by playerSettingsManager.decoderType.collectAsState()
    val useGpuNext by playerSettingsManager.useGpuNext.collectAsState()
    val useVulkan by playerSettingsManager.useVulkan.collectAsState()
    val isVulkanHardwareSupported = rememberVulkanSupported()
    val isHwDecoder = decoderType == "mediacodec"
    var isEngineDialogVisible by rememberSaveable { mutableStateOf(false) }

    val activeEngine = EnhancerEngine.fromRawId(currentType)
    val currentEngineAvailability = ShaderAvailabilityValidator.checkEngine(
        engine = activeEngine,
        decoderType = decoderType,
        useGpuNext = useGpuNext,
        useVulkan = useVulkan,
        isVulkanHardwareSupported = isVulkanHardwareSupported,
    )

    val engineTitle = when (activeEngine) {
        EnhancerEngine.OFF -> stringResource(Res.string.enhancer_engine_off)
        EnhancerEngine.ART_CNN -> stringResource(Res.string.enhancer_engine_artcnn)
        EnhancerEngine.GAN -> stringResource(Res.string.enhancer_engine_gan)
        EnhancerEngine.RAVU -> stringResource(Res.string.enhancer_engine_ravu)
        EnhancerEngine.CGI_3D -> stringResource(Res.string.enhancer_engine_3dcgi)
        EnhancerEngine.AMD_CAS -> stringResource(Res.string.enhancer_engine_cas)
        EnhancerEngine.ANIME4K -> stringResource(Res.string.enhancer_engine_anime4k)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.LightMode,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(Res.string.settings_anime4k_section_title),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Text(
            text = stringResource(Res.string.settings_anime4k_section_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )

        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.Info,
                    null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(Res.string.settings_anime4k_gpu_load_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }

        val hwRowAlpha by animateFloatAsState(
            targetValue = if (isHwDecoder) 0.38f else 1f,
            animationSpec = MaterialTheme.zenithMotion.fastEffects(),
            label = "anime4k_hw_alpha",
        )
        ListItem(
            modifier =
                Modifier
                    .alpha(hwRowAlpha)
                    .clip(MaterialTheme.shapes.medium)
                    .zenithPointerHand(enabled = !isHwDecoder)
                    .toggleable(
                        value = activeEngine != EnhancerEngine.OFF && !isHwDecoder,
                        enabled = !isHwDecoder,
                        role = Role.Switch,
                        onValueChange = { checked ->
                            if (checked) {
                                playerSettingsManager.setAnime4kType(Anime4kPreset.MODE_A.rawId)
                            } else {
                                playerSettingsManager.setAnime4kType(EnhancerEngine.OFF.rawId)
                            }
                        },
                    ),
            trailingContent = {
                Switch(
                    checked = activeEngine != EnhancerEngine.OFF && !isHwDecoder,
                    onCheckedChange = null,
                    enabled = !isHwDecoder,
                )
            },
            supportingContent = {
                Text(
                    if (isHwDecoder) {
                        stringResource(Res.string.settings_anime4k_hw_disabled_desc)
                    } else {
                        stringResource(Res.string.settings_anime4k_active_desc)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isHwDecoder) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = {
                Text(
                    text = stringResource(Res.string.settings_anime4k_active_title),
                )
            },
        )

        val motion = MaterialTheme.zenithMotion
        AnimatedVisibility(
            visible = isHwDecoder,
            enter = fadeIn(motion.fastEffects()) + expandVertically(motion.defaultSpatial()),
            exit = fadeOut(motion.fastEffects()) + shrinkVertically(motion.defaultSpatial()),
        ) {
            OutlinedButton(
                onClick = { playerSettingsManager.setDecoderType("mediacodec-copy") },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).defaultMinSize(minHeight = 44.dp).zenithPointerHand(),
                shape = CircleShape,
            ) {
                Text(stringResource(Res.string.player_shader_action_switch_to_hw_copy))
            }
        }

        if (activeEngine != EnhancerEngine.OFF) {
            val engineOptions =
                listOf(
                    EnhancerEngine.ANIME4K to (Res.string.enhancer_engine_anime4k to Res.string.enhancer_engine_anime4k_desc),
                    EnhancerEngine.ART_CNN to (Res.string.enhancer_engine_artcnn to Res.string.enhancer_engine_artcnn_desc),
                    EnhancerEngine.GAN to (Res.string.enhancer_engine_gan to Res.string.enhancer_engine_gan_desc),
                    EnhancerEngine.RAVU to (Res.string.enhancer_engine_ravu to Res.string.enhancer_engine_ravu_desc),
                    EnhancerEngine.CGI_3D to (Res.string.enhancer_engine_3dcgi to Res.string.enhancer_engine_3dcgi_desc),
                    EnhancerEngine.AMD_CAS to (Res.string.enhancer_engine_cas to Res.string.enhancer_engine_cas_desc),
                ).map { (engine, textRes) ->
                    val availability = ShaderAvailabilityValidator.checkEngine(
                        engine = engine,
                        decoderType = decoderType,
                        useGpuNext = useGpuNext,
                        useVulkan = useVulkan,
                        isVulkanHardwareSupported = isVulkanHardwareSupported,
                    )
                    DialogOption(
                        id = engine.rawId,
                        title = stringResource(textRes.first),
                        description = stringResource(textRes.second),
                        isEnabled = availability.isAvailable,
                        disabledReason = availability.reason?.localizedMessage(),
                    )
                }

            ListItem(
                modifier =
                    Modifier
                        .alpha(hwRowAlpha)
                        .clip(MaterialTheme.shapes.medium)
                        .zenithPointerHand(enabled = !isHwDecoder)
                        .clickable(enabled = !isHwDecoder) { isEngineDialogVisible = true },
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                },
                supportingContent = {
                    Column {
                        Text(stringResource(Res.string.enhancer_engine_selected_format, engineTitle))
                        val disabledReason = currentEngineAvailability.reason?.localizedMessage()
                        if (!currentEngineAvailability.isAvailable && disabledReason != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = disabledReason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = {
                    Text(text = stringResource(Res.string.enhancer_engine_title))
                },
            )

            if (isEngineDialogVisible && !isHwDecoder) {
                ZenithRadioDialog(
                    title = stringResource(Res.string.enhancer_engine_title),
                    options = engineOptions,
                    selectedOptionId = activeEngine.rawId,
                    onOptionSelected = { selected ->
                        val newType = when (selected) {
                            EnhancerEngine.ART_CNN.rawId -> EnhancerEngine.ART_CNN.rawId
                            EnhancerEngine.GAN.rawId -> EnhancerEngine.GAN.rawId
                            EnhancerEngine.RAVU.rawId -> EnhancerEngine.RAVU.rawId
                            EnhancerEngine.CGI_3D.rawId -> EnhancerEngine.CGI_3D.rawId
                            EnhancerEngine.AMD_CAS.rawId -> EnhancerEngine.AMD_CAS.rawId
                            else -> if (Anime4kPreset.entries.any { it.rawId == currentType }) currentType else Anime4kPreset.MODE_A.rawId
                        }
                        playerSettingsManager.setAnime4kType(newType)
                    },
                    onDismissRequest = { isEngineDialogVisible = false },
                )
            }

            Anime4kAdvancedConfig(
                component = component,
                activeEngine = activeEngine,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}
