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
import androidx.compose.material3.Button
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
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.ui.LocalPlatformInfoProvider
import com.pilldev.zenith.ui.components.zenithFocusRing
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_shader_action_switch_to_hw_copy
import zenith.core.ui.generated.resources.player_shader_engine_hw_disabled_warning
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
import kotlin.math.roundToInt

@Composable
internal fun PlayerShaderPostProcessingSection(
    component: PlayerComponent,
    modifier: Modifier = Modifier,
) {
    val playerSettingsManager = component.playerSettingsManager

    val anime4kStrength by playerSettingsManager.anime4kStrength.collectAsState()
    val anime4kDarken by playerSettingsManager.anime4kDarken.collectAsState()
    val anime4kThin by playerSettingsManager.anime4kThin.collectAsState()
    val anime4kDeblur by playerSettingsManager.anime4kDeblur.collectAsState()
    val krigBilateralEnabled by playerSettingsManager.krigBilateralEnabled.collectAsState()
    val casSharpenEnabled by playerSettingsManager.casSharpenEnabled.collectAsState()
    val decoderType by playerSettingsManager.decoderType.collectAsState()
    val isDesktop = LocalPlatformInfoProvider.current.platform == AppPlatform.Desktop
    val isHwDecoder = !isDesktop && decoderType == "mediacodec"

    val contentEnabled = !isHwDecoder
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
                        component.player.updateAnime4kPostFilters(darken = anime4kDarken, thin = anime4kThin, deblur = anime4kDeblur)
                    },
                )

                Spacer(modifier = Modifier.height(8.dp))

                PostProcessingSwitchRow(
                    title = stringResource(Res.string.player_shader_post_darken),
                    description = stringResource(Res.string.player_shader_post_darken_desc),
                    checked = anime4kDarken,
                    enabled = contentEnabled,
                    onCheckedChange = {
                        playerSettingsManager.setAnime4kDarken(it)
                        component.player.updateAnime4kPostFilters(darken = it, thin = anime4kThin, deblur = anime4kDeblur)
                    },
                )

                Spacer(modifier = Modifier.height(8.dp))

                PostProcessingSwitchRow(
                    title = stringResource(Res.string.player_shader_post_thin),
                    description = stringResource(Res.string.player_shader_post_thin_desc),
                    checked = anime4kThin,
                    enabled = contentEnabled,
                    onCheckedChange = {
                        playerSettingsManager.setAnime4kThin(it)
                        component.player.updateAnime4kPostFilters(darken = anime4kDarken, thin = it, deblur = anime4kDeblur)
                    },
                )

                Spacer(modifier = Modifier.height(8.dp))

                PostProcessingSwitchRow(
                    title = stringResource(Res.string.player_shader_post_deblur),
                    description = stringResource(Res.string.player_shader_post_deblur_desc),
                    checked = anime4kDeblur,
                    enabled = contentEnabled,
                    onCheckedChange = {
                        playerSettingsManager.setAnime4kDeblur(it)
                        component.player.updateAnime4kPostFilters(darken = anime4kDarken, thin = anime4kThin, deblur = it)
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
                        component.player.updateAnime4kPostFilters(darken = anime4kDarken, thin = anime4kThin, deblur = anime4kDeblur)
                    },
                )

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
