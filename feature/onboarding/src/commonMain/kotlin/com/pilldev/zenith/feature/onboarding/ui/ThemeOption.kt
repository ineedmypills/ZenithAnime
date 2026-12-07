package com.pilldev.zenith.feature.onboarding.ui

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.nestedCornerShape
import com.pilldev.zenith.ui.theme.zenithExpressivePress
import com.pilldev.zenith.ui.theme.zenithMotion
import com.pilldev.zenith.ui.theme.zenithShapes

@Composable
public fun ThemeOption(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.zenithShapes.largeIncreased,
) {
    val innerShape = nestedCornerShape(outerRadius = 16.dp, padding = 16.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val motion = MaterialTheme.zenithMotion
    val colorAnimSpec =
        if (LocalIsLowPerf.current || motion.isReducedMotion) {
            snap()
        } else {
            motion.fastEffects<Color>()
        }
    val transition = updateTransition(targetState = selected, label = "ThemeOptionTransition")

    val containerColor by transition.animateColor(
        transitionSpec = { colorAnimSpec },
        label = "ThemeOptionContainerColor",
    ) { isSelected ->
        if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    }
    val titleColor by transition.animateColor(
        transitionSpec = { colorAnimSpec },
        label = "ThemeOptionTitleColor",
    ) { isSelected ->
        if (isSelected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    }
    val descColor by transition.animateColor(
        transitionSpec = { colorAnimSpec },
        label = "ThemeOptionDescColor",
    ) { isSelected ->
        if (isSelected) {
            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    }

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .zenithExpressivePress(interactionSource)
                .clip(shape)
                .zenithPointerHand()
                .zenithFocusRing(
                    shape = shape,
                    interactionSource = interactionSource,
                    focusable = false,
                ).selectable(
                    selected = selected,
                    role = Role.RadioButton,
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick,
                ),
        shape = shape,
        color = containerColor,
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Row(
            modifier = Modifier.clip(innerShape).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
                colors =
                    RadioButtonDefaults.colors(
                        selectedColor = MaterialTheme.colorScheme.primary,
                        unselectedColor = MaterialTheme.colorScheme.outline,
                    ),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = title,
                    style = LocalEmphasizedTypography.current.titleMedium,
                    color = titleColor,
                )
                if (description.isNotEmpty()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = descColor,
                    )
                }
            }
        }
    }
}
