package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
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
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.ArtCnnModel
import com.pilldev.zenith.domain.model.EnhancerEngine
import com.pilldev.zenith.domain.model.GanPreset
import com.pilldev.zenith.domain.model.GpuProfile
import com.pilldev.zenith.domain.model.ShaderAvailabilityValidator
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.LocalPlatformInfoProvider
import com.pilldev.zenith.ui.components.rememberVulkanSupported
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.format.localizedMessage
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_a
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_a_desc
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_aa
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_aa_desc
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_b
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_b_desc
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_bb
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_bb_desc
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_c
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_c_desc
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_ca
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_ca_desc
import zenith.core.ui.generated.resources.player_shader_anime4k_preset_title
import zenith.core.ui.generated.resources.player_shader_artcnn_c4f16
import zenith.core.ui.generated.resources.player_shader_artcnn_c4f16_desc
import zenith.core.ui.generated.resources.player_shader_artcnn_c4f32
import zenith.core.ui.generated.resources.player_shader_artcnn_c4f32_desc
import zenith.core.ui.generated.resources.player_shader_artcnn_model_title
import zenith.core.ui.generated.resources.player_shader_gan_mode_title
import zenith.core.ui.generated.resources.player_shader_gan_restore_ul
import zenith.core.ui.generated.resources.player_shader_gan_restore_ul_desc
import zenith.core.ui.generated.resources.player_shader_gan_restore_uul
import zenith.core.ui.generated.resources.player_shader_gan_restore_uul_desc
import zenith.core.ui.generated.resources.player_shader_gan_upscale_2x
import zenith.core.ui.generated.resources.player_shader_gan_upscale_2x_desc
import zenith.core.ui.generated.resources.player_shader_gan_upscale_3x
import zenith.core.ui.generated.resources.player_shader_gan_upscale_3x_desc
import zenith.core.ui.generated.resources.player_shader_gan_upscale_4x
import zenith.core.ui.generated.resources.player_shader_gan_upscale_4x_desc
import zenith.core.ui.generated.resources.player_shader_gpu_profile_high
import zenith.core.ui.generated.resources.player_shader_gpu_profile_light
import zenith.core.ui.generated.resources.player_shader_gpu_profile_maximum
import zenith.core.ui.generated.resources.player_shader_gpu_profile_optimal
import zenith.core.ui.generated.resources.player_shader_gpu_profile_title

@Composable
internal fun PlayerShaderSettingsTab(
    component: PlayerComponent,
    state: PlayerStore.State,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val playerSettingsManager = component.playerSettingsManager

    val anime4kType by playerSettingsManager.anime4kType.collectAsState()
    val anime4kMode by playerSettingsManager.anime4kMode.collectAsState()
    val decoderType by playerSettingsManager.decoderType.collectAsState()
    val useGpuNext by playerSettingsManager.useGpuNext.collectAsState()
    val useVulkan by playerSettingsManager.useVulkan.collectAsState()
    val isVulkanHardwareSupported = rememberVulkanSupported()
    val isDesktop = LocalPlatformInfoProvider.current.platform == AppPlatform.Desktop
    val isHwDecoder = !isDesktop && decoderType == "mediacodec"
    val effectiveDecoderType = if (isDesktop && decoderType == "mediacodec") "auto" else decoderType

    val activeEngine = EnhancerEngine.fromRawId(anime4kType)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PlayerShaderEngineSection(component = component)

        if (activeEngine != EnhancerEngine.OFF && !isHwDecoder) {
            when (activeEngine) {
                EnhancerEngine.ANIME4K -> {
                    Text(
                        text = stringResource(Res.string.player_shader_anime4k_preset_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    val anime4kPresets = listOf(
                        Anime4kPreset.MODE_A to (stringResource(Res.string.player_shader_anime4k_mode_a) to stringResource(Res.string.player_shader_anime4k_mode_a_desc)),
                        Anime4kPreset.MODE_B to (stringResource(Res.string.player_shader_anime4k_mode_b) to stringResource(Res.string.player_shader_anime4k_mode_b_desc)),
                        Anime4kPreset.MODE_C to (stringResource(Res.string.player_shader_anime4k_mode_c) to stringResource(Res.string.player_shader_anime4k_mode_c_desc)),
                        Anime4kPreset.MODE_A_A to (stringResource(Res.string.player_shader_anime4k_mode_aa) to stringResource(Res.string.player_shader_anime4k_mode_aa_desc)),
                        Anime4kPreset.MODE_B_B to (stringResource(Res.string.player_shader_anime4k_mode_bb) to stringResource(Res.string.player_shader_anime4k_mode_bb_desc)),
                        Anime4kPreset.MODE_C_A to (stringResource(Res.string.player_shader_anime4k_mode_ca) to stringResource(Res.string.player_shader_anime4k_mode_ca_desc)),
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(modifier = Modifier.padding(8.dp).selectableGroup()) {
                            anime4kPresets.forEach { (preset, texts) ->
                                val isSelected = anime4kType == preset.rawId
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false)
                                        .selectable(
                                            selected = isSelected,
                                            role = Role.RadioButton,
                                            onClick = {
                                                playerSettingsManager.setAnime4kType(preset.rawId)
                                                component.player.updateAnime4kPreset(preset.rawId, anime4kMode)
                                            },
                                        ).minimumInteractiveComponentSize()
                                        .padding(vertical = 6.dp, horizontal = 8.dp),
                                ) {
                                    RadioButton(selected = isSelected, onClick = null)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = texts.first,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = texts.second,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(Res.string.player_shader_gpu_profile_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    val gpuProfiles = listOf(
                        GpuProfile.LIGHT.rawId to stringResource(Res.string.player_shader_gpu_profile_light),
                        GpuProfile.OPTIMAL.rawId to stringResource(Res.string.player_shader_gpu_profile_optimal),
                        GpuProfile.HIGH.rawId to stringResource(Res.string.player_shader_gpu_profile_high),
                        GpuProfile.MAXIMUM.rawId to stringResource(Res.string.player_shader_gpu_profile_maximum),
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(modifier = Modifier.padding(8.dp).selectableGroup()) {
                            gpuProfiles.forEach { (profileId, title) ->
                                val isSelected = anime4kMode == profileId
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false)
                                        .selectable(
                                            selected = isSelected,
                                            role = Role.RadioButton,
                                            onClick = {
                                                playerSettingsManager.setAnime4kMode(profileId)
                                                component.player.updateAnime4kPreset(anime4kType, profileId)
                                            },
                                        ).minimumInteractiveComponentSize()
                                        .padding(vertical = 6.dp, horizontal = 8.dp),
                                ) {
                                    RadioButton(selected = isSelected, onClick = null)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
                EnhancerEngine.ART_CNN -> {
                    Text(
                        text = stringResource(Res.string.player_shader_artcnn_model_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    val artCnnModels = listOf(
                        ArtCnnModel.C4F16_FAST to (stringResource(Res.string.player_shader_artcnn_c4f16) to stringResource(Res.string.player_shader_artcnn_c4f16_desc)),
                        ArtCnnModel.C4F32_HQ to (stringResource(Res.string.player_shader_artcnn_c4f32) to stringResource(Res.string.player_shader_artcnn_c4f32_desc)),
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(modifier = Modifier.padding(8.dp).selectableGroup()) {
                            artCnnModels.forEach { (model, texts) ->
                                val availability = ShaderAvailabilityValidator.checkArtCnnModel(
                                    model = model,
                                    decoderType = effectiveDecoderType,
                                    useGpuNext = useGpuNext,
                                    useVulkan = useVulkan,
                                    isVulkanHardwareSupported = isVulkanHardwareSupported,
                                )
                                val isSelected = anime4kMode == model.rawId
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
                                                playerSettingsManager.setAnime4kMode(model.rawId)
                                                component.player.updateAnime4kPreset(EnhancerEngine.ART_CNN.rawId, model.rawId)
                                            },
                                        ).minimumInteractiveComponentSize()
                                        .padding(vertical = 6.dp, horizontal = 8.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        RadioButton(selected = isSelected, onClick = null, enabled = isEnabled)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = texts.first,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                color = when {
                                                    !isEnabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                            Text(
                                                text = texts.second,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isEnabled) 1.0f else 0.38f),
                                            )
                                        }
                                    }
                                    val reason = availability.reason?.localizedMessage()
                                    if (!isEnabled && reason != null) {
                                        Text(
                                            text = reason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.padding(start = 36.dp, top = 2.dp, bottom = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                EnhancerEngine.GAN -> {
                    Text(
                        text = stringResource(Res.string.player_shader_gan_mode_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    val ganPresets = listOf(
                        GanPreset.RESTORE_UL to (stringResource(Res.string.player_shader_gan_restore_ul) to stringResource(Res.string.player_shader_gan_restore_ul_desc)),
                        GanPreset.RESTORE_UUL to (stringResource(Res.string.player_shader_gan_restore_uul) to stringResource(Res.string.player_shader_gan_restore_uul_desc)),
                        GanPreset.UPSCALE_X2 to (stringResource(Res.string.player_shader_gan_upscale_2x) to stringResource(Res.string.player_shader_gan_upscale_2x_desc)),
                        GanPreset.UPSCALE_X3 to (stringResource(Res.string.player_shader_gan_upscale_3x) to stringResource(Res.string.player_shader_gan_upscale_3x_desc)),
                        GanPreset.UPSCALE_X4 to (stringResource(Res.string.player_shader_gan_upscale_4x) to stringResource(Res.string.player_shader_gan_upscale_4x_desc)),
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(modifier = Modifier.padding(8.dp).selectableGroup()) {
                            ganPresets.forEach { (preset, texts) ->
                                val isSelected = anime4kMode == preset.rawId
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false)
                                        .selectable(
                                            selected = isSelected,
                                            role = Role.RadioButton,
                                            onClick = {
                                                playerSettingsManager.setAnime4kMode(preset.rawId)
                                                component.player.updateAnime4kPreset(EnhancerEngine.GAN.rawId, preset.rawId)
                                            },
                                        ).minimumInteractiveComponentSize()
                                        .padding(vertical = 6.dp, horizontal = 8.dp),
                                ) {
                                    RadioButton(selected = isSelected, onClick = null)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = texts.first,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = texts.second,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }
        }

        PlayerShaderPostProcessingSection(component = component)
    }
}
