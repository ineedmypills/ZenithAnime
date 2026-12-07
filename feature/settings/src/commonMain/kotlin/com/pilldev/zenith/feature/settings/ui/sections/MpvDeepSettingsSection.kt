package com.pilldev.zenith.feature.settings.ui.sections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.EffectInteractionReason
import com.pilldev.zenith.domain.model.EffectInteractionResolution
import com.pilldev.zenith.domain.model.EnhancerEngine
import com.pilldev.zenith.domain.model.InterpolationEngine
import com.pilldev.zenith.domain.model.ShaderAvailabilityValidator
import com.pilldev.zenith.domain.model.ShaderConflictResolution
import com.pilldev.zenith.domain.model.VideoEffectInteractionValidator
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.ui.components.EffectConflictBanner
import com.pilldev.zenith.ui.components.EffectInteractionBanner
import com.pilldev.zenith.ui.components.rememberIsMobile
import com.pilldev.zenith.ui.components.rememberVulkanSupported
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.format.localizedActionLabel
import com.pilldev.zenith.ui.format.localizedMessage
import com.pilldev.zenith.ui.format.localizedSolution
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.enhancer_engine_off
import zenith.core.ui.generated.resources.settings_mpv_anti_ringing_desc
import zenith.core.ui.generated.resources.settings_mpv_anti_ringing_title
import zenith.core.ui.generated.resources.settings_mpv_deep_desc
import zenith.core.ui.generated.resources.settings_mpv_deep_title
import zenith.core.ui.generated.resources.settings_mpv_gpu_next_desc
import zenith.core.ui.generated.resources.settings_mpv_gpu_next_title
import zenith.core.ui.generated.resources.settings_mpv_hq_scaling_desc
import zenith.core.ui.generated.resources.settings_mpv_hq_scaling_title
import zenith.core.ui.generated.resources.settings_mpv_vulkan_desc
import zenith.core.ui.generated.resources.settings_mpv_vulkan_title
import zenith.core.ui.generated.resources.settings_mpv_vulkan_unsupported
import zenith.core.ui.generated.resources.shader_action_disable_vulkan
import zenith.core.ui.generated.resources.shader_action_enable_gpu_next
import zenith.core.ui.generated.resources.shader_action_enable_gpu_next_vulkan
import zenith.core.ui.generated.resources.shader_action_enable_vulkan

@Composable
internal fun MpvDeepSettingsSection(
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
                imageVector = Icons.Outlined.DeveloperMode,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(Res.string.settings_mpv_deep_title),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Text(
            text = stringResource(Res.string.settings_mpv_deep_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )

        val useGpuNext by playerSettingsManager.useGpuNext.collectAsState()
        val isVulkanSupported = rememberVulkanSupported()
        val isMobile = rememberIsMobile()
        val useVulkan by playerSettingsManager.useVulkan.collectAsState()
        val anime4kType by playerSettingsManager.anime4kType.collectAsState()
        val decoderType by playerSettingsManager.decoderType.collectAsState()
        val activeEngine = EnhancerEngine.fromRawId(anime4kType)
        val backendAvailability =
            ShaderAvailabilityValidator.checkRenderBackend(
                useGpuNext = useGpuNext,
                useVulkan = useVulkan,
                isVulkanHardwareSupported = isVulkanSupported,
                isMobile = isMobile,
            )
        val artCnnAvailability =
            ShaderAvailabilityValidator.checkEngine(
                engine = EnhancerEngine.ART_CNN,
                decoderType = decoderType,
                useGpuNext = useGpuNext,
                useVulkan = useVulkan,
                isVulkanHardwareSupported = isVulkanSupported,
                isMobile = isMobile,
            )

        ListItem(
            modifier =
                Modifier
                    .clip(MaterialTheme.shapes.medium)
                    .zenithPointerHand()
                    .toggleable(
                        value = useGpuNext,
                        role = Role.Switch,
                        onValueChange = { enabled -> playerSettingsManager.setUseGpuNext(enabled) },
                    ),
            trailingContent = { Switch(checked = useGpuNext, onCheckedChange = null) },
            supportingContent = {
                Text(
                    text = stringResource(Res.string.settings_mpv_gpu_next_desc),
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = { Text(text = stringResource(Res.string.settings_mpv_gpu_next_title)) },
        )

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )

        ListItem(
            modifier =
                Modifier
                    .alpha(if (isVulkanSupported) 1f else 0.38f)
                    .clip(MaterialTheme.shapes.medium)
                    .zenithPointerHand(enabled = isVulkanSupported)
                    .toggleable(
                        value = useVulkan && isVulkanSupported,
                        enabled = isVulkanSupported,
                        role = Role.Switch,
                        onValueChange = { enabled -> playerSettingsManager.setUseVulkan(enabled) },
                    ),
            trailingContent = {
                Switch(
                    checked = useVulkan && isVulkanSupported,
                    onCheckedChange = null,
                    enabled = isVulkanSupported,
                )
            },
            supportingContent = {
                Text(
                    text =
                        if (isVulkanSupported) {
                            stringResource(Res.string.settings_mpv_vulkan_desc)
                        } else {
                            stringResource(Res.string.settings_mpv_vulkan_unsupported)
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isVulkanSupported) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = { Text(text = stringResource(Res.string.settings_mpv_vulkan_title)) },
        )

        val motion = MaterialTheme.zenithMotion
        AnimatedVisibility(
            visible = !backendAvailability.isAvailable,
            enter = fadeIn(motion.fastEffects()) + expandVertically(motion.defaultSpatial()),
            exit = fadeOut(motion.fastEffects()) + shrinkVertically(motion.defaultSpatial()),
        ) {
            val backendReason = backendAvailability.reason?.localizedMessage()
            if (backendReason != null) {
                EffectConflictBanner(
                    reason = backendReason,
                    solution = backendAvailability.resolution?.localizedSolution(),
                    primaryActionLabel =
                        if (backendAvailability.resolution == ShaderConflictResolution.ENABLE_GPU_NEXT) {
                            stringResource(Res.string.shader_action_enable_gpu_next)
                        } else {
                            null
                        },
                    onPrimaryAction =
                        if (backendAvailability.resolution == ShaderConflictResolution.ENABLE_GPU_NEXT) {
                            { playerSettingsManager.setUseGpuNext(true) }
                        } else {
                            null
                        },
                    secondaryActionLabel = stringResource(Res.string.shader_action_disable_vulkan),
                    onSecondaryAction = { playerSettingsManager.setUseVulkan(false) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = backendAvailability.isAvailable && activeEngine == EnhancerEngine.ART_CNN && !artCnnAvailability.isAvailable,
            enter = fadeIn(motion.fastEffects()) + expandVertically(motion.defaultSpatial()),
            exit = fadeOut(motion.fastEffects()) + shrinkVertically(motion.defaultSpatial()),
        ) {
            val reason = artCnnAvailability.reason?.localizedMessage()
            if (reason != null) {
                val primaryAction: Pair<String, () -> Unit>? =
                    when (artCnnAvailability.resolution) {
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
                        else -> null
                    }
                EffectConflictBanner(
                    reason = reason,
                    solution = artCnnAvailability.resolution?.localizedSolution(),
                    primaryActionLabel = primaryAction?.first,
                    onPrimaryAction = primaryAction?.second,
                    secondaryActionLabel = stringResource(Res.string.enhancer_engine_off),
                    onSecondaryAction = { playerSettingsManager.setAnime4kType(EnhancerEngine.OFF.rawId) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )

        val hqScaling by playerSettingsManager.mpvHighQualityScaling.collectAsState()
        ListItem(
            modifier =
                Modifier
                    .clip(MaterialTheme.shapes.medium)
                    .zenithPointerHand()
                    .toggleable(
                        value = hqScaling,
                        role = Role.Switch,
                        onValueChange = { playerSettingsManager.setMpvHighQualityScaling(it) },
                    ),
            trailingContent = { Switch(checked = hqScaling, onCheckedChange = null) },
            supportingContent = {
                Text(
                    stringResource(Res.string.settings_mpv_hq_scaling_desc),
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = { Text(stringResource(Res.string.settings_mpv_hq_scaling_title)) },
        )

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )

        InterpolationSettingsSection(
            component = component,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )

        val antiRinging by playerSettingsManager.mpvAntiRinging.collectAsState()
        ListItem(
            modifier =
                Modifier
                    .clip(MaterialTheme.shapes.medium)
                    .zenithPointerHand()
                    .toggleable(
                        value = antiRinging,
                        role = Role.Switch,
                        onValueChange = { playerSettingsManager.setMpvAntiRinging(it) },
                    ),
            trailingContent = { Switch(checked = antiRinging, onCheckedChange = null) },
            supportingContent = {
                Text(
                    stringResource(Res.string.settings_mpv_anti_ringing_desc),
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = { Text(stringResource(Res.string.settings_mpv_anti_ringing_title)) },
        )

        val anime4kMode by playerSettingsManager.anime4kMode.collectAsState()
        val krigEnabled by playerSettingsManager.krigBilateralEnabled.collectAsState()
        val casEnabled by playerSettingsManager.casSharpenEnabled.collectAsState()
        val interpolationEngine by playerSettingsManager.activeInterpolationEngine.collectAsState()
        val debandingEnabled by playerSettingsManager.debandingEnabled.collectAsState()
        val sharpnessVal by playerSettingsManager.sharpnessVal.collectAsState()

        val deepIssues =
            VideoEffectInteractionValidator
                .analyze(
                    anime4kType = anime4kType,
                    anime4kMode = anime4kMode,
                    krigBilateralEnabled = krigEnabled,
                    casSharpenEnabled = casEnabled,
                    interpolationEngine = interpolationEngine,
                    mpvHighQualityScaling = hqScaling,
                    debandingEnabled = debandingEnabled,
                    sharpnessVal = sharpnessVal,
                    useGpuNext = useGpuNext,
                    isMobile = isMobile,
                    mpvAntiRinging = antiRinging,
                ).filter {
                    it.reason == EffectInteractionReason.KRIG_OVERRIDES_MPV_CSCALE ||
                        it.reason == EffectInteractionReason.HQ_SCALING_REDUNDANT_WITH_UPSCALER ||
                        it.reason == EffectInteractionReason.ANTIRINGING_REDUNDANT_WITH_SHADERS ||
                        it.reason == EffectInteractionReason.SHARPEN_IGNORED_ON_GPU_NEXT ||
                        it.reason == EffectInteractionReason.HEAVY_UPSCALER_WITH_RIFE_GPU_OVERLOAD ||
                        it.reason == EffectInteractionReason.UPSCALER_WITH_INTERPOLATION_HIGH_LOAD
                }
        deepIssues.forEach { issue ->
            EffectInteractionBanner(
                severity = issue.severity,
                reason = issue.reason.localizedMessage(),
                solution = issue.resolution.localizedSolution(),
                actionLabel = issue.resolution.localizedActionLabel(),
                onAction = {
                    when (issue.resolution) {
                        EffectInteractionResolution.DISABLE_HQ_SCALING -> playerSettingsManager.setMpvHighQualityScaling(false)
                        EffectInteractionResolution.DISABLE_ANTIRINGING -> playerSettingsManager.setMpvAntiRinging(false)
                        EffectInteractionResolution.DISABLE_INTERPOLATION -> playerSettingsManager.setInterpolationEngine(InterpolationEngine.OFF)
                        EffectInteractionResolution.SWITCH_TO_LIGHTER_UPSCALER -> playerSettingsManager.setAnime4kType(EnhancerEngine.RAVU.rawId)
                        EffectInteractionResolution.RESET_MPV_SHARPNESS -> playerSettingsManager.setSharpnessVal(0)
                        else -> Unit
                    }
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
    }
}
