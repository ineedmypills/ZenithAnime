package com.pilldev.zenith.feature.settings.ui.categories.providers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.ExtensionOff
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.feature.settings.ui.categories.FallbackBanner
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.ui.components.DraggableProviderList
import com.pilldev.zenith.ui.components.ZenithGlassCard
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.NavigationSuiteType
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.rememberNavigationSuiteType
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.provider_fallback_hint
import zenith.core.ui.generated.resources.providers_install_direct_link
import zenith.core.ui.generated.resources.providers_open_store

@Composable
public fun FallbackProvidersTabContent(
    title: String,
    emptyText: String,
    providers: List<ZenithProvider>,
    activeIds: Set<String>,
    fallbackOrder: List<String>,
    onOrderChanged: (List<String>) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onNavigateToProviderSettings: (String) -> Unit,
    onRequestUninstall: (ZenithProvider) -> Unit,
    onOpenStore: () -> Unit,
    onDirectInstallClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeModes: Map<String, String> = emptyMap(),
) {
    val sortedProviders = remember(providers, fallbackOrder) {
        providers.sortedBy { provider ->
            val idx = fallbackOrder.indexOf(provider.manifest.id.value)
            if (idx == -1) Int.MAX_VALUE else idx
        }
    }

    val activeChain = remember(sortedProviders, activeIds) {
        sortedProviders
            .filter { activeIds.contains(it.manifest.id.value) }
            .map { it.manifest.name }
    }

    val isNavRail = rememberNavigationSuiteType() == NavigationSuiteType.NavigationRail
    val widthSizeClass = LocalZenithWidthSizeClass.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .padding(horizontal = widthSizeClass.horizontalMargin)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (providers.isEmpty()) {
                ZenithGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ExtensionOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = emptyText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(Res.string.provider_fallback_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = onOpenStore,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(Res.string.providers_open_store))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onDirectInstallClick,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(Res.string.providers_install_direct_link))
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    ) {
                        Text(
                            text = "$title (${providers.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(Res.string.provider_fallback_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(onClick = onDirectInstallClick) {
                        Icon(Icons.Outlined.AddLink, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(Res.string.providers_install_direct_link),
                            maxLines = 1,
                        )
                    }
                }

                FallbackBanner(activeChain = activeChain)

                DraggableProviderList(
                    items = sortedProviders,
                    onMove = { fromIndex, toIndex ->
                        val mutable = sortedProviders.map { it.manifest.id.value }.toMutableList()
                        val item = mutable.removeAt(fromIndex)
                        mutable.add(toIndex, item)
                        onOrderChanged(mutable)
                    },
                    onDragEnd = {},
                    key = { it.manifest.id.value },
                ) { provider, _ ->
                    val isActive = activeIds.contains(provider.manifest.id.value)
                    val currentIndex = sortedProviders.indexOfFirst { it.manifest.id == provider.manifest.id }
                    val moveBy: (Int) -> Unit = { delta ->
                        val targetIndex = currentIndex + delta
                        if (currentIndex in sortedProviders.indices && targetIndex in sortedProviders.indices) {
                            val mutable = sortedProviders.map { it.manifest.id.value }.toMutableList()
                            val item = mutable.removeAt(currentIndex)
                            mutable.add(targetIndex, item)
                            onOrderChanged(mutable)
                        }
                    }
                    InstalledProviderCard(
                        provider = provider,
                        isSelected = isActive,
                        onSelectToggle = { checked ->
                            onToggle(provider.manifest.id.value, checked)
                        },
                        onOpenSettings = {
                            onNavigateToProviderSettings(provider.manifest.id.value)
                        },
                        onRequestUninstall = {
                            onRequestUninstall(provider)
                        },
                        isRadio = false,
                        showDragHandle = true,
                        activeMode = activeModes[provider.manifest.id.value],
                        onMoveUp = { moveBy(-1) },
                        onMoveDown = { moveBy(1) },
                        canMoveUp = currentIndex > 0,
                        canMoveDown = currentIndex in 0 until sortedProviders.lastIndex,
                    )
                }
            }

            Spacer(
                modifier = Modifier.height(
                    com.pilldev.zenith.ui.layout
                        .zenithBottomContentPadding()
                )
            )
        }
    }
}
