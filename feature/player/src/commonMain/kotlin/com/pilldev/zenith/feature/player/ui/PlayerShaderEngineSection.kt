package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import com.pilldev.zenith.domain.model.Anime4kPreset
import com.pilldev.zenith.domain.model.Anime4kUltraPreset
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.ArtCnnModel
import com.pilldev.zenith.domain.model.EnhancerEngine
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
import zenith.core.ui.generated.resources.player_shader_engine_anime4k_desc
import zenith.core.ui.generated.resources.player_shader_engine_anime4k_ultra_desc
import zenith.core.ui.generated.resources.player_shader_engine_artcnn_desc
import zenith.core.ui.generated.resources.player_shader_engine_off
import zenith.core.ui.generated.resources.player_shader_engine_off_desc
import zenith.core.ui.generated.resources.player_shader_engine_ravu_desc
import zenith.core.ui.generated.resources.player_shader_engine_title
import zenith.core.ui.generated.resources.shader_action_disable_effect
import zenith.core.ui.generated.resources.shader_action_disable_vulkan
import zenith.core.ui.generated.resources.shader_action_enable_gpu_next
import zenith.core.ui.generated.resources.shader_action_enable_gpu_next_vulkan
import zenith.core.ui.generated.resources.shader_action_enable_vulkan

private data class EngineOption(
    val engine: EnhancerEngine,
    val title: String,
    val description: String,
)

@Composable
internal fun PlayerShaderEngineSection(
    component: PlayerComponent,
    modifier: Modifier = Modifier,
) {
    val playerSettingsManager = component.playerSettingsManager
    val anime4kType by playerSettingsManager.anime4kType.collectAsState()
    val anime4kMode by playerSettingsManager.anime4kMode.collectAsState()
    val decoderType by playerSettingsManager.decoderType.collectAsState()
    val useGpuNext by playerSettingsManager.useGpuNext.collectAsState()
    val useVulkan by playerSettingsManager.useVulkan.collectAsState()
    val isVulkanHardwareSupported = rememberVulkanSupported()
    val isDesktop = LocalPlatformInfoProvider.current.platform == AppPlatform.Desktop
    val isMobile = !isDesktop
    val effectiveDecoderType = if (isDesktop && decoderType == "mediacodec") "auto" else decoderType
    val isSoftwareRenderTier by component.player.isSoftwareRenderTier.collectAsState()
    val videoSize by component.player.videoSize.collectAsState()
    val playbackStats by component.player.playbackStats.collectAsState()
    val runtimeConflict by component.player.shaderConflict.collectAsState()
    val activeVo = playbackStats.vo.takeIf { it.isNotBlank() }

    val activeEngine = EnhancerEngine.fromRawId(anime4kType)
    val activeAvailability =
        ShaderAvailabilityValidator.checkEngine(
            engine = activeEngine,
            decoderType = effectiveDecoderType,
            useGpuNext = useGpuNext,
            useVulkan = useVulkan,
            isVulkanHardwareSupported = isVulkanHardwareSupported,
            isMobile = isMobile,
            isSoftwareRenderTier = isSoftwareRenderTier,
            videoWidth = videoSize.first,
            videoHeight = videoSize.second,
            activeVo = activeVo,
        )
    val effectiveConflict = runtimeConflict ?: activeAvailability.takeIf { !it.isAvailable }

    val engines = listOf(
        EngineOption(EnhancerEngine.OFF, stringResource(Res.string.player_shader_engine_off), stringResource(Res.string.player_shader_engine_off_desc)),
        EngineOption(EnhancerEngine.ANIME4K, "Anime4K", stringResource(Res.string.player_shader_engine_anime4k_desc)),
        EngineOption(EnhancerEngine.ANIME4K_ULTRA, "Anime4K-Ultra", stringResource(Res.string.player_shader_engine_anime4k_ultra_desc)),
        EngineOption(EnhancerEngine.ART_CNN, "ArtCNN", stringResource(Res.string.player_shader_engine_artcnn_desc)),
        EngineOption(EnhancerEngine.RAVU, "RAVU", stringResource(Res.string.player_shader_engine_ravu_desc)),
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.player_shader_engine_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.padding(8.dp).selectableGroup()) {
                engines.forEach { option ->
                    val availability = ShaderAvailabilityValidator.checkEngine(
                        engine = option.engine,
                        decoderType = effectiveDecoderType,
                        useGpuNext = useGpuNext,
                        useVulkan = useVulkan,
                        isVulkanHardwareSupported = isVulkanHardwareSupported,
                        isMobile = isMobile,
                        isSoftwareRenderTier = isSoftwareRenderTier,
                        videoWidth = videoSize.first,
                        videoHeight = videoSize.second,
                        activeVo = activeVo,
                    )
                    val isSelected = activeEngine == option.engine
                    val isEnabled = availability.isAvailable

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .zenithFocusRing(shape = MaterialTheme.shapes.small, enabled = isEnabled, focusable = false)
                            .selectable(
                                selected = isSelected,
                                enabled = isEnabled,
                                role = Role.RadioButton,
                                onClick = {
                                    when (option.engine) {
                                        EnhancerEngine.OFF -> {
                                            playerSettingsManager.setAnime4kType(EnhancerEngine.OFF.rawId)
                                            component.player.updateAnime4kPreset(EnhancerEngine.OFF.rawId, anime4kMode)
                                        }
                                        EnhancerEngine.ANIME4K -> {
                                            val newType = if (EnhancerEngine.fromRawId(anime4kType) == EnhancerEngine.ANIME4K) anime4kType else Anime4kPreset.MODE_A.rawId
                                            playerSettingsManager.setAnime4kType(newType)
                                            component.player.updateAnime4kPreset(newType, anime4kMode)
                                        }
                                        EnhancerEngine.ANIME4K_ULTRA -> {
                                            val newMode = Anime4kUltraPreset.fromRawId(anime4kMode).rawId
                                            playerSettingsManager.setAnime4kType(EnhancerEngine.ANIME4K_ULTRA.rawId)
                                            playerSettingsManager.setAnime4kMode(newMode)
                                            component.player.updateAnime4kPreset(EnhancerEngine.ANIME4K_ULTRA.rawId, newMode)
                                        }
                                        EnhancerEngine.ART_CNN -> {
                                            val newMode = if (anime4kMode.startsWith("C4F16") || anime4kMode.startsWith("C4F32")) anime4kMode else ArtCnnModel.C4F16_FAST.rawId
                                            playerSettingsManager.setAnime4kType(EnhancerEngine.ART_CNN.rawId)
                                            playerSettingsManager.setAnime4kMode(newMode)
                                            component.player.updateAnime4kPreset(EnhancerEngine.ART_CNN.rawId, newMode)
                                        }
                                        EnhancerEngine.RAVU -> {
                                            playerSettingsManager.setAnime4kType(EnhancerEngine.RAVU.rawId)
                                            component.player.updateAnime4kPreset(EnhancerEngine.RAVU.rawId, anime4kMode)
                                        }
                                    }
                                },
                            ).minimumInteractiveComponentSize()
                            .padding(vertical = 6.dp, horizontal = 8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = null,
                                enabled = isEnabled,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = when {
                                        !isEnabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isEnabled) 1.0f else 0.38f),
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

        val conflictReason = effectiveConflict?.reason?.localizedMessage()
        if (conflictReason != null) {
            val conflictResolution = effectiveConflict.resolution
            val solutionText = conflictResolution?.localizedSolution()
            val primaryAction: Pair<String, () -> Unit>? =
                when (conflictResolution) {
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
            val secondaryAction: Pair<String, () -> Unit>? =
                if (activeEngine != EnhancerEngine.OFF) {
                    stringResource(Res.string.shader_action_disable_effect) to {
                        playerSettingsManager.setAnime4kType(EnhancerEngine.OFF.rawId)
                        component.player.updateAnime4kPreset(EnhancerEngine.OFF.rawId, anime4kMode)
                    }
                } else {
                    null
                }

            Spacer(modifier = Modifier.height(12.dp))
            EffectConflictBanner(
                reason = conflictReason,
                solution = solutionText,
                primaryActionLabel = primaryAction?.first,
                onPrimaryAction = primaryAction?.second,
                secondaryActionLabel = secondaryAction?.first,
                onSecondaryAction = secondaryAction?.second,
            )
        }
    }
}
