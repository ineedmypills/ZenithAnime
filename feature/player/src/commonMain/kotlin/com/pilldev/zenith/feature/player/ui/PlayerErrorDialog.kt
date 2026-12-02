package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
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
    onDismiss: () -> Unit = onExit,
) {
    val retryInteractionSource = remember { MutableInteractionSource() }
    val exitInteractionSource = remember { MutableInteractionSource() }
    val changeSourceInteractionSource = remember { MutableInteractionSource() }
    val storeInteractionSource = remember { MutableInteractionSource() }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(32.dp),
            )
        },
        title = {
            Text(
                text = stringResource(Res.string.error_failed_to_load_source),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (onChangeSource != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = onChangeSource,
                        interactionSource = changeSourceInteractionSource,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .zenithFocusRing(
                                shape = MaterialTheme.shapes.large,
                                interactionSource = changeSourceInteractionSource,
                                focusable = false,
                            ),
                    ) {
                        Icon(imageVector = Icons.Default.SwapHoriz, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(Res.string.action_change_source))
                    }
                }
                if (onOpenStore != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = onOpenStore,
                        interactionSource = storeInteractionSource,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .zenithFocusRing(
                                shape = MaterialTheme.shapes.large,
                                interactionSource = storeInteractionSource,
                                focusable = false,
                            ),
                    ) {
                        Icon(imageVector = Icons.Outlined.Storefront, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(Res.string.action_open_store))
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onExit,
                interactionSource = exitInteractionSource,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .zenithFocusRing(
                        shape = MaterialTheme.shapes.large,
                        interactionSource = exitInteractionSource,
                        focusable = false,
                    ),
            ) {
                Text(stringResource(Res.string.action_exit_player))
            }
        },
        confirmButton = {
            Button(
                onClick = onRetry,
                interactionSource = retryInteractionSource,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .zenithFocusRing(
                        shape = MaterialTheme.shapes.large,
                        interactionSource = retryInteractionSource,
                        focusable = false,
                    ),
            ) {
                Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(Res.string.retry))
            }
        },
    )
}
