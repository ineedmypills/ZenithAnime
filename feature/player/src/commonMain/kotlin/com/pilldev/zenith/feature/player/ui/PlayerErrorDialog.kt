package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.zenithFocusRing
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.action_change_source
import zenith.core.ui.generated.resources.action_exit_player
import zenith.core.ui.generated.resources.action_open_store
import zenith.core.ui.generated.resources.error_failed_to_load_source
import zenith.core.ui.generated.resources.retry

@Composable
internal fun PlayerErrorDialog(
    error: String,
    onRetry: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    onChangeSource: (() -> Unit)? = null,
    onOpenStore: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onDismiss: () -> Unit = onExit,
) {
    val retryInteractionSource = remember { MutableInteractionSource() }
    val exitInteractionSource = remember { MutableInteractionSource() }
    val changeSourceInteractionSource = remember { MutableInteractionSource() }
    val storeInteractionSource = remember { MutableInteractionSource() }

    val compactError = remember(error) {
        // Strip verbose query strings from raw URLs so the error card remains scannable.
        error.replace(Regex("""https?://[^\s)]+""")) { match ->
            match.value.substringBefore("?")
        }
    }

    Surface(
        modifier = modifier
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.errorContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(24.dp),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(Res.string.error_failed_to_load_source),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = compactError,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Primary action row: 1 high-emphasis filled button + optional 1 medium-emphasis tonal button side-by-side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onChangeSource != null) {
                    FilledTonalButton(
                        onClick = onRetry,
                        interactionSource = retryInteractionSource,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .zenithFocusRing(
                                shape = CircleShape,
                                interactionSource = retryInteractionSource,
                                focusable = false,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(Res.string.retry),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    Button(
                        onClick = onChangeSource,
                        interactionSource = changeSourceInteractionSource,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .zenithFocusRing(
                                shape = CircleShape,
                                interactionSource = changeSourceInteractionSource,
                                focusable = false,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(Res.string.action_change_source),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                } else {
                    Button(
                        onClick = onRetry,
                        interactionSource = retryInteractionSource,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .zenithFocusRing(
                                shape = CircleShape,
                                interactionSource = retryInteractionSource,
                                focusable = false,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(Res.string.retry),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Secondary low-emphasis text actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onOpenStore != null) {
                    TextButton(
                        onClick = onOpenStore,
                        interactionSource = storeInteractionSource,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .zenithFocusRing(
                                shape = CircleShape,
                                interactionSource = storeInteractionSource,
                                focusable = false,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storefront,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(Res.string.action_open_store),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                TextButton(
                    onClick = onExit,
                    interactionSource = exitInteractionSource,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .zenithFocusRing(
                            shape = CircleShape,
                            interactionSource = exitInteractionSource,
                            focusable = false,
                        ),
                ) {
                    Text(
                        text = stringResource(Res.string.action_exit_player),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
