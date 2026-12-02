package com.pilldev.zenith.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.content_desc_download

/**
 * A split button component conforming to Material Design 3 Expressive (`SplitButtonSmallTokens`).
 */
@Composable
public fun ZenithSplitButton(
    onClick: () -> Unit,
    onSecondaryClick: () -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    expanded: Boolean = false,
    secondaryIcon: ImageVector = Icons.Default.KeyboardArrowDown,
    secondaryContentDescription: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
    val isLowPerf = LocalIsLowPerf.current
    val motion = MaterialTheme.zenithMotion

    val animatedContainerColor by animateColorAsState(
        targetValue = containerColor,
        animationSpec = motion.defaultEffects(),
        label = "SplitBtnContainerColor",
    )
    val animatedContentColor by animateColorAsState(
        targetValue = contentColor,
        animationSpec = motion.defaultEffects(),
        label = "SplitBtnContentColor",
    )

    val primaryInteractionSource = remember { MutableInteractionSource() }
    val secondaryInteractionSource = remember { MutableInteractionSource() }

    val primaryPressed by primaryInteractionSource.collectIsPressedAsState()
    val primaryHovered by primaryInteractionSource.collectIsHoveredAsState()
    val secondaryPressed by secondaryInteractionSource.collectIsPressedAsState()
    val secondaryHovered by secondaryInteractionSource.collectIsHoveredAsState()

    val leftInnerCorner by animateDpAsState(
        targetValue = if (primaryPressed || primaryHovered) 12.dp else 4.dp,
        animationSpec = if (isLowPerf) snap() else motion.fastSpatial(),
        label = "SplitBtnLeftInnerCorner",
    )
    val rightInnerCorner by animateDpAsState(
        targetValue =
            when {
                expanded -> 24.dp
                secondaryPressed || secondaryHovered -> 12.dp
                else -> 4.dp
            },
        animationSpec = if (isLowPerf) snap() else motion.fastSpatial(),
        label = "SplitBtnRightInnerCorner",
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (isLowPerf) snap() else motion.fastSpatial(),
        label = "SplitBtnChevronRotation",
    )

    val outerCorner = CornerSize(50)
    val leftShape =
        RoundedCornerShape(
            topStart = outerCorner,
            bottomStart = outerCorner,
            topEnd = CornerSize(leftInnerCorner),
            bottomEnd = CornerSize(leftInnerCorner),
        )
    val rightShape =
        RoundedCornerShape(
            topStart = CornerSize(rightInnerCorner),
            bottomStart = CornerSize(rightInnerCorner),
            topEnd = outerCorner,
            bottomEnd = outerCorner,
        )

    val disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)

    Row(
        modifier = modifier.heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            onClick = onClick,
            modifier =
                Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .zenithPointerHand(enabled = enabled)
                    .zenithFocusRing(
                        shape = leftShape,
                        interactionSource = primaryInteractionSource,
                        enabled = enabled,
                        focusable = false,
                    ),
            enabled = enabled,
            shape = leftShape,
            interactionSource = primaryInteractionSource,
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = animatedContainerColor,
                    contentColor = animatedContentColor,
                    disabledContainerColor = disabledContainerColor,
                    disabledContentColor = disabledContentColor,
                ),
            contentPadding = PaddingValues(start = 16.dp, end = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                AnimatedContent(
                    targetState = text,
                    transitionSpec = {
                        (slideInVertically(motion.defaultSpatial()) { it / 2 } + fadeIn(motion.defaultEffects()))
                            .togetherWith(slideOutVertically(motion.defaultSpatial()) { -it / 2 } + fadeOut(motion.defaultEffects()))
                            .using(SizeTransform(clip = false))
                    },
                    label = "SplitBtnTextTransition",
                ) { targetText ->
                    Text(
                        text = targetText,
                        style = LocalEmphasizedTypography.current.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(2.dp))

        val secondaryDescription = secondaryContentDescription ?: stringResource(Res.string.content_desc_download)
        ZenithTooltip(text = secondaryDescription) {
            Button(
                onClick = onSecondaryClick,
                modifier =
                    Modifier
                        .minimumInteractiveComponentSize()
                        .width(48.dp)
                        .heightIn(min = 48.dp)
                        .zenithPointerHand(enabled = enabled)
                        .zenithFocusRing(
                            shape = rightShape,
                            interactionSource = secondaryInteractionSource,
                            enabled = enabled,
                            focusable = false,
                        ),
                enabled = enabled,
                shape = rightShape,
                interactionSource = secondaryInteractionSource,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = animatedContainerColor,
                        contentColor = animatedContentColor,
                        disabledContainerColor = disabledContainerColor,
                        disabledContentColor = disabledContentColor,
                    ),
                contentPadding = PaddingValues(0.dp),
            ) {
                Icon(
                    imageVector = secondaryIcon,
                    contentDescription = secondaryDescription,
                    modifier =
                        Modifier
                            .size(22.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                )
            }
        }
    }
}
