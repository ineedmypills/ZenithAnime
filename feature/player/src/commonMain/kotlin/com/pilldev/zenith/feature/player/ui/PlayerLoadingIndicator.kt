package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * M3 Expressive contained loading indicator using secondaryContainer/onSecondaryContainer tokens
 * for reliable legibility over bright or dark video frames.
 */
@Composable
internal fun PlayerLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    contained: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    indicatorColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    strokeWidth: Dp = 3.5.dp,
) {
    if (contained) {
        Surface(
            modifier = modifier.size(size),
            shape = CircleShape,
            color = containerColor,
        ) {
            Box(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.fillMaxSize(),
                    color = indicatorColor,
                    trackColor = ProgressIndicatorDefaults.circularIndeterminateTrackColor,
                    strokeWidth = strokeWidth,
                    strokeCap = StrokeCap.Round,
                )
            }
        }
    } else {
        CircularProgressIndicator(
            modifier = modifier.size(size),
            color = indicatorColor,
            trackColor = ProgressIndicatorDefaults.circularIndeterminateTrackColor,
            strokeWidth = strokeWidth,
            strokeCap = StrokeCap.Round,
        )
    }
}
