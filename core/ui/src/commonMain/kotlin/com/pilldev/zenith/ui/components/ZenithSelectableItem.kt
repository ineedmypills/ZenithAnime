package com.pilldev.zenith.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.zenithMotion

@Composable
fun ZenithSelectableItem(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
) {
    val motion = MaterialTheme.zenithMotion
    val targetContainerColor =
        if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    val targetTextColor =
        if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = motion.fastEffects(),
        label = "SelectableItemContainerColor",
    )
    val textColor by animateColorAsState(
        targetValue = targetTextColor,
        animationSpec = motion.fastEffects(),
        label = "SelectableItemTextColor",
    )
    val topRadius by animateDpAsState(
        targetValue = if (selected || count <= 1 || index == 0) 16.dp else 4.dp,
        animationSpec = motion.fastSpatial(),
        label = "SelectableItemTopRadius",
    )
    val bottomRadius by animateDpAsState(
        targetValue = if (selected || count <= 1 || index == count - 1) 16.dp else 4.dp,
        animationSpec = motion.fastSpatial(),
        label = "SelectableItemBottomRadius",
    )

    val itemShape =
        RoundedCornerShape(
            topStart = topRadius,
            topEnd = topRadius,
            bottomStart = bottomRadius,
            bottomEnd = bottomRadius,
        )

    Surface(
        shape = itemShape,
        color = containerColor,
        modifier =
            modifier
                .fillMaxWidth()
                .clip(itemShape)
                .zenithPointerHand()
                .selectable(
                    selected = selected,
                    role = Role.RadioButton,
                    onClick = onClick,
                ),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = label,
                style =
                    if (selected) {
                        LocalEmphasizedTypography.current.titleMedium
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                color = textColor,
                modifier = Modifier.weight(1f),
            )
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(selectedColor = primaryColor),
            )
        }
    }
}
