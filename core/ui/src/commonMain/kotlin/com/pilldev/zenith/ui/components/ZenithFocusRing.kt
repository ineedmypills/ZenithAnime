package com.pilldev.zenith.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.zenithMotion

/**
 * Applies a native high-contrast Material 3 Expressive D-Pad focus ring with spring scale physics
 * for TV remote D-Pad navigation and keyboard focus.
 */
public fun Modifier.zenithFocusRing(
    shape: Shape,
    interactionSource: MutableInteractionSource? = null,
    enabled: Boolean = true,
    focusedBorderWidth: Dp = 3.dp,
    focusedBorderColor: Color? = null,
    focusedScale: Float = 1.04f,
    focusable: Boolean = true,
): Modifier {
    if (!enabled) return this
    return composed {
        val source = interactionSource ?: remember { MutableInteractionSource() }
        val isFocused by source.collectIsFocusedAsState()
        val inputMode = LocalInputModeManager.current.inputMode
        val showFocusRing = isFocused && inputMode == InputMode.Keyboard
        val isLowPerf = LocalIsLowPerf.current
        val motion = MaterialTheme.zenithMotion

        val scale by animateFloatAsState(
            targetValue = if (showFocusRing) focusedScale else 1.0f,
            animationSpec = if (isLowPerf) snap() else motion.defaultSpatial(),
            label = "dpad_focus_scale",
        )

        val activeBorderColor = focusedBorderColor ?: MaterialTheme.colorScheme.primary

        this
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }.then(
                if (showFocusRing) {
                    Modifier.border(
                        width = focusedBorderWidth,
                        color = activeBorderColor,
                        shape = shape,
                    )
                } else {
                    Modifier
                },
            ).then(
                if (focusable) {
                    Modifier.focusable(enabled = true, interactionSource = source)
                } else {
                    Modifier
                },
            )
    }
}
