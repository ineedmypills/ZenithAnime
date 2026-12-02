package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.InterpolationAvailabilityValidator
import com.pilldev.zenith.domain.model.InterpolationEngine
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.ui.LocalPlatformInfoProvider
import com.pilldev.zenith.ui.components.rememberIsMobile
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.format.localizedMessage
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.interpolation_engine_mpv
import zenith.core.ui.generated.resources.interpolation_engine_mpv_desc
import zenith.core.ui.generated.resources.interpolation_engine_mvtools
import zenith.core.ui.generated.resources.interpolation_engine_mvtools_desc
import zenith.core.ui.generated.resources.interpolation_engine_off
import zenith.core.ui.generated.resources.interpolation_engine_off_desc
import zenith.core.ui.generated.resources.interpolation_engine_rife
import zenith.core.ui.generated.resources.interpolation_engine_rife_desc
import zenith.core.ui.generated.resources.interpolation_switch_to_hw_plus
import zenith.core.ui.generated.resources.interpolation_warning_mediacodec
import zenith.core.ui.generated.resources.player_interpolation_engine_title

private data class EngineItem(
    val engine: InterpolationEngine,
    val title: String,
    val description: String,
)

@Composable
internal fun PlayerInterpolationEngineSection(
    component: PlayerComponent,
    modifier: Modifier = Modifier,
) {
    val settings = component.playerSettingsManager
    val activeEngine by settings.activeInterpolationEngine.collectAsState()
    val mpvConfig by settings.mpvTemporalConfig.collectAsState()
    val mvToolsConfig by settings.mvToolsConfig.collectAsState()
    val rifeConfig by settings.rifeConfig.collectAsState()
    val decoderType by settings.decoderType.collectAsState()
    val vsStatus by settings.vapourSynthStatus.collectAsState()
    val isMobile = rememberIsMobile()
    val isDesktop = LocalPlatformInfoProvider.current.platform == AppPlatform.Desktop
    val isHwDecoder = !isDesktop && decoderType == "mediacodec"
    val effectiveDecoderType = if (isDesktop && decoderType == "mediacodec") "auto" else decoderType

    val engines = listOf(
        EngineItem(
            InterpolationEngine.OFF,
            stringResource(Res.string.interpolation_engine_off),
            stringResource(Res.string.interpolation_engine_off_desc),
        ),
        EngineItem(
            InterpolationEngine.MPV_TEMPORAL,
            stringResource(Res.string.interpolation_engine_mpv),
            stringResource(Res.string.interpolation_engine_mpv_desc),
        ),
        EngineItem(
            InterpolationEngine.MOTION_OPTICAL_FLOW,
            stringResource(Res.string.interpolation_engine_mvtools),
            stringResource(Res.string.interpolation_engine_mvtools_desc),
        ),
        EngineItem(
            InterpolationEngine.AI_RIFE,
            stringResource(Res.string.interpolation_engine_rife),
            stringResource(Res.string.interpolation_engine_rife_desc),
        ),
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.player_interpolation_engine_title),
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
                engines.forEach { item ->
                    val availability = InterpolationAvailabilityValidator.checkEngine(
                        engine = item.engine,
                        decoderType = effectiveDecoderType,
                        isMobile = isMobile,
                        vsStatus = vsStatus,
                    )
                    val isSelected = activeEngine == item.engine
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
                                    settings.setInterpolationEngine(item.engine)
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
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = when {
                                        !isEnabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                Text(
                                    text = item.description,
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
                        text = stringResource(Res.string.interpolation_warning_mediacodec),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            settings.setDecoderType("mediacodec-copy")
                            component.player.updateDecoder("mediacodec-copy")
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .zenithFocusRing(shape = MaterialTheme.shapes.extraLarge, focusable = false),
                    ) {
                        Text(text = stringResource(Res.string.interpolation_switch_to_hw_plus))
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = activeEngine == InterpolationEngine.MPV_TEMPORAL && !isHwDecoder,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            MpvTemporalOptionsCard(
                config = mpvConfig,
                onConfigChanged = { settings.setMpvTemporalConfig(it) },
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        AnimatedVisibility(
            visible = activeEngine == InterpolationEngine.MOTION_OPTICAL_FLOW && !isHwDecoder,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            MvToolsOptionsCard(
                config = mvToolsConfig,
                onConfigChanged = { settings.setMvToolsConfig(it) },
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        AnimatedVisibility(
            visible = activeEngine == InterpolationEngine.AI_RIFE && !isHwDecoder,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            RifeOptionsCard(
                config = rifeConfig,
                onConfigChanged = { settings.setRifeConfig(it) },
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}
