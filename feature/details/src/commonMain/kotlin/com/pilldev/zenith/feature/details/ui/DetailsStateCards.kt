package com.pilldev.zenith.feature.details.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import io.github.kmpbits.skeletal.SkeletonContainer
import io.github.kmpbits.skeletal.SkeletonShape
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.error_loading
import zenith.core.ui.generated.resources.nothing_found
import zenith.core.ui.generated.resources.retry
import zenith.core.ui.generated.resources.video_provider_missing_action
import zenith.core.ui.generated.resources.video_provider_missing_banner
import zenith.core.ui.generated.resources.video_provider_missing_title

@Composable
public fun DetailsMissingProviderCard(
    onOpenStore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val openStoreInteraction = remember { MutableInteractionSource() }
    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        colors =
            CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.video_provider_missing_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(Res.string.video_provider_missing_banner),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onOpenStore,
                interactionSource = openStoreInteraction,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = CircleShape,
                            interactionSource = openStoreInteraction,
                            focusable = false,
                        ),
            ) {
                Text(
                    text = stringResource(Res.string.video_provider_missing_action),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
public fun DetailsErrorCard(
    error: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val retryInteraction = remember { MutableInteractionSource() }
    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        colors =
            CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(32.dp),
            )
            Text(
                text = stringResource(Res.string.error_loading),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = onRetry,
                interactionSource = retryInteraction,
                modifier =
                    Modifier
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = CircleShape,
                            interactionSource = retryInteraction,
                            focusable = false,
                        ),
            ) {
                Text(text = stringResource(Res.string.retry))
            }
        }
    }
}

@Composable
internal fun DetailsEntityEmptyCard(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val retryInteraction = remember { MutableInteractionSource() }
    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        colors =
            CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Inbox,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp),
            )
            Text(
                text = stringResource(Res.string.nothing_found),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = onRetry,
                interactionSource = retryInteraction,
                modifier =
                    Modifier
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = CircleShape,
                            interactionSource = retryInteraction,
                            focusable = false,
                        ),
            ) {
                Text(text = stringResource(Res.string.retry))
            }
        }
    }
}

@Composable
internal fun DetailsEntityLoadingSkeleton(modifier: Modifier = Modifier) {
    SkeletonContainer(loading = true) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    modifier =
                        Modifier
                            .size(116.dp, 162.dp)
                            .clip(MaterialTheme.shapes.large)
                            .skeleton(SkeletonShape.Auto),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(modifier = Modifier.fillMaxWidth(0.8f).height(24.dp).skeleton(SkeletonShape.Auto))
                    Box(modifier = Modifier.fillMaxWidth(0.5f).height(18.dp).skeleton(SkeletonShape.Auto))
                    Box(modifier = Modifier.fillMaxWidth(0.6f).height(18.dp).skeleton(SkeletonShape.Auto))
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(120.dp).skeleton(SkeletonShape.Auto))
            Box(modifier = Modifier.fillMaxWidth().height(160.dp).skeleton(SkeletonShape.Auto))
        }
    }
}
