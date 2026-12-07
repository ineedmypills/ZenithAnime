package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.ZenithRollingDigits
import com.pilldev.zenith.ui.theme.CornerLargeIncreased
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_hud_brightness
import zenith.core.ui.generated.resources.player_hud_speed_2x
import zenith.core.ui.generated.resources.player_hud_volume

public enum class GestureHudType {
    BRIGHTNESS,
    VOLUME,
    SPEED_2X,
}

@Composable
public fun PlayerGestureHud(
    hudType: GestureHudType?,
    valuePercent: Float,
    modifier: Modifier = Modifier,
) {
    var displayedHudType by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<GestureHudType?>(null)
    }
    if (hudType != null) {
        displayedHudType = hudType
    }

    val motion = MaterialTheme.zenithMotion
    val reduceMotion = com.pilldev.zenith.ui.theme.LocalIsLowPerf.current || motion.isReducedMotion
    val fadeSpec = if (reduceMotion) snap() else motion.defaultEffects<Float>()
    val scaleSpec = if (reduceMotion) snap() else motion.defaultSpatial<Float>()

    AnimatedVisibility(
        visible = hudType != null,
        enter = fadeIn(fadeSpec) + scaleIn(initialScale = 0.85f, animationSpec = scaleSpec),
        exit = fadeOut(fadeSpec) + scaleOut(targetScale = 0.85f, animationSpec = scaleSpec),
        modifier = modifier,
    ) {
        val currentType = displayedHudType ?: return@AnimatedVisibility

        val specularOutline = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
        )

        Surface(
            shape = CornerLargeIncreased,
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f),
            border = specularOutline,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier.padding(16.dp),
        ) {
            when (currentType) {
                GestureHudType.BRIGHTNESS -> {
                    val percentInt = (valuePercent * 100).toInt().coerceIn(0, 100)
                    val icon = when {
                        percentInt < 30 -> Icons.Default.BrightnessLow
                        percentInt < 70 -> Icons.Default.BrightnessMedium
                        else -> Icons.Default.BrightnessHigh
                    }
                    HudContent(
                        icon = icon,
                        title = stringResource(Res.string.player_hud_brightness),
                        percentInt = percentInt,
                        progress = valuePercent.coerceIn(0f, 1f),
                    )
                }
                GestureHudType.VOLUME -> {
                    val percentInt = (valuePercent * 100).toInt().coerceIn(0, 100)
                    val icon = when {
                        percentInt == 0 -> Icons.AutoMirrored.Filled.VolumeMute
                        percentInt < 50 -> Icons.AutoMirrored.Filled.VolumeDown
                        else -> Icons.AutoMirrored.Filled.VolumeUp
                    }
                    HudContent(
                        icon = icon,
                        title = stringResource(Res.string.player_hud_volume),
                        percentInt = percentInt,
                        progress = valuePercent.coerceIn(0f, 1f),
                    )
                }
                GestureHudType.SPEED_2X -> {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.FastForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = stringResource(Res.string.player_hud_speed_2x),
                            style = LocalEmphasizedTypography.current.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudContent(
    icon: ImageVector,
    title: String,
    percentInt: Int,
    progress: Float,
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .width(170.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = title,
                style = LocalEmphasizedTypography.current.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.weight(1f))
            ZenithRollingDigits(
                text = "$percentInt%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
        )
    }
}
