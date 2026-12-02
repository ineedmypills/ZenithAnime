package com.pilldev.zenith.feature.settings.ui.categories.providers

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.action_cancel
import zenith.core.ui.generated.resources.store_direct_install_desc
import zenith.core.ui.generated.resources.store_direct_install_hint
import zenith.core.ui.generated.resources.store_direct_install_title
import zenith.core.ui.generated.resources.store_install_button
import zenith.core.ui.generated.resources.store_sandbox_unavailable

@Composable
public fun DirectZpkInstallDialog(
    onDismissRequest: () -> Unit,
    onInstall: (String) -> Unit,
    isInstalling: Boolean = false,
    sandboxAvailable: Boolean,
    sandboxUnavailableMessage: String,
    errorMessage: String? = null,
    modifier: Modifier = Modifier,
) {
    var url by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = {
            if (!isInstalling) onDismissRequest()
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(Res.string.store_direct_install_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(Res.string.store_direct_install_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringResource(Res.string.store_direct_install_title)) },
                    placeholder = { Text(stringResource(Res.string.store_direct_install_hint)) },
                    singleLine = true,
                    enabled = !isInstalling && sandboxAvailable,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!sandboxAvailable) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = sandboxUnavailableMessage.ifBlank {
                            stringResource(Res.string.store_sandbox_unavailable)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (isInstalling) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onInstall(url.trim()) },
                enabled = url.isNotBlank() && !isInstalling && sandboxAvailable,
            ) {
                Text(stringResource(Res.string.store_install_button))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
                enabled = !isInstalling,
            ) {
                Text(stringResource(Res.string.action_cancel))
            }
        },
        modifier = modifier,
    )
}
