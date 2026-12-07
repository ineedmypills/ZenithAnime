package com.pilldev.zenith.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.system.SystemStatusManager
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.zenithExpressivePress
import com.pilldev.zenith.ui.theme.zenithMotion
import com.pilldev.zenith.ui.theme.zenithShapes

@Suppress("UNUSED_PARAMETER")
@Composable
fun ZenithGlassCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    shape: Shape = MaterialTheme.zenithShapes.largeIncreased,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    outlined: Boolean = false,
    systemStatusManager: SystemStatusManager? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val isFocused by interactionSource.collectIsFocusedAsState()
        val isActiveFocus = isFocused && enabled
        val isLowPerf = LocalIsLowPerf.current
        val motion = MaterialTheme.zenithMotion

        val focusScale by animateFloatAsState(
            targetValue = if (isActiveFocus) 1.03f else 1.0f,
            animationSpec = if (isLowPerf || motion.isReducedMotion) snap() else motion.fastSpatial(),
            label = "card_dpad_scale",
        )
        val activeBorder =
            when {
                outlined -> BorderStroke(1.dp, borderColor)
                else -> null
            }
        Card(
            onClick = onClick,
            modifier =
                modifier
                    .zenithExpressivePress(interactionSource, enabled = enabled)
                    .zenithPointerHand(enabled = enabled)
                    .zenithFocusRing(
                        shape = shape,
                        interactionSource = interactionSource,
                        enabled = enabled,
                        focusable = false,
                    ).graphicsLayer {
                        scaleX = focusScale
                        scaleY = focusScale
                    },
            enabled = enabled,
            shape = shape,
            colors =
                CardDefaults.cardColors(
                    containerColor = containerColor,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            border = activeBorder,
            interactionSource = interactionSource,
        ) {
            Column(content = content)
        }
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            colors =
                CardDefaults.cardColors(
                    containerColor = containerColor,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            border = if (outlined) BorderStroke(1.dp, borderColor) else null,
        ) {
            Column(content = content)
        }
    }
}
