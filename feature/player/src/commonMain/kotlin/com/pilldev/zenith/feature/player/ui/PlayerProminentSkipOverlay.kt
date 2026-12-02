package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.AniSkipResult
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_skip_ed
import zenith.core.ui.generated.resources.player_skip_hint
import zenith.core.ui.generated.resources.player_skip_op
import zenith.core.ui.generated.resources.player_skip_recap
import zenith.core.ui.generated.resources.player_skip_segment
import zenith.core.ui.generated.resources.player_skip_segment_format

@Composable
public fun PlayerProminentSkipOverlay(
    activeSkip: AniSkipResult?,
    onSkip: (Long) -> Unit,
    modifier: Modifier = Modifier,
    autoSkip: Boolean = false,
) {
    val motion = MaterialTheme.zenithMotion
    var timerProgress by remember(activeSkip) { mutableFloatStateOf(1.0f) }

    LaunchedEffect(activeSkip, autoSkip) {
        val current = activeSkip ?: return@LaunchedEffect
        timerProgress = 1.0f
        val startNanos = withFrameNanos { it }
        val durationNanos = 5_000_000_000L
        while (timerProgress > 0.0f) {
            val elapsedNanos = withFrameNanos { it } - startNanos
            timerProgress = (1.0f - (elapsedNanos.toFloat() / durationNanos)).coerceIn(0.0f, 1.0f)
        }
        if (autoSkip) {
            val endMs = ((current.end ?: current.interval?.endTime ?: 0.0) * 1000).toLong()
            onSkip(endMs)
        }
    }

    AnimatedVisibility(
        visible = activeSkip != null,
        enter = fadeIn(motion.fastEffects()) +
            scaleIn(initialScale = 0.85f, animationSpec = motion.defaultSpatial()),
        exit = fadeOut(motion.fastEffects()) +
            scaleOut(targetScale = 0.85f, animationSpec = motion.defaultSpatial()),
        modifier = modifier,
    ) {
        val current = activeSkip ?: return@AnimatedVisibility
        val skipLabel = when (current.skipType) {
            "op", "mixed-op" -> stringResource(Res.string.player_skip_op)
            "ed", "mixed-ed" -> stringResource(Res.string.player_skip_ed)
            "recap" -> stringResource(Res.string.player_skip_recap)
            else -> stringResource(Res.string.player_skip_segment)
        }
        val targetEndMs = ((current.end ?: current.interval?.endTime ?: 0.0) * 1000).toLong()

        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val pillCornerRadius by animateDpAsState(
            targetValue = if (isPressed) 20.dp else 28.dp,
            animationSpec = motion.fastSpatial<Dp>(),
            label = "pillCornerRadius",
        )
        val pillShape = RoundedCornerShape(pillCornerRadius)

        // M3 Expressive Floating Action Pill
        Surface(
            onClick = { onSkip(targetEndMs) },
            interactionSource = interactionSource,
            shape = pillShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f),
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .zenithFocusRing(
                    shape = pillShape,
                    interactionSource = interactionSource,
                    focusedScale = 1.05f,
                    focusable = false,
                ).clip(pillShape),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Circular countdown ring indicator
                Box(
                    modifier = Modifier.size(34.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        progress = { timerProgress },
                        modifier = Modifier.size(34.dp),
                        strokeWidth = 3.dp,
                        strokeCap = StrokeCap.Round,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
                    )
                    Icon(
                        imageVector = Icons.Default.FastForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }

                Column {
                    Text(
                        text = stringResource(Res.string.player_skip_segment_format, skipLabel),
                        style = LocalEmphasizedTypography.current.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.player_skip_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))
            }
        }
    }
}
