package com.pilldev.zenith.feature.player.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester

internal val LocalPlayerPlayFocusRequester = staticCompositionLocalOf<FocusRequester?> { null }

@Composable
internal fun PlayerTooltipAnchor(
    tooltipText: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    PlayerHudTooltip(
        tooltipText = tooltipText,
        modifier = modifier,
        content = content,
    )
}
