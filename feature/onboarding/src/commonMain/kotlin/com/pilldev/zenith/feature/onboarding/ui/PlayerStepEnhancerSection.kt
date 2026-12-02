package com.pilldev.zenith.feature.onboarding.ui

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.EnhancerEngine
import com.pilldev.zenith.domain.model.ShaderAvailabilityValidator
import com.pilldev.zenith.ui.components.rememberVulkanSupported
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.format.localizedMessage
import com.pilldev.zenith.ui.theme.zenithShapes
import org.jetbrains.compose.resources.StringResource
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
import zenith.core.ui.generated.resources.enhancer_engine_off_desc
import zenith.core.ui.generated.resources.enhancer_engine_ravu
import zenith.core.ui.generated.resources.enhancer_engine_ravu_desc
import zenith.core.ui.generated.resources.onboarding_shaders_hw_warning
import zenith.core.ui.generated.resources.onboarding_switch_to_hw_plus

private data class EngineItem(
    val engine: EnhancerEngine,
    val titleRes: StringResource,
    val descRes: StringResource,
)

private val engineOptions = listOf(
    EngineItem(EnhancerEngine.OFF, Res.string.enhancer_engine_off, Res.string.enhancer_engine_off_desc),
    EngineItem(EnhancerEngine.ART_CNN, Res.string.enhancer_engine_artcnn, Res.string.enhancer_engine_artcnn_desc),
    EngineItem(EnhancerEngine.ANIME4K, Res.string.enhancer_engine_anime4k, Res.string.enhancer_engine_anime4k_desc),
    EngineItem(EnhancerEngine.GAN, Res.string.enhancer_engine_gan, Res.string.enhancer_engine_gan_desc),
    EngineItem(EnhancerEngine.RAVU, Res.string.enhancer_engine_ravu, Res.string.enhancer_engine_ravu_desc),
    EngineItem(EnhancerEngine.CGI_3D, Res.string.enhancer_engine_3dcgi, Res.string.enhancer_engine_3dcgi_desc),
    EngineItem(EnhancerEngine.AMD_CAS, Res.string.enhancer_engine_cas, Res.string.enhancer_engine_cas_desc),
)

@Composable
public fun PlayerStepEnhancerSection(
    activeEngine: EnhancerEngine,
    isHwDecoder: Boolean,
    onEngineSelected: (String) -> Unit,
    onSwitchToHwPlus: () -> Unit,
    modifier: Modifier = Modifier,
    useGpuNext: Boolean = false,
    useVulkan: Boolean = false,
) {
    val isVulkanSupported = rememberVulkanSupported()
    val effectiveDecoder = if (isHwDecoder) "mediacodec" else "hw+"
    val switchInteraction = remember { MutableInteractionSource() }
    val buttonShape = MaterialTheme.zenithShapes.large

    Column(modifier = modifier.fillMaxWidth()) {
        if (isHwDecoder) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = stringResource(Res.string.onboarding_shaders_hw_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onSwitchToHwPlus,
                        interactionSource = switchInteraction,
                        shape = buttonShape,
                        modifier =
                            Modifier
                                .heightIn(min = 48.dp)
                                .zenithPointerHand()
                                .zenithFocusRing(
                                    shape = buttonShape,
                                    interactionSource = switchInteraction,
                                    focusable = false,
                                ),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) {
                        Text(
                            text = stringResource(Res.string.onboarding_switch_to_hw_plus),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
        ) {
            engineOptions.forEach { item ->
                val isSelected = activeEngine == item.engine
                val availability =
                    ShaderAvailabilityValidator.checkEngine(
                        engine = item.engine,
                        decoderType = effectiveDecoder,
                        useGpuNext = useGpuNext,
                        useVulkan = useVulkan,
                        isVulkanHardwareSupported = isVulkanSupported,
                    )
                val isEnabled = availability.isAvailable
                val interactionSource = remember { MutableInteractionSource() }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .zenithPointerHand(enabled = isEnabled)
                        .zenithFocusRing(
                            shape = MaterialTheme.shapes.medium,
                            interactionSource = interactionSource,
                            enabled = isEnabled,
                            focusable = false,
                        ).selectable(
                            selected = isSelected,
                            enabled = isEnabled,
                            role = Role.RadioButton,
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                            onClick = { onEngineSelected(item.engine.rawId) },
                        ).padding(vertical = 8.dp, horizontal = 4.dp),
                ) {
                    RadioButton(
                        selected = isSelected,
                        enabled = isEnabled,
                        onClick = null,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(item.titleRes),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            },
                        )
                        Text(
                            text = stringResource(item.descRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isEnabled) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            },
                        )
                        val reasonText = availability.reason?.localizedMessage()
                        if (!isEnabled && !isHwDecoder && !reasonText.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = reasonText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }
}
