package com.pilldev.zenith.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.action_done
import zenith.core.ui.generated.resources.open_browser

@Composable
internal actual fun PlatformWebAuthBody(
    component: WebAuthComponent,
    onAuthSuccess: () -> Unit,
    modifier: Modifier,
) {
    val uriHandler = LocalUriHandler.current

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = component.providerId,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = {
                    if (isSafeWebUrl(component.url)) {
                        runCatching {
                            uriHandler.openUri(component.url)
                        }.let { }
                    }
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text(stringResource(Res.string.open_browser))
            }
            Button(
                onClick = onAuthSuccess,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text(stringResource(Res.string.action_done))
            }
        }
    }
}
