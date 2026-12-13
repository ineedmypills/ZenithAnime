package com.pilldev.zenith.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Reusable Material 3 tooltip wrapper for icon-only buttons, navigation items,
 * and compact desktop/tablet controls.
 *
 * Shows strictly on pointer hover after a short delay and dismisses immediately
 * on pointer exit or press so programmatic focus changes never pop up phantom tooltips.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun ZenithTooltip(
    text: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val tooltipState = rememberTooltipState()
    val coroutineScope = rememberCoroutineScope()
    var hoverJob by remember { mutableStateOf<Job?>(null) }

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        },
        state = tooltipState,
        modifier = modifier.pointerInput(tooltipState) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    when (event.type) {
                        PointerEventType.Enter -> {
                            hoverJob?.cancel()
                            hoverJob = coroutineScope.launch {
                                delay(550)
                                tooltipState.show()
                            }
                        }
                        PointerEventType.Exit, PointerEventType.Press -> {
                            hoverJob?.cancel()
                            hoverJob = null
                            if (tooltipState.isVisible) {
                                tooltipState.dismiss()
                            }
                        }
                    }
                }
            }
        },
        focusable = false,
        enableUserInput = false,
        content = content,
    )
}
