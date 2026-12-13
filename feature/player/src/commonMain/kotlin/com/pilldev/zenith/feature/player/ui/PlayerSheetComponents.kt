package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SegmentedButtonColors
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.zenithMotion

/**
 * Harmonized container color for cards/groups inside player sheets.
 * Uses a translucent elevated tone over Haze frosted glass so cards blend
 * naturally instead of looking like harsh opaque stickers.
 */
@Composable
internal fun playerSheetCardColor(): Color {
    val usesHaze = LocalPlayerSheetUsesHaze.current
    return if (usesHaze) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.60f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
}

@Composable
internal fun playerSheetCardBorder(): BorderStroke? {
    val usesHaze = LocalPlayerSheetUsesHaze.current
    return if (usesHaze) {
        BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f),
        )
    } else {
        null
    }
}

@Composable
internal fun playerSheetSegmentedColors(): SegmentedButtonColors {
    val usesHaze = LocalPlayerSheetUsesHaze.current
    return if (usesHaze) {
        SegmentedButtonDefaults.colors(
            activeContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.88f),
            activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            activeBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.50f),
            inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f),
        )
    } else {
        SegmentedButtonDefaults.colors()
    }
}

/**
 * M3 Expressive group container for player settings sections.
 * Uses 20dp corner radius (`largeIncreased`), smooth spatial size morphing,
 * and glass-harmonized fill/border when rendered over Haze.
 */
@Composable
internal fun PlayerSheetCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = MaterialTheme.zenithMotion.defaultSpatial()),
        shape = RoundedCornerShape(20.dp),
        color = playerSheetCardColor(),
        border = playerSheetCardBorder(),
    ) {
        Column(content = content)
    }
}

/**
 * M3 Expressive segmented radio option row with spring corner morphing
 * (`20dp` outer / `4dp` inner, morphing to `16dp` on selection) and
 * `secondaryContainer` active highlight.
 */
@Composable
internal fun PlayerExpressiveOptionRow(
    selected: Boolean,
    onClick: () -> Unit,
    title: String,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    errorText: String? = null,
    enabled: Boolean = true,
) {
    val motion = MaterialTheme.zenithMotion
    val usesHaze = LocalPlayerSheetUsesHaze.current

    val targetContainerColor = when {
        selected && usesHaze -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.88f)
        selected -> MaterialTheme.colorScheme.secondaryContainer
        else -> playerSheetCardColor()
    }
    val targetTitleColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        selected -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val targetSubtitleColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        selected -> MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.80f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = motion.fastEffects(),
        label = "OptionRowContainerColor",
    )
    val titleColor by animateColorAsState(
        targetValue = targetTitleColor,
        animationSpec = motion.fastEffects(),
        label = "OptionRowTitleColor",
    )
    val subtitleColor by animateColorAsState(
        targetValue = targetSubtitleColor,
        animationSpec = motion.fastEffects(),
        label = "OptionRowSubtitleColor",
    )

    val topRadius by animateDpAsState(
        targetValue = when {
            count <= 1 || index == 0 -> 20.dp
            selected -> 16.dp
            else -> 4.dp
        },
        animationSpec = motion.fastSpatial(),
        label = "OptionRowTopRadius",
    )
    val bottomRadius by animateDpAsState(
        targetValue = when {
            count <= 1 || index == count - 1 -> 20.dp
            selected -> 16.dp
            else -> 4.dp
        },
        animationSpec = motion.fastSpatial(),
        label = "OptionRowBottomRadius",
    )

    val shape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius,
    )
    val border = if (selected) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    } else {
        playerSheetCardBorder()
    }

    Surface(
        shape = shape,
        color = containerColor,
        border = border,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .zenithPointerHand(enabled = enabled)
            .zenithFocusRing(shape = shape, enabled = enabled, focusable = false)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = if (selected) {
                        LocalEmphasizedTypography.current.titleSmall
                    } else {
                        MaterialTheme.typography.titleSmall
                    },
                    color = titleColor,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor,
                    )
                }
                if (errorText != null) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            RadioButton(
                selected = selected,
                onClick = null,
                enabled = enabled,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary,
                    unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

/**
 * Compact M3 Expressive shape-morphing pill button for short discrete choices
 * (e.g., video resolution `1080p`, `720p`, `480p`).
 * Unselected = `12dp` rounded rectangle; selected = full pill (`24dp`) with
 * `primaryContainer` fill and check icon.
 */
@Composable
internal fun PlayerExpressivePillOption(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val motion = MaterialTheme.zenithMotion
    val usesHaze = LocalPlayerSheetUsesHaze.current

    val containerColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primaryContainer
            usesHaze -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.60f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = motion.fastEffects(),
        label = "PillOptionContainerColor",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            selected -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = motion.fastEffects(),
        label = "PillOptionContentColor",
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 24.dp else 12.dp,
        animationSpec = motion.fastSpatial(),
        label = "PillOptionCornerRadius",
    )
    val shape = RoundedCornerShape(cornerRadius)

    Surface(
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = if (selected) null else playerSheetCardBorder(),
        modifier = modifier
            .clip(shape)
            .zenithPointerHand(enabled = enabled)
            .zenithFocusRing(shape = shape, enabled = enabled, focusable = false)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = if (selected) {
                    LocalEmphasizedTypography.current.labelLarge
                } else {
                    MaterialTheme.typography.labelLarge
                },
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
