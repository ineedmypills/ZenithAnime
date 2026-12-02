package com.pilldev.zenith.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    val animatedContainerColor by animateColorAsState(
        targetValue = containerColor,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 1600f),
        label = "BadgeContainerColor",
    )
    val animatedContentColor by animateColorAsState(
        targetValue = contentColor,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 1600f),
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
                    (slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { it / 2 } + fadeIn(spring(dampingRatio = 1.0f, stiffness = 1600f)))
                        .togetherWith(slideOutVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { -it / 2 } + fadeOut(spring(dampingRatio = 1.0f, stiffness = 1600f)))
                        .using(SizeTransform(clip = false))
                },
                label = "BadgeTextTransition",
            ) { targetText ->
                Text(
                    text = targetText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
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
    containerColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconColor: Color = MaterialTheme.colorScheme.primary,
) {
    val animatedContainerColor by animateColorAsState(
        targetValue = containerColor,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 1600f),
        label = "PlaqueContainerColor",
    )
    val animatedContentColor by animateColorAsState(
        targetValue = contentColor,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 1600f),
        label = "PlaqueContentColor",
    )
    val animatedIconColor by animateColorAsState(
        targetValue = iconColor,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 1600f),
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
                    (slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { it / 2 } + fadeIn(spring(dampingRatio = 1.0f, stiffness = 1600f)))
                        .togetherWith(slideOutVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { -it / 2 } + fadeOut(spring(dampingRatio = 1.0f, stiffness = 1600f)))
                        .using(SizeTransform(clip = false))
                },
                label = "PlaqueTextTransition",
            ) { targetText ->
                Text(
                    text = targetText,
                    style = MaterialTheme.typography.bodySmall,
                    color = animatedContentColor,
                    fontWeight = FontWeight.Medium,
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
    val animatedContainerColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.errorContainer,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 1600f),
        label = "RateLimitCountdownContainerColor",
    )
    val animatedContentColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.onErrorContainer,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 1600f),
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
                    (slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { it / 2 } + fadeIn(spring(dampingRatio = 1.0f, stiffness = 1600f)))
                        .togetherWith(slideOutVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { -it / 2 } + fadeOut(spring(dampingRatio = 1.0f, stiffness = 1600f)))
                        .using(SizeTransform(clip = false))
                },
                label = "RateLimitCountdownTextTransition",
            ) { targetText ->
                Text(
                    text = targetText,
                    style = MaterialTheme.typography.bodySmall,
                    color = animatedContentColor,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}
