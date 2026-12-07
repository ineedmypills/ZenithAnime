
package com.pilldev.zenith.feature.details.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.ui.components.ZenithAnimePoster
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.rememberZenithPredictiveBackState
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.close_content_description

/**
 * Полноэкранный режим просмотра обложки аниме с плавным появлением и затемнением.
 */
@Composable
public fun FullScreenPosterDialog(
    visible: Boolean,
    anime: Anime,
    posterUrl: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val predictiveBack = rememberZenithPredictiveBackState(enabled = visible, onBackCompleted = onDismiss)

    val focusRequester = remember { FocusRequester() }
    val motion = MaterialTheme.zenithMotion
    val reduceMotion = LocalIsLowPerf.current || motion.isReducedMotion

    LaunchedEffect(visible) {
        if (visible) {
            focusRequester.requestFocus()
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter =
            fadeIn(motion.fastEffects()) +
                scaleIn(motion.defaultSpatial(), initialScale = 0.88f),
        exit =
            fadeOut(motion.fastEffects()) +
                scaleOut(motion.defaultSpatial(), targetScale = 0.88f),
        modifier = modifier.zIndex(100f),
    ) {
        val closeInteraction = remember { MutableInteractionSource() }
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .focusRequester(focusRequester)
                    .focusable()
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                            onDismiss()
                            true
                        } else {
                            false
                        }
                    }.background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.94f))
                    .pointerInput(Unit) {
                        detectTapGestures { onDismiss() }
                    },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 64.dp)
                        .graphicsLayer {
                            if (predictiveBack.isInProgress && !reduceMotion) {
                                val p = predictiveBack.progress
                                val scale = 1f - (0.12f * p)
                                scaleX = scale
                                scaleY = scale
                                alpha = 1f - (0.25f * p)
                            }
                        },
                contentAlignment = Alignment.Center,
            ) {
                ZenithAnimePoster(
                    anime = anime,
                    posterUrl = posterUrl,
                    contentScale = ContentScale.Fit,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .clip(MaterialTheme.shapes.extraLarge),
                )
            }

            val closeLabel = stringResource(Res.string.close_content_description)
            ZenithTooltip(
                text = closeLabel,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 16.dp, end = 20.dp),
            ) {
                IconButton(
                    onClick = onDismiss,
                    interactionSource = closeInteraction,
                    colors =
                        IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    modifier =
                        Modifier
                            .size(48.dp)
                            .zenithPointerHand()
                            .zenithFocusRing(
                                shape = CircleShape,
                                interactionSource = closeInteraction,
                                focusable = false,
                            ),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = closeLabel,
                    )
                }
            }
        }
    }
}
