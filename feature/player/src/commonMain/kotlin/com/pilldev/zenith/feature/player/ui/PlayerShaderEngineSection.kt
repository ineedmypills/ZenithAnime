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
import androidx.compose.material3.Button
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
import com.pilldev.zenith.domain.model.ShaderAvailabilityValidator
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.ui.LocalPlatformInfoProvider
import com.pilldev.zenith.ui.components.rememberVulkanSupported
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.format.localizedMessage
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_shader_action_switch_to_hw_copy
import zenith.core.ui.generated.resources.player_shader_engine_anime4k_desc
import zenith.core.ui.generated.resources.player_shader_engine_artcnn_desc
import zenith.core.ui.generated.resources.player_shader_engine_cgi_desc
import zenith.core.ui.generated.resources.player_shader_engine_gan_desc
import zenith.core.ui.generated.resources.player_shader_engine_hw_disabled_warning
import zenith.core.ui.generated.resources.player_shader_engine_off
import zenith.core.ui.generated.resources.player_shader_engine_off_desc
import zenith.core.ui.generated.resources.player_shader_engine_ravu_desc
import zenith.core.ui.generated.resources.player_shader_engine_title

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
    val isHwDecoder = !isDesktop && decoderType == "mediacodec"
    val effectiveDecoderType = if (isDesktop && decoderType == "mediacodec") "auto" else decoderType

    val activeEngine = EnhancerEngine.fromRawId(anime4kType)

    val engines = listOf(
        EngineOption(EnhancerEngine.OFF, stringResource(Res.string.player_shader_engine_off), stringResource(Res.string.player_shader_engine_off_desc)),
        EngineOption(EnhancerEngine.ANIME4K, "Anime4K", stringResource(Res.string.player_shader_engine_anime4k_desc)),
        EngineOption(EnhancerEngine.ART_CNN, "ArtCNN", stringResource(Res.string.player_shader_engine_artcnn_desc)),
        EngineOption(EnhancerEngine.GAN, "GAN", stringResource(Res.string.player_shader_engine_gan_desc)),
        EngineOption(EnhancerEngine.RAVU, "RAVU", stringResource(Res.string.player_shader_engine_ravu_desc)),
        EngineOption(EnhancerEngine.CGI_3D, "3D-CGI", stringResource(Res.string.player_shader_engine_cgi_desc)),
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
                                        EnhancerEngine.ART_CNN -> {
                                            val newMode = if (anime4kMode.startsWith("C4F16") || anime4kMode.startsWith("C4F32")) anime4kMode else ArtCnnModel.C4F16_FAST.rawId
                                            playerSettingsManager.setAnime4kType(EnhancerEngine.ART_CNN.rawId)
                                            playerSettingsManager.setAnime4kMode(newMode)
                                            component.player.updateAnime4kPreset(EnhancerEngine.ART_CNN.rawId, newMode)
                                        }
                                        EnhancerEngine.GAN -> {
                                            val newMode = if (anime4kMode.startsWith("RESTORE") || anime4kMode.startsWith("UPSCALE")) anime4kMode else GanPreset.RESTORE_UL.rawId
                                            playerSettingsManager.setAnime4kType(EnhancerEngine.GAN.rawId)
                                            playerSettingsManager.setAnime4kMode(newMode)
                                            component.player.updateAnime4kPreset(EnhancerEngine.GAN.rawId, newMode)
                                        }
                                        EnhancerEngine.RAVU -> {
                                            playerSettingsManager.setAnime4kType(EnhancerEngine.RAVU.rawId)
                                            component.player.updateAnime4kPreset(EnhancerEngine.RAVU.rawId, anime4kMode)
                                        }
                                        EnhancerEngine.CGI_3D -> {
                                            playerSettingsManager.setAnime4kType(EnhancerEngine.CGI_3D.rawId)
                                            component.player.updateAnime4kPreset(EnhancerEngine.CGI_3D.rawId, anime4kMode)
                                        }
                                        EnhancerEngine.AMD_CAS -> {
                                            playerSettingsManager.setAnime4kType(EnhancerEngine.AMD_CAS.rawId)
                                            component.player.updateAnime4kPreset(EnhancerEngine.AMD_CAS.rawId, anime4kMode)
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
                        if (!isEnabled && disabledReason != null) {
                            Text(
                                text = disabledReason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(start = 36.dp, top = 2.dp, bottom = 2.dp),
                            )
                        }
                    }
                }
            }
        }

        if (isHwDecoder) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = stringResource(Res.string.player_shader_engine_hw_disabled_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            playerSettingsManager.setDecoderType("mediacodec-copy")
                            component.player.updateDecoder("mediacodec-copy")
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .zenithFocusRing(shape = MaterialTheme.shapes.extraLarge, focusable = false),
                    ) {
                        Text(text = stringResource(Res.string.player_shader_action_switch_to_hw_copy))
                    }
                }
            }
        }
    }
}
