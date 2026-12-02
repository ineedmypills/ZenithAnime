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
import com.pilldev.zenith.domain.model.EnhancerEngine
import com.pilldev.zenith.domain.model.ShaderAvailabilityValidator
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.ui.components.rememberVulkanSupported
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.format.localizedMessage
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
        val useVulkan by playerSettingsManager.useVulkan.collectAsState()
        val anime4kType by playerSettingsManager.anime4kType.collectAsState()
        val decoderType by playerSettingsManager.decoderType.collectAsState()
        val activeEngine = EnhancerEngine.fromRawId(anime4kType)
        val artCnnAvailability =
            ShaderAvailabilityValidator.checkEngine(
                engine = EnhancerEngine.ART_CNN,
                decoderType = decoderType,
                useGpuNext = useGpuNext,
                useVulkan = useVulkan,
                isVulkanHardwareSupported = isVulkanSupported,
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
            visible = activeEngine == EnhancerEngine.ART_CNN && !artCnnAvailability.isAvailable,
            enter = fadeIn(motion.fastEffects()) + expandVertically(motion.defaultSpatial()),
            exit = fadeOut(motion.fastEffects()) + shrinkVertically(motion.defaultSpatial()),
        ) {
            val reason = artCnnAvailability.reason?.localizedMessage()
            if (reason != null) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { playerSettingsManager.setAnime4kType(EnhancerEngine.OFF.rawId) },
                                modifier = Modifier.defaultMinSize(minHeight = 44.dp).zenithPointerHand(),
                                shape = CircleShape,
                            ) {
                                Text(stringResource(Res.string.enhancer_engine_off))
                            }
                        }
                    }
                }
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
    }
}
