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
import com.pilldev.zenith.domain.model.ArtCnnModel
import com.pilldev.zenith.domain.model.EffectInteractionResolution
import com.pilldev.zenith.domain.model.EnhancerEngine
import com.pilldev.zenith.domain.model.GpuProfile
import com.pilldev.zenith.domain.model.InterpolationEngine
import com.pilldev.zenith.domain.model.ShaderAvailabilityValidator
import com.pilldev.zenith.domain.model.ShaderConflictResolution
import com.pilldev.zenith.domain.model.VideoEffectInteractionValidator
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.ui.components.DialogOption
import com.pilldev.zenith.ui.components.EffectConflictBanner
import com.pilldev.zenith.ui.components.EffectInteractionBanner
import com.pilldev.zenith.ui.components.ZenithRadioDialog
import com.pilldev.zenith.ui.components.rememberIsMobile
import com.pilldev.zenith.ui.components.rememberVulkanSupported
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.format.localizedActionLabel
import com.pilldev.zenith.ui.format.localizedMessage
import com.pilldev.zenith.ui.format.localizedSolution
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.enhancer_engine_3dcgi
import zenith.core.ui.generated.resources.enhancer_engine_3dcgi_desc
import zenith.core.ui.generated.resources.enhancer_engine_anime4k
import zenith.core.ui.generated.resources.enhancer_engine_anime4k_desc
import zenith.core.ui.generated.resources.enhancer_engine_anime4k_ultra
import zenith.core.ui.generated.resources.enhancer_engine_anime4k_ultra_desc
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
import zenith.core.ui.generated.resources.shader_action_disable_effect
import zenith.core.ui.generated.resources.shader_action_disable_vulkan
import zenith.core.ui.generated.resources.shader_action_enable_gpu_next
import zenith.core.ui.generated.resources.shader_action_enable_gpu_next_vulkan
import zenith.core.ui.generated.resources.shader_action_enable_vulkan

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
    val isMobile = rememberIsMobile()
    val isHwDecoder = isMobile && decoderType == "mediacodec"
    var isEngineDialogVisible by rememberSaveable { mutableStateOf(false) }

    val activeEngine = EnhancerEngine.fromRawId(currentType)
    val currentEngineAvailability = ShaderAvailabilityValidator.checkEngine(
        engine = activeEngine,
        decoderType = decoderType,
        useGpuNext = useGpuNext,
        useVulkan = useVulkan,
        isVulkanHardwareSupported = isVulkanHardwareSupported,
        isMobile = isMobile,
    )

    val engineTitle = when (activeEngine) {
        EnhancerEngine.OFF -> stringResource(Res.string.enhancer_engine_off)
        EnhancerEngine.ART_CNN -> stringResource(Res.string.enhancer_engine_artcnn)
        EnhancerEngine.RAVU -> stringResource(Res.string.enhancer_engine_ravu)
        EnhancerEngine.ANIME4K -> stringResource(Res.string.enhancer_engine_anime4k)
        EnhancerEngine.ANIME4K_ULTRA -> stringResource(Res.string.enhancer_engine_anime4k_ultra)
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
                    EnhancerEngine.ANIME4K_ULTRA to (Res.string.enhancer_engine_anime4k_ultra to Res.string.enhancer_engine_anime4k_ultra_desc),
                    EnhancerEngine.ART_CNN to (Res.string.enhancer_engine_artcnn to Res.string.enhancer_engine_artcnn_desc),
                    EnhancerEngine.RAVU to (Res.string.enhancer_engine_ravu to Res.string.enhancer_engine_ravu_desc),
                ).map { (engine, textRes) ->
                    val availability = ShaderAvailabilityValidator.checkEngine(
                        engine = engine,
                        decoderType = decoderType,
                        useGpuNext = useGpuNext,
                        useVulkan = useVulkan,
                        isVulkanHardwareSupported = isVulkanHardwareSupported,
                        isMobile = isMobile,
                    )
                    val disabledReasonText = availability.reason?.localizedMessage()
                    val disabledSolutionText = availability.resolution?.localizedSolution()
                    DialogOption(
                        id = engine.rawId,
                        title = stringResource(textRes.first),
                        description = stringResource(textRes.second),
                        isEnabled = availability.isAvailable,
                        disabledReason =
                            if (disabledReasonText != null && disabledSolutionText != null) {
                                "$disabledReasonText $disabledSolutionText"
                            } else {
                                disabledReasonText
                            },
                    )
                }

            val activeConflictReason = currentEngineAvailability.reason?.localizedMessage()
            if (!currentEngineAvailability.isAvailable && activeConflictReason != null) {
                val resolution = currentEngineAvailability.resolution
                val primaryAction: Pair<String, () -> Unit>? =
                    when (resolution) {
                        ShaderConflictResolution.SWITCH_TO_HW_COPY ->
                            stringResource(Res.string.player_shader_action_switch_to_hw_copy) to {
                                playerSettingsManager.setDecoderType(if (isMobile) "mediacodec-copy" else "auto-copy")
                            }
                        ShaderConflictResolution.ENABLE_GPU_NEXT ->
                            stringResource(Res.string.shader_action_enable_gpu_next) to {
                                playerSettingsManager.setUseGpuNext(true)
                            }
                        ShaderConflictResolution.ENABLE_VULKAN ->
                            stringResource(Res.string.shader_action_enable_vulkan) to {
                                playerSettingsManager.setUseVulkan(true)
                            }
                        ShaderConflictResolution.ENABLE_GPU_NEXT_AND_VULKAN ->
                            stringResource(Res.string.shader_action_enable_gpu_next_vulkan) to {
                                playerSettingsManager.setUseGpuNext(true)
                                playerSettingsManager.setUseVulkan(true)
                            }
                        ShaderConflictResolution.DISABLE_VULKAN ->
                            stringResource(Res.string.shader_action_disable_vulkan) to {
                                playerSettingsManager.setUseVulkan(false)
                            }
                        else -> null
                    }
                EffectConflictBanner(
                    reason = activeConflictReason,
                    solution = resolution?.localizedSolution(),
                    primaryActionLabel = primaryAction?.first,
                    onPrimaryAction = primaryAction?.second,
                    secondaryActionLabel = stringResource(Res.string.shader_action_disable_effect),
                    onSecondaryAction = { playerSettingsManager.setAnime4kType(EnhancerEngine.OFF.rawId) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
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
                            EnhancerEngine.ANIME4K_ULTRA.rawId -> EnhancerEngine.ANIME4K_ULTRA.rawId
                            EnhancerEngine.ART_CNN.rawId -> EnhancerEngine.ART_CNN.rawId
                            EnhancerEngine.RAVU.rawId -> EnhancerEngine.RAVU.rawId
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

        val currentMode by playerSettingsManager.anime4kMode.collectAsState()
        val krigEnabled by playerSettingsManager.krigBilateralEnabled.collectAsState()
        val casEnabled by playerSettingsManager.casSharpenEnabled.collectAsState()
        val interpolationEngine by playerSettingsManager.activeInterpolationEngine.collectAsState()
        val mpvHqScaling by playerSettingsManager.mpvHighQualityScaling.collectAsState()
        val mpvAntiRinging by playerSettingsManager.mpvAntiRinging.collectAsState()
        val ambientModeEnabled by playerSettingsManager.ambientModeEnabled.collectAsState()
        val debandingEnabled by playerSettingsManager.debandingEnabled.collectAsState()
        val sharpnessVal by playerSettingsManager.sharpnessVal.collectAsState()

        val interactionIssues =
            VideoEffectInteractionValidator.analyze(
                anime4kType = currentType,
                anime4kMode = currentMode,
                krigBilateralEnabled = krigEnabled,
                casSharpenEnabled = casEnabled,
                interpolationEngine = interpolationEngine,
                mpvHighQualityScaling = mpvHqScaling,
                debandingEnabled = debandingEnabled,
                sharpnessVal = sharpnessVal,
                useGpuNext = useGpuNext,
                isMobile = isMobile,
                mpvAntiRinging = mpvAntiRinging,
                ambientModeEnabled = ambientModeEnabled,
            )
        interactionIssues.forEach { issue ->
            EffectInteractionBanner(
                severity = issue.severity,
                reason = issue.reason.localizedMessage(),
                solution = issue.resolution.localizedSolution(),
                actionLabel = issue.resolution.localizedActionLabel(),
                onAction = {
                    when (issue.resolution) {
                        EffectInteractionResolution.DISABLE_AMD_CAS -> playerSettingsManager.setCasSharpenEnabled(false)
                        EffectInteractionResolution.DISABLE_KRIG_BILATERAL -> playerSettingsManager.setKrigBilateralEnabled(false)
                        EffectInteractionResolution.DISABLE_HQ_SCALING -> playerSettingsManager.setMpvHighQualityScaling(false)
                        EffectInteractionResolution.DISABLE_ANTIRINGING -> playerSettingsManager.setMpvAntiRinging(false)
                        EffectInteractionResolution.DISABLE_DEBANDING -> playerSettingsManager.setDebandingEnabled(false)
                        EffectInteractionResolution.DISABLE_INTERPOLATION -> playerSettingsManager.setInterpolationEngine(InterpolationEngine.OFF)
                        EffectInteractionResolution.DISABLE_AMBIENT_MODE -> playerSettingsManager.setAmbientModeEnabled(false)
                        EffectInteractionResolution.SWITCH_TO_LIGHTER_UPSCALER -> playerSettingsManager.setAnime4kType(EnhancerEngine.RAVU.rawId)
                        EffectInteractionResolution.SWITCH_ARTCNN_TO_C4F16 -> playerSettingsManager.setAnime4kMode(ArtCnnModel.C4F16_FAST.rawId)
                        EffectInteractionResolution.SWITCH_ANIME4K_TO_OPTIMAL -> playerSettingsManager.setAnime4kMode(GpuProfile.OPTIMAL.rawId)
                        EffectInteractionResolution.RESET_MPV_SHARPNESS -> playerSettingsManager.setSharpnessVal(0)
                    }
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
    }
}
