package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.ui.LocalPlatformInfoProvider
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.CornerExtraLargeStart
import com.pilldev.zenith.ui.theme.CornerExtraLargeTop
import com.pilldev.zenith.ui.theme.LocalBlurSettings
import com.pilldev.zenith.ui.theme.zenithMotion
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.material3.Material3
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_controls_close

internal val LocalPlayerSheetUsesHaze: ProvidableCompositionLocal<Boolean> = compositionLocalOf { false }

/**
 * Adaptive M3 Expressive sheet chrome:
 * - Portrait: modal bottom sheet starting at 50% height with a 32x4dp drag handle expandable to 85%
 * - Landscape / Desktop: anchored side sheet with 28dp start corners (`CornerExtraLargeStart`)
 */
@Composable
internal fun PlayerAdaptiveSheetContainer(
    isPortrait: Boolean,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = MaterialTheme.zenithMotion
    var isExpanded by rememberSaveable(isPortrait) { mutableStateOf(false) }
    val portraitHeightFraction by animateFloatAsState(
        targetValue = if (isExpanded) 0.85f else 0.50f,
        animationSpec = motion.defaultSpatial(),
        label = "PlayerSheetHeightFraction",
    )

    val isDesktop = LocalPlatformInfoProvider.current.platform == AppPlatform.Desktop
    val isBlurEnabled = LocalBlurSettings.current.panels
    // On Android, SurfaceView punches a hardware compositor hole invisible to Compose GraphicsLayer,
    // so live video backdrop blur applies cleanly on Desktop ImageBitmap surfaces while Android uses
    // a high-contrast translucent Material surface.
    val isHazeApplied = hazeState != null && isBlurEnabled && isDesktop

    val sheetShape = if (isPortrait) CornerExtraLargeTop else CornerExtraLargeStart
    val baseContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
    val surfaceColor = when {
        isHazeApplied -> Color.Transparent
        hazeState != null -> baseContainerColor.copy(alpha = 0.95f)
        else -> baseContainerColor
    }
    val outlineBorder = BorderStroke(
        width = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isHazeApplied) 0.34f else 0.25f),
    )

    val sizeModifier = if (isPortrait) {
        Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .fillMaxHeight(portraitHeightFraction)
    } else {
        Modifier
            .fillMaxHeight()
            .widthIn(min = 360.dp, max = 400.dp)
    }

    val hazeModifier = if (isHazeApplied) {
        Modifier.hazeBlur(
            input = HazeInput.Backdrop(hazeState),
            style = HazeBlurStyle.Material3(containerColor = baseContainerColor) {
                blurRadius(32.dp)
                noiseFactor(0.04f)
                colorEffects(
                    listOf(
                        HazeColorEffect.tint(baseContainerColor.copy(alpha = 0.78f)),
                    ),
                )
                fallbackColorEffect(
                    HazeColorEffect.tint(baseContainerColor.copy(alpha = 0.94f)),
                )
            },
        )
    } else {
        Modifier
    }

    CompositionLocalProvider(LocalPlayerSheetUsesHaze provides isHazeApplied) {
        Surface(
            modifier = modifier.then(sizeModifier).clip(sheetShape).then(hazeModifier),
            color = surfaceColor,
            shape = sheetShape,
            border = outlineBorder,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        if (isPortrait) {
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                        } else {
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
                        },
                    ),
            ) {
                if (isPortrait) {
                    val dragHandleDesc = stringResource(Res.string.player_controls_close)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .zenithPointerHand()
                            .draggable(
                                orientation = Orientation.Vertical,
                                state = rememberDraggableState { delta ->
                                    if (delta < -12f) isExpanded = true
                                    if (delta > 12f) isExpanded = false
                                },
                            ).clickable(
                                role = Role.Button,
                                onClick = { isExpanded = !isExpanded },
                            ).semantics { contentDescription = dragHandleDesc },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(32.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f)),
                        )
                    }
                }
                content()
            }
        }
    }
}
