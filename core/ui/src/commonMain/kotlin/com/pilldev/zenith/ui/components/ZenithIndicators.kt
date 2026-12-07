package com.pilldev.zenith.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.rate_limit_cooldown_generic
import zenith.core.ui.generated.resources.rate_limit_cooldown_provider

@Composable
fun ZenithBadge(
    text: String,
    modifier: Modifier = Modifier,
    icon: @Composable (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    val motion = MaterialTheme.zenithMotion
    val reduceMotion = LocalIsLowPerf.current || motion.isReducedMotion
    val colorSpec = if (reduceMotion) snap() else motion.fastEffects<Color>()
    val fadeSpec = if (reduceMotion) snap() else motion.fastEffects<Float>()
    val slideSpec = if (reduceMotion) snap() else motion.fastSpatial<IntOffset>()

    val animatedContainerColor by animateColorAsState(
        targetValue = containerColor,
        animationSpec = colorSpec,
        label = "BadgeContainerColor",
    )
    val animatedContentColor by animateColorAsState(
        targetValue = contentColor,
        animationSpec = colorSpec,
        label = "BadgeContentColor",
    )

    Surface(
        modifier = modifier,
        color = animatedContainerColor,
        shape = CircleShape,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                icon()
                Spacer(modifier = Modifier.width(6.dp))
            }
            AnimatedContent(
                targetState = text,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec)
                    } else {
                        (slideInVertically(slideSpec) { it / 2 } + fadeIn(fadeSpec))
                            .togetherWith(slideOutVertically(slideSpec) { -it / 2 } + fadeOut(fadeSpec))
                            .using(SizeTransform(clip = false))
                    }
                },
                label = "BadgeTextTransition",
            ) { targetText ->
                Text(
                    text = targetText,
                    style = LocalEmphasizedTypography.current.labelSmall,
                    color = animatedContentColor,
                )
            }
        }
    }
}

@Composable
fun ZenithInfoPlaque(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Info,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconColor: Color = MaterialTheme.colorScheme.primary,
) {
    val motion = MaterialTheme.zenithMotion
    val reduceMotion = LocalIsLowPerf.current || motion.isReducedMotion
    val colorSpec = if (reduceMotion) snap() else motion.defaultEffects<Color>()
    val fadeSpec = if (reduceMotion) snap() else motion.defaultEffects<Float>()
    val slideSpec = if (reduceMotion) snap() else motion.defaultSpatial<IntOffset>()

    val animatedContainerColor by animateColorAsState(
        targetValue = containerColor,
        animationSpec = colorSpec,
        label = "PlaqueContainerColor",
    )
    val animatedContentColor by animateColorAsState(
        targetValue = contentColor,
        animationSpec = colorSpec,
        label = "PlaqueContentColor",
    )
    val animatedIconColor by animateColorAsState(
        targetValue = iconColor,
        animationSpec = colorSpec,
        label = "PlaqueIconColor",
    )

    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(animatedContainerColor),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = animatedIconColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            AnimatedContent(
                targetState = text,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec)
                    } else {
                        (slideInVertically(slideSpec) { it / 2 } + fadeIn(fadeSpec))
                            .togetherWith(slideOutVertically(slideSpec) { -it / 2 } + fadeOut(fadeSpec))
                            .using(SizeTransform(clip = false))
                    }
                },
                label = "PlaqueTextTransition",
            ) { targetText ->
                Text(
                    text = targetText,
                    style = LocalEmphasizedTypography.current.bodySmall,
                    color = animatedContentColor,
                )
            }
        }
    }
}

@Composable
fun ZenithRateLimitCountdownIndicator(
    countdownSeconds: Long,
    modifier: Modifier = Modifier,
    providerName: String? = null,
) {
    val motion = MaterialTheme.zenithMotion
    val reduceMotion = LocalIsLowPerf.current || motion.isReducedMotion
    val colorSpec = if (reduceMotion) snap() else motion.defaultEffects<Color>()
    val fadeSpec = if (reduceMotion) snap() else motion.fastEffects<Float>()
    val slideSpec = if (reduceMotion) snap() else motion.fastSpatial<IntOffset>()

    val animatedContainerColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.errorContainer,
        animationSpec = colorSpec,
        label = "RateLimitCountdownContainerColor",
    )
    val animatedContentColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.onErrorContainer,
        animationSpec = colorSpec,
        label = "RateLimitCountdownContentColor",
    )

    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(animatedContainerColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.HourglassEmpty,
                contentDescription = null,
                tint = animatedContentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            val text = if (providerName.isNullOrBlank()) {
                stringResource(Res.string.rate_limit_cooldown_generic, countdownSeconds)
            } else {
                stringResource(Res.string.rate_limit_cooldown_provider, providerName, countdownSeconds)
            }
            AnimatedContent(
                targetState = text,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec)
                    } else {
                        (slideInVertically(slideSpec) { it / 2 } + fadeIn(fadeSpec))
                            .togetherWith(slideOutVertically(slideSpec) { -it / 2 } + fadeOut(fadeSpec))
                            .using(SizeTransform(clip = false))
                    }
                },
                label = "RateLimitCountdownTextTransition",
            ) { targetText ->
                Text(
                    text = targetText,
                    style = LocalEmphasizedTypography.current.bodySmall,
                    color = animatedContentColor,
                )
            }
        }
    }
}
