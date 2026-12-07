package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.ShaderAvailabilityValidator
import com.pilldev.zenith.domain.model.ShaderConflictResolution
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.ui.LocalPlatformInfoProvider
import com.pilldev.zenith.ui.components.EffectConflictBanner
import com.pilldev.zenith.ui.components.rememberVulkanSupported
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.format.localizedMessage
import com.pilldev.zenith.ui.format.localizedSolution
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_shader_action_switch_to_hw_copy
import zenith.core.ui.generated.resources.player_shader_post_cas
import zenith.core.ui.generated.resources.player_shader_post_cas_desc
import zenith.core.ui.generated.resources.player_shader_post_cas_intensity
import zenith.core.ui.generated.resources.player_shader_post_darken
import zenith.core.ui.generated.resources.player_shader_post_darken_desc
import zenith.core.ui.generated.resources.player_shader_post_deblur
import zenith.core.ui.generated.resources.player_shader_post_deblur_desc
import zenith.core.ui.generated.resources.player_shader_post_krig
import zenith.core.ui.generated.resources.player_shader_post_krig_desc
import zenith.core.ui.generated.resources.player_shader_post_thin
import zenith.core.ui.generated.resources.player_shader_post_thin_desc
import zenith.core.ui.generated.resources.player_shader_post_title
import zenith.core.ui.generated.resources.shader_action_enable_gpu_next
import kotlin.math.roundToInt

@Composable
internal fun PlayerShaderPostProcessingSection(
    component: PlayerComponent,
    modifier: Modifier = Modifier,
) {
    val playerSettingsManager = component.playerSettingsManager

    val anime4kStrength by playerSettingsManager.anime4kStrength.collectAsState()
    val krigBilateralEnabled by playerSettingsManager.krigBilateralEnabled.collectAsState()
    val casSharpenEnabled by playerSettingsManager.casSharpenEnabled.collectAsState()
    val decoderType by playerSettingsManager.decoderType.collectAsState()
    val useGpuNext by playerSettingsManager.useGpuNext.collectAsState()
    val useVulkan by playerSettingsManager.useVulkan.collectAsState()
    val isVulkanSupported = rememberVulkanSupported()
    val isDesktop = LocalPlatformInfoProvider.current.platform == AppPlatform.Desktop
    val isMobile = !isDesktop
    val effectiveDecoderType = if (isDesktop && decoderType == "mediacodec") "auto" else decoderType
    val isSoftwareRenderTier by component.player.isSoftwareRenderTier.collectAsState()
    val videoSize by component.player.videoSize.collectAsState()
    val playbackStats by component.player.playbackStats.collectAsState()
    val activeVo = playbackStats.vo.takeIf { it.isNotBlank() }

    val postAvailability =
        ShaderAvailabilityValidator.checkShader(
            shaderName = "KrigBilateral",
            decoderType = effectiveDecoderType,
            useGpuNext = useGpuNext,
            useVulkan = useVulkan,
            isVulkanHardwareSupported = isVulkanSupported,
            isMobile = isMobile,
            isSoftwareRenderTier = isSoftwareRenderTier,
            videoWidth = videoSize.first,
            videoHeight = videoSize.second,
            activeVo = activeVo,
        )
    val contentEnabled = postAvailability.isAvailable
    val titleColor = if (contentEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val descColor = if (contentEnabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.player_shader_post_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                PostProcessingSwitchRow(
                    title = stringResource(Res.string.player_shader_post_krig),
                    description = stringResource(Res.string.player_shader_post_krig_desc),
                    checked = krigBilateralEnabled,
                    enabled = contentEnabled,
                    titleBold = true,
                    onCheckedChange = {
                        playerSettingsManager.setKrigBilateralEnabled(it)
                        component.player.updateAnime4kPostFilters(darken = false, thin = false, deblur = false)
                    },
                )

                Spacer(modifier = Modifier.height(8.dp))

                PostProcessingSwitchRow(
                    title = stringResource(Res.string.player_shader_post_cas),
                    description = stringResource(Res.string.player_shader_post_cas_desc),
                    checked = casSharpenEnabled,
                    enabled = contentEnabled,
                    onCheckedChange = {
                        playerSettingsManager.setCasSharpenEnabled(it)
                        component.player.updateAnime4kPostFilters(darken = false, thin = false, deblur = false)
                    },
                )

                if (casSharpenEnabled) {
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(Res.string.player_shader_post_cas_intensity),
                            style = MaterialTheme.typography.bodyMedium,
                            color = titleColor,
                        )
                        val roundedStrength = ((anime4kStrength * 10).roundToInt() / 10.0)
                        Text(
                            text = "${roundedStrength}x",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (contentEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
                        )
                    }
                    Slider(
                        value = anime4kStrength,
                        enabled = contentEnabled,
                        onValueChange = {
                            playerSettingsManager.setAnime4kStrength(it)
                            component.player.updateShaderOptions(
                                anime4kStrength = it,
                                hdrExposure = 1.0f,
                                hdrContrast = 1.0f,
                            )
                        },
                        valueRange = 0.0f..3.0f,
                    )
                }
            }
        }

        val postConflictReason = postAvailability.reason?.localizedMessage()
        if (!contentEnabled && postConflictReason != null) {
            val primaryAction: Pair<String, () -> Unit>? =
                when (postAvailability.resolution) {
                    ShaderConflictResolution.SWITCH_TO_HW_COPY -> {
                        val targetDecoder = if (isDesktop) "auto-copy" else "mediacodec-copy"
                        stringResource(Res.string.player_shader_action_switch_to_hw_copy) to {
                            playerSettingsManager.setDecoderType(targetDecoder)
                            component.player.updateDecoder(targetDecoder)
                        }
                    }
                    ShaderConflictResolution.ENABLE_GPU_NEXT ->
                        stringResource(Res.string.shader_action_enable_gpu_next) to {
                            playerSettingsManager.setUseGpuNext(true)
                        }
                    else -> null
                }
            Spacer(modifier = Modifier.height(12.dp))
            EffectConflictBanner(
                reason = postConflictReason,
                solution = postAvailability.resolution?.localizedSolution(),
                primaryActionLabel = primaryAction?.first,
                onPrimaryAction = primaryAction?.second,
            )
        }
    }
}

@Composable
private fun PostProcessingSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    titleBold: Boolean = false,
) {
    val titleColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val descColor = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .zenithFocusRing(shape = MaterialTheme.shapes.small, enabled = enabled, focusable = false)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ).minimumInteractiveComponentSize()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (titleBold) FontWeight.SemiBold else FontWeight.Normal,
                color = titleColor,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = descColor,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = null,
        )
    }
}
