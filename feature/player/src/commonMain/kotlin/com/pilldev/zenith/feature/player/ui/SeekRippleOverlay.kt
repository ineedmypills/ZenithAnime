package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.pilldev.zenith.ui.components.ZenithRollingDigits
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.ZenithPlayerTextPrimary
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_seek_forward_format
import zenith.core.ui.generated.resources.player_seek_rewind_format

@Composable
internal fun SeekRippleOverlay(
    seekSession: SeekSession?,
    modifier: Modifier = Modifier,
) {
    var displayedSession by remember { mutableStateOf<SeekSession?>(null) }
    if (seekSession != null) {
        displayedSession = seekSession
    }

    AnimatedVisibility(
        visible = seekSession != null,
        enter = fadeIn(animationSpec = spring(dampingRatio = 1.0f, stiffness = 1600f)) +
            scaleIn(initialScale = 0.90f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f)),
        exit = fadeOut(animationSpec = spring(dampingRatio = 1.0f, stiffness = 1600f)) +
            scaleOut(targetScale = 0.90f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f)),
        modifier = modifier.fillMaxSize(),
    ) {
        val currentSession = displayedSession ?: return@AnimatedVisibility
        val isForward = currentSession.isForward
        val alignment = if (isForward) Alignment.CenterEnd else Alignment.CenterStart
        val shape = if (isForward) {
            RoundedCornerShape(topStartPercent = 100, bottomStartPercent = 100)
        } else {
            RoundedCornerShape(topEndPercent = 100, bottomEndPercent = 100)
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = alignment,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.35f)
                    .fillMaxHeight(0.7f)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                val text = if (isForward) {
                    stringResource(Res.string.player_seek_forward_format, currentSession.accumulatedSeconds)
                } else {
                    stringResource(Res.string.player_seek_rewind_format, currentSession.accumulatedSeconds)
                }
                ZenithRollingDigits(
                    text = text,
                    style = LocalEmphasizedTypography.current.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = ZenithPlayerTextPrimary,
                )
            }
        }
    }
}
