package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.ZenithRollingDigits
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import dev.chrisbanes.haze.HazeState
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_controls_close
import zenith.core.ui.generated.resources.player_speed_decrease
import zenith.core.ui.generated.resources.player_speed_fast
import zenith.core.ui.generated.resources.player_speed_fine_tune
import zenith.core.ui.generated.resources.player_speed_increase
import zenith.core.ui.generated.resources.player_speed_moderate
import zenith.core.ui.generated.resources.player_speed_normal_label
import zenith.core.ui.generated.resources.player_speed_quick_select
import zenith.core.ui.generated.resources.player_speed_reset
import zenith.core.ui.generated.resources.player_speed_slow
import zenith.core.ui.generated.resources.player_speed_standard
import zenith.core.ui.generated.resources.player_speed_title
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
public fun PlayerSpeedSheet(
    playbackSpeed: Float,
    onSpeedChange: (Float) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    isPortrait: Boolean = false,
) {
    val scrollState = rememberScrollState()
    val speedRow1 = listOf(0.5f, 0.75f, 1.0f)
    val speedRow2 = listOf(1.25f, 1.5f, 1.75f, 2.0f)
    val closeInteractionSource = remember { MutableInteractionSource() }

    PlayerAdaptiveSheetContainer(
        isPortrait = isPortrait,
        hazeState = hazeState,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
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
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = stringResource(Res.string.player_speed_title),
                        style = LocalEmphasizedTypography.current.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                val closeDesc = stringResource(Res.string.player_controls_close)
                PlayerTooltipAnchor(tooltipText = closeDesc) {
                    IconButton(
                        onClick = onDismissRequest,
                        interactionSource = closeInteractionSource,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .zenithPointerHand()
                            .zenithFocusRing(
                                shape = CircleShape,
                                interactionSource = closeInteractionSource,
                                focusedScale = 1.15f,
                                focusable = false,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = closeDesc,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val roundedSpeed = (playbackSpeed * 100).roundToInt() / 100f
                    val speedText = if (roundedSpeed == roundedSpeed.toInt().toFloat()) {
                        "${roundedSpeed.toInt()}×"
                    } else {
                        "$roundedSpeed×"
                    }

                    ZenithRollingDigits(
                        text = speedText,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    val speedDescription = when {
                        abs(playbackSpeed - 1.0f) < 0.02f -> stringResource(Res.string.player_speed_standard)
                        playbackSpeed < 1.0f -> stringResource(Res.string.player_speed_slow)
                        playbackSpeed <= 1.5f -> stringResource(Res.string.player_speed_moderate)
                        else -> stringResource(Res.string.player_speed_fast)
                    }
                    Text(
                        text = speedDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (abs(playbackSpeed - 1.0f) >= 0.02f) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = { onSpeedChange(1.0f) },
                            modifier = Modifier.zenithPointerHand(),
                        ) {
                            Text(
                                text = stringResource(Res.string.player_speed_reset),
                                style = LocalEmphasizedTypography.current.labelMedium,
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(Res.string.player_speed_quick_select),
                style = LocalEmphasizedTypography.current.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                speedRow1.forEach { preset ->
                    val isSelected = abs(playbackSpeed - preset) < 0.02f
                    val label = if (preset == 1.0f) {
                        stringResource(Res.string.player_speed_normal_label)
                    } else {
                        "$preset×"
                    }
                    SpeedPresetChip(
                        label = label,
                        selected = isSelected,
                        onClick = { onSpeedChange(preset) },
                        modifier = Modifier.weight(if (preset == 1.0f) 1.6f else 1f),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                speedRow2.forEach { preset ->
                    val isSelected = abs(playbackSpeed - preset) < 0.02f
                    SpeedPresetChip(
                        label = "$preset×",
                        selected = isSelected,
                        onClick = { onSpeedChange(preset) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.player_speed_fine_tune),
                            style = LocalEmphasizedTypography.current.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val roundedSpeed = (playbackSpeed * 100).roundToInt() / 100f
                        ZenithRollingDigits(
                            text = "$roundedSpeed×",
                            style = LocalEmphasizedTypography.current.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val decreaseDesc = stringResource(Res.string.player_speed_decrease)
                        ZenithTooltip(text = decreaseDesc) {
                            IconButton(
                                onClick = {
                                    val newSpeed = (playbackSpeed - 0.05f).coerceAtLeast(0.25f)
                                    onSpeedChange((newSpeed * 100).roundToInt() / 100f)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .zenithPointerHand(),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = decreaseDesc,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        val speedSliderState = androidx.compose.runtime.remember {
                            androidx.compose.material3.SliderState(
                                value = playbackSpeed,
                                trackRange = 0.25f..3.0f,
                            )
                        }
                        speedSliderState.value = playbackSpeed
                        Slider(
                            state = speedSliderState,
                            onValueChange = {
                                val rounded = (it * 100).roundToInt() / 100f
                                onSpeedChange(rounded)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .zenithPointerHand(),
                        )

                        val increaseDesc = stringResource(Res.string.player_speed_increase)
                        ZenithTooltip(text = increaseDesc) {
                            IconButton(
                                onClick = {
                                    val newSpeed = (playbackSpeed + 0.05f).coerceAtMost(3.0f)
                                    onSpeedChange((newSpeed * 100).roundToInt() / 100f)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .zenithPointerHand(),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = increaseDesc,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    FilterChip(
        selected = selected,
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        label = {
            Text(
                text = label,
                style = if (selected) {
                    LocalEmphasizedTypography.current.labelMedium
                } else {
                    MaterialTheme.typography.labelMedium
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            null
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .zenithPointerHand()
            .zenithFocusRing(
                shape = CircleShape,
                interactionSource = interactionSource,
                focusedScale = 1.04f,
                focusable = false,
            ),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
}
