package com.pilldev.zenith.feature.settings.ui.categories.providers

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import arrow.core.Either
import com.pilldev.zenith.domain.model.InstalledProviderPackage
import com.pilldev.zenith.domain.model.ProviderSandboxState
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.ui.components.DialogOption
import com.pilldev.zenith.ui.components.ZenithRadioDialog
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.zenithMotion
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.dialog_rating_title
import zenith.core.ui.generated.resources.provider_rating_g_desc
import zenith.core.ui.generated.resources.provider_rating_pg13_desc
import zenith.core.ui.generated.resources.provider_rating_r17_desc
import zenith.core.ui.generated.resources.provider_rating_r_plus_desc
import zenith.core.ui.generated.resources.provider_tab_empty_balancers
import zenith.core.ui.generated.resources.provider_tab_empty_posters
import zenith.core.ui.generated.resources.provider_tab_empty_streaming
import zenith.core.ui.generated.resources.provider_tab_empty_subtitles
import zenith.core.ui.generated.resources.provider_tab_empty_sync
import zenith.core.ui.generated.resources.provider_tab_empty_timecodes
import zenith.core.ui.generated.resources.provider_tab_empty_torrents
import zenith.core.ui.generated.resources.provider_tab_posters
import zenith.core.ui.generated.resources.provider_tab_streaming
import zenith.core.ui.generated.resources.provider_tab_subtitles
import zenith.core.ui.generated.resources.provider_tab_sync
import zenith.core.ui.generated.resources.provider_tab_timecodes
import zenith.core.ui.generated.resources.provider_tab_torrents
import zenith.core.ui.generated.resources.store_sandbox_unavailable

@Composable
public fun InstalledProvidersView(
    component: SettingsComponent,
    onNavigateToProviderSettings: (String) -> Unit,
    onOpenStore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableStateOf(ProviderTypeTab.CATALOG) }

    val installedProviders by component.providerRegistry.providers.collectAsState()
    val sandboxAvailable = component.providerLoader.sandboxState == ProviderSandboxState.AVAILABLE
    val sandboxUnavailableText = stringResource(Res.string.store_sandbox_unavailable)
    val activeStreamingSources by component.playerSettingsManager.activeStreamingSources.collectAsState()
    val activeTorrentSources by component.playerSettingsManager.activeTorrentSources.collectAsState()
    val activePosters by component.playerSettingsManager.activePosters.collectAsState()
    val posterFallback by component.playerSettingsManager.posterFallbackOrder.collectAsState()
    val activeSkipProviders by component.playerSettingsManager.activeSkipProviders.collectAsState()
    val skipFallback by component.playerSettingsManager.skipFallbackOrder.collectAsState()
    val activeSubtitleProviders by component.playerSettingsManager.activeSubtitleProviders.collectAsState()
    val metadataProvider by component.playerSettingsManager.metadataProvider.collectAsState()
    val balancerProvider by component.playerSettingsManager.balancerProvider.collectAsState()
    val currentRating by component.playerSettingsManager.maxRating.collectAsState()
    val showHentai by component.playerSettingsManager.showHentai.collectAsState()
    val activeModes by remember(installedProviders) {
        if (installedProviders.isEmpty()) {
            flowOf(emptyMap())
        } else {
            combine(
                installedProviders.map { provider ->
                    val defaultMode = provider.manifest.supportedModes.firstOrNull() ?: "API"
                    component.observeProviderMode(provider.manifest.id.value, defaultMode).map { mode ->
                        provider.manifest.id.value to mode
                    }
                },
            ) { entries -> entries.toMap() }
        }
    }.collectAsState(
        initial = installedProviders.associate { provider ->
            val defaultMode = provider.manifest.supportedModes.firstOrNull() ?: "API"
            provider.manifest.id.value to component.getProviderMode(provider.manifest.id.value, defaultMode)
        },
    )

    var showDirectInstallDialog by rememberSaveable { mutableStateOf(false) }
    var directInstallError by remember { mutableStateOf<String?>(null) }
    var isDirectInstalling by remember { mutableStateOf(false) }
    var installedPackages by remember { mutableStateOf<List<InstalledProviderPackage>>(emptyList()) }
    var packageInspectionError by remember { mutableStateOf<String?>(null) }
    var providerToUninstall by remember { mutableStateOf<ProviderId?>(null) }

    suspend fun installDirect(url: String) {
        when (
            val result = component.providerLoader.installFromUrl(
                downloadUrl = url,
                sha256 = "",
            )
        ) {
            is Either.Right -> {
                val installed = result.value
                isDirectInstalling = false
                showDirectInstallDialog = false
                if (installed.manifest.capabilities.contains(ProviderCapability.CATALOG) &&
                    component.playerSettingsManager.metadataProvider.value
                        .isBlank()
                ) {
                    component.playerSettingsManager.setMetadataProvider(installed.manifest.id.value)
                }
                if (installed.manifest.capabilities.contains(ProviderCapability.BALANCER) &&
                    component.playerSettingsManager.balancerProvider.value
                        .isBlank()
                ) {
                    component.playerSettingsManager.setBalancerProvider(installed.manifest.id.value)
                }
            }
            is Either.Left -> {
                isDirectInstalling = false
                directInstallError = result.value.message
            }
        }
    }

    val gDesc = stringResource(Res.string.provider_rating_g_desc)
    val pg13Desc = stringResource(Res.string.provider_rating_pg13_desc)
    val r17Desc = stringResource(Res.string.provider_rating_r17_desc)
    val rPlusDesc = stringResource(Res.string.provider_rating_r_plus_desc)
    val ratings = remember(gDesc, pg13Desc, r17Desc, rPlusDesc) {
        listOf(
            DialogOption("g", "G", gDesc),
            DialogOption("pg_13", "PG-13", pg13Desc),
            DialogOption("r", "R-17", r17Desc),
            DialogOption("r_plus", "R+", rPlusDesc),
        )
    }
    val currentRatingTitle = ratings.find { it.id == currentRating }?.title ?: "G"
    var isRatingDialogVisible by rememberSaveable { mutableStateOf(false) }

    val catalogProviders = remember(installedProviders) {
        installedProviders.filter { it.manifest.capabilities.contains(ProviderCapability.CATALOG) }
    }
    val streamingProviders = remember(installedProviders) {
        installedProviders.filter {
            it.manifest.capabilities.contains(ProviderCapability.MEDIA_SOURCE)
        }
    }
    val torrentProviders = remember(installedProviders) {
        installedProviders.filter {
            it.manifest.capabilities.contains(ProviderCapability.TORRENT_SOURCE)
        }
    }
    val subtitleProviders = remember(installedProviders) {
        installedProviders.filter { it.manifest.capabilities.contains(ProviderCapability.SUBTITLES) }
    }
    val posterProviders = remember(installedProviders) {
        installedProviders.filter { it.manifest.capabilities.contains(ProviderCapability.POSTER_SOURCE) }
    }
    val timecodeProviders = remember(installedProviders) {
        installedProviders.filter { it.manifest.capabilities.contains(ProviderCapability.SKIP_TIMINGS) }
    }
    val syncProviders = remember(installedProviders) {
        installedProviders.filter {
            it.manifest.capabilities.contains(ProviderCapability.TRACKER) ||
                it.manifest.capabilities.contains(ProviderCapability.IMPORT)
        }
    }

    val activeCatalogId = if (metadataProvider.isNotBlank()) {
        metadataProvider
    } else {
        catalogProviders
            .firstOrNull()
            ?.manifest
            ?.id
            ?.value ?: ""
    }

    LaunchedEffect(Unit) {
        if (installedProviders.isEmpty()) {
            try {
                component.providerLoader.loadInstalled()
            } catch (_: Throwable) {
            }
        }
    }

    LaunchedEffect(installedProviders, sandboxAvailable) {
        when (val result = component.providerLoader.inspectInstalledPackages()) {
            is Either.Left -> packageInspectionError = result.value.message
            is Either.Right -> {
                installedPackages = result.value
                packageInspectionError = null
            }
        }
    }
    LaunchedEffect(catalogProviders, metadataProvider) {
        if (metadataProvider.isBlank() && catalogProviders.isNotEmpty()) {
            val firstId = catalogProviders
                .first()
                .manifest.id.value
            component.playerSettingsManager.setMetadataProvider(firstId)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!sandboxAvailable) {
            ProviderSecurityWarningCard(
                sandboxAvailable = false,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (packageInspectionError != null) {
                Text(
                    text = packageInspectionError.orEmpty(),
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            BlockedProviderPackagesSection(
                packages = installedPackages.filter { packageInfo ->
                    installedProviders.none { it.manifest.id == packageInfo.manifest.id }
                },
                onUninstall = { id -> providerToUninstall = id },
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(ProviderTypeTab.entries, key = { it.name }) { tab ->
                val tabTitle = stringResource(tab.titleRes)
                val isSelected = selectedTab == tab
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedTab = tab },
                    shape = CircleShape,
                    modifier = Modifier.zenithPointerHand(),
                    leadingIcon = {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    label = {
                        Text(
                            text = tabTitle,
                            style = if (isSelected) {
                                LocalEmphasizedTypography.current.labelLarge
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                            maxLines = 1,
                            softWrap = false,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    elevation = FilterChipDefaults.filterChipElevation(
                        elevation = 0.dp,
                        pressedElevation = 0.dp,
                        focusedElevation = 0.dp,
                        hoveredElevation = 0.dp,
                        draggedElevation = 0.dp,
                        disabledElevation = 0.dp,
                    ),
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        val tabMotion = MaterialTheme.zenithMotion
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                fadeIn(animationSpec = tabMotion.defaultEffects()) togetherWith
                    fadeOut(animationSpec = tabMotion.defaultEffects())
            },
            modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
            label = "installed_provider_tabs_transition",
        ) { tab ->
            when (tab) {
                ProviderTypeTab.CATALOG -> {
                    var catalogContentPolicy by remember {
                        mutableStateOf<com.pilldev.zenith.provider.model.CatalogContentPolicy?>(null)
                    }
                    val activeModeForCatalog = activeModes[activeCatalogId]
                    LaunchedEffect(activeCatalogId, activeModeForCatalog, catalogProviders) {
                        val provider = catalogProviders.firstOrNull { it.manifest.id.value == activeCatalogId }
                            ?: catalogProviders.firstOrNull()
                        val catalog = provider as? com.pilldev.zenith.provider.CatalogProvider
                        catalogContentPolicy = if (catalog != null) {
                            when (val res = runCatching { catalog.getContentPolicy() }.getOrNull()) {
                                is com.pilldev.zenith.provider.model.ProviderResult.Success -> res.data
                                else -> null
                            }
                        } else {
                            null
                        }
                    }
                    CatalogProvidersTabContent(
                        providers = catalogProviders,
                        selectedId = activeCatalogId,
                        onSelect = { component.playerSettingsManager.setMetadataProvider(it) },
                        currentRatingTitle = currentRatingTitle,
                        onRatingClick = { isRatingDialogVisible = true },
                        showHentai = showHentai,
                        onToggleShowHentai = { component.playerSettingsManager.setShowHentai(it) },
                        onNavigateToProviderSettings = onNavigateToProviderSettings,
                        onRequestUninstall = {
                            providerToUninstall = it.manifest.id
                        },
                        onOpenStore = onOpenStore,
                        onDirectInstallClick = {
                            directInstallError = null
                            showDirectInstallDialog = true
                        },
                        activeModes = activeModes,
                        currentRatingId = currentRating,
                        contentPolicy = catalogContentPolicy,
                        onSwitchProviderApiMode = { providerId ->
                            component.setProviderMode(providerId, "API")
                        },
                    )
                }
                ProviderTypeTab.STREAMING -> {
                    AlphabeticalProvidersTabContent(
                        title = stringResource(Res.string.provider_tab_streaming),
                        emptyText = stringResource(Res.string.provider_tab_empty_streaming),
                        providers = streamingProviders,
                        activeIds = activeStreamingSources,
                        onToggle = { id, checked ->
                            component.playerSettingsManager.toggleStreamingSource(id, checked)
                        },
                        onNavigateToProviderSettings = onNavigateToProviderSettings,
                        onRequestUninstall = {
                            providerToUninstall = it.manifest.id
                        },
                        onOpenStore = onOpenStore,
                        onDirectInstallClick = {
                            directInstallError = null
                            showDirectInstallDialog = true
                        },
                        activeModes = activeModes,
                    )
                }
                ProviderTypeTab.TORRENTS -> {
                    AlphabeticalProvidersTabContent(
                        title = stringResource(Res.string.provider_tab_torrents),
                        emptyText = stringResource(Res.string.provider_tab_empty_torrents),
                        providers = torrentProviders,
                        activeIds = activeTorrentSources,
                        onToggle = { id, checked ->
                            component.playerSettingsManager.toggleTorrentSource(id, checked)
                        },
                        onNavigateToProviderSettings = onNavigateToProviderSettings,
                        onRequestUninstall = {
                            providerToUninstall = it.manifest.id
                        },
                        onOpenStore = onOpenStore,
                        onDirectInstallClick = {
                            directInstallError = null
                            showDirectInstallDialog = true
                        },
                        activeModes = activeModes,
                    )
                }
                ProviderTypeTab.SUBTITLES -> {
                    AlphabeticalProvidersTabContent(
                        title = stringResource(Res.string.provider_tab_subtitles),
                        emptyText = stringResource(Res.string.provider_tab_empty_subtitles),
                        providers = subtitleProviders,
                        activeIds = activeSubtitleProviders,
                        onToggle = { id, checked ->
                            component.playerSettingsManager.toggleSubtitleProvider(id, checked)
                        },
                        onNavigateToProviderSettings = onNavigateToProviderSettings,
                        onRequestUninstall = {
                            providerToUninstall = it.manifest.id
                        },
                        onOpenStore = onOpenStore,
                        onDirectInstallClick = {
                            directInstallError = null
                            showDirectInstallDialog = true
                        },
                        activeModes = activeModes,
                    )
                }
                ProviderTypeTab.POSTERS -> {
                    FallbackProvidersTabContent(
                        title = stringResource(Res.string.provider_tab_posters),
                        emptyText = stringResource(Res.string.provider_tab_empty_posters),
                        providers = posterProviders,
                        activeIds = activePosters,
                        fallbackOrder = posterFallback,
                        onOrderChanged = { component.playerSettingsManager.setPosterFallbackOrder(it) },
                        onToggle = { id, checked ->
                            component.playerSettingsManager.togglePoster(id, checked)
                        },
                        onNavigateToProviderSettings = onNavigateToProviderSettings,
                        onRequestUninstall = {
                            providerToUninstall = it.manifest.id
                        },
                        onOpenStore = onOpenStore,
                        onDirectInstallClick = {
                            directInstallError = null
                            showDirectInstallDialog = true
                        },
                        activeModes = activeModes,
                    )
                }
                ProviderTypeTab.TIMECODES -> {
                    FallbackProvidersTabContent(
                        title = stringResource(Res.string.provider_tab_timecodes),
                        emptyText = stringResource(Res.string.provider_tab_empty_timecodes),
                        providers = timecodeProviders,
                        activeIds = activeSkipProviders,
                        fallbackOrder = skipFallback,
                        onOrderChanged = { component.playerSettingsManager.setSkipFallbackOrder(it) },
                        onToggle = { id, checked ->
                            component.playerSettingsManager.toggleSkip(id, checked)
                        },
                        onNavigateToProviderSettings = onNavigateToProviderSettings,
                        onRequestUninstall = {
                            providerToUninstall = it.manifest.id
                        },
                        onOpenStore = onOpenStore,
                        onDirectInstallClick = {
                            directInstallError = null
                            showDirectInstallDialog = true
                        },
                        activeModes = activeModes,
                    )
                }
                ProviderTypeTab.BALANCER -> {
                    val balancerProviders = installedProviders.filter { ProviderCapability.BALANCER in it.manifest.capabilities }
                    val activeBalancerId = balancerProvider.ifBlank {
                        balancerProviders
                            .firstOrNull()
                            ?.manifest
                            ?.id
                            ?.value
                            .orEmpty()
                    }
                    CatalogProvidersTabContent(
                        providers = balancerProviders,
                        selectedId = activeBalancerId,
                        onSelect = { component.playerSettingsManager.setBalancerProvider(it) },
                        currentRatingTitle = currentRatingTitle,
                        onRatingClick = { isRatingDialogVisible = true },
                        showHentai = showHentai,
                        onToggleShowHentai = { component.playerSettingsManager.setShowHentai(it) },
                        onNavigateToProviderSettings = onNavigateToProviderSettings,
                        onRequestUninstall = {
                            providerToUninstall = it.manifest.id
                        },
                        onOpenStore = onOpenStore,
                        onDirectInstallClick = {
                            directInstallError = null
                            showDirectInstallDialog = true
                        },
                        activeModes = activeModes,
                        showCatalogFilters = false,
                        emptyTextOverride = stringResource(Res.string.provider_tab_empty_balancers),
                    )
                }
                ProviderTypeTab.SYNC -> {
                    AlphabeticalProvidersTabContent(
                        title = stringResource(Res.string.provider_tab_sync),
                        emptyText = stringResource(Res.string.provider_tab_empty_sync),
                        providers = syncProviders,
                        activeIds = emptySet(),
                        onToggle = { _, _ -> },
                        onNavigateToProviderSettings = onNavigateToProviderSettings,
                        onRequestUninstall = {
                            providerToUninstall = it.manifest.id
                        },
                        onOpenStore = onOpenStore,
                        onDirectInstallClick = {
                            directInstallError = null
                            showDirectInstallDialog = true
                        },
                        showToggle = false,
                        activeModes = activeModes,
                    )
                }
            }
        }
    }

    if (isRatingDialogVisible) {
        ZenithRadioDialog(
            title = stringResource(Res.string.dialog_rating_title),
            options = ratings,
            selectedOptionId = currentRating,
            onOptionSelected = { component.playerSettingsManager.setMaxRating(it) },
            onDismissRequest = { isRatingDialogVisible = false },
        )
    }

    if (showDirectInstallDialog) {
        DirectZpkInstallDialog(
            onDismissRequest = { showDirectInstallDialog = false },
            isInstalling = isDirectInstalling,
            sandboxAvailable = sandboxAvailable,
            sandboxUnavailableMessage = sandboxUnavailableText,
            errorMessage = directInstallError,
            onInstall = { url ->
                coroutineScope.launch {
                    isDirectInstalling = true
                    directInstallError = null
                    installDirect(url)
                }
            },
        )
    }

    providerToUninstall?.let { targetProvider ->
        ProviderUninstallDialog(
            onDismissRequest = { providerToUninstall = null },
            onConfirm = {
                providerToUninstall = null
                coroutineScope.launch {
                    when (val result = component.providerLoader.uninstall(targetProvider)) {
                        is Either.Left -> packageInspectionError = result.value.message
                        is Either.Right -> {
                            when (val inventory = component.providerLoader.inspectInstalledPackages()) {
                                is Either.Left -> packageInspectionError = inventory.value.message
                                is Either.Right -> {
                                    installedPackages = inventory.value
                                    packageInspectionError = null
                                }
                            }
                        }
                    }
                }
            },
        )
    }
}
