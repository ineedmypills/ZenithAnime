package com.pilldev.zenith.feature.settings.ui.categories.providers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.InstalledProviderPackage
import com.pilldev.zenith.provider.model.ProviderId
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.providers_delete
import zenith.core.ui.generated.resources.providers_unavailable_installed_title

@Composable
internal fun BlockedProviderPackagesSection(
    packages: List<InstalledProviderPackage>,
    onUninstall: (ProviderId) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (packages.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.providers_unavailable_installed_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        packages.forEach { installedPackage ->
            OutlinedCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = installedPackage.manifest.name,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = installedPackage.manifest.id.value,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(
                        onClick = {
                            onUninstall(installedPackage.manifest.id)
                        },
                    ) {
                        Text(stringResource(Res.string.providers_delete))
                    }
                }
            }
        }
    }
}
