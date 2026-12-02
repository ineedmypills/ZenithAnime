package com.pilldev.zenith.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.ConnectivityResult
import com.pilldev.zenith.ui.theme.onSuccessContainer
import com.pilldev.zenith.ui.theme.successContainer
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.badge_status_available
import zenith.core.ui.generated.resources.badge_status_checking
import zenith.core.ui.generated.resources.badge_status_error
import zenith.core.ui.generated.resources.badge_status_unavailable

@Composable
fun ZenithStatusBadge(
    result: ConnectivityResult,
    modifier: Modifier = Modifier,
    showPing: Boolean = true,
) {
    val motion = MaterialTheme.zenithMotion
    val targetColor =
        when (result) {
            is ConnectivityResult.Idle -> Color.Transparent
            is ConnectivityResult.Loading -> MaterialTheme.colorScheme.surfaceContainerHighest
            is ConnectivityResult.Success -> MaterialTheme.colorScheme.successContainer
            is ConnectivityResult.Error -> MaterialTheme.colorScheme.errorContainer
        }

    val animatedBgColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = motion.defaultEffects(),
        label = "BadgeBgColor",
    )

    AnimatedContent(
        targetState = result,
        transitionSpec = {
            (slideInVertically(motion.defaultSpatial()) { it / 2 } + fadeIn(motion.defaultEffects()))
                .togetherWith(slideOutVertically(motion.defaultSpatial()) { -it / 2 } + fadeOut(motion.defaultEffects()))
                .using(SizeTransform(clip = false))
        },
        label = "StatusBadgeTransition",
        modifier = modifier,
    ) { currentResult ->
        when (currentResult) {
            is ConnectivityResult.Idle -> {
                // Nothing to show
            }
            is ConnectivityResult.Loading -> {
                BadgeLayout(
                    color = animatedBgColor,
                ) {
                    Text(
                        text = stringResource(Res.string.badge_status_checking),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            is ConnectivityResult.Success -> {
                BadgeLayout(
                    color = animatedBgColor,
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onSuccessContainer,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    val availableText = stringResource(Res.string.badge_status_available)
                    Text(
                        text = if (showPing) "${currentResult.pingMs} ms" else availableText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSuccessContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            is ConnectivityResult.Error -> {
                BadgeLayout(
                    color = animatedBgColor,
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    val errorText = stringResource(Res.string.badge_status_error)
                    val unavailableText = stringResource(Res.string.badge_status_unavailable)
                    Text(
                        text = if (showPing) errorText else unavailableText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun BadgeLayout(
    color: Color,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Box(
        modifier =
            modifier
                .clip(MaterialTheme.shapes.small)
                .background(color)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            content()
        }
    }
}
