package com.pilldev.zenith.feature.settings.ui.categories.providers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.ProviderCatalogIndex
import com.pilldev.zenith.domain.model.ProviderSandboxState
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.ui.components.ZenithGlassCard
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.NavigationSuiteType
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.rememberNavigationSuiteType
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.providers_install_direct_link
import zenith.core.ui.generated.resources.store_add_repo_button
import zenith.core.ui.generated.resources.store_catalog_empty
import zenith.core.ui.generated.resources.store_catalog_section
import zenith.core.ui.generated.resources.store_repo_card_link_copied
import zenith.core.ui.generated.resources.store_repo_empty_desc
import zenith.core.ui.generated.resources.store_repositories_section
import zenith.core.ui.generated.resources.store_sandbox_unavailable
import zenith.core.ui.generated.resources.store_search_empty

@Composable
public fun ProviderStoreView(
    component: SettingsComponent,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    val repositories by component.extensionRepoRepository.repositories.collectAsState()
    val installedProviders by component.providerRegistry.providers.collectAsState()
    val sandboxAvailable = component.providerLoader.sandboxState == ProviderSandboxState.AVAILABLE
    val sandboxUnavailableText = stringResource(Res.string.store_sandbox_unavailable)

    var repoStatuses by remember { mutableStateOf<Map<String, RepoStatus>>(emptyMap()) }
    var repoCatalogs by remember { mutableStateOf<Map<String, ProviderCatalogIndex>>(emptyMap()) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(StoreFilter.ALL) }

    var showAddRepoDialog by rememberSaveable { mutableStateOf(false) }
    var showDirectInstallDialog by rememberSaveable { mutableStateOf(false) }
    var directInstallError by remember { mutableStateOf<String?>(null) }
    var isDirectInstalling by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedbackMessage) {
        val message = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        feedbackMessage = null
    }

    val linkCopiedText = stringResource(Res.string.store_repo_card_link_copied)

    fun loadRepo(url: String) {
        coroutineScope.launch {
            repoStatuses = repoStatuses + (url to RepoStatus.Loading)
            when (val result = component.providerCatalogRepository.fetchCatalog(url)) {
                is arrow.core.Either.Right -> {
                    val index = result.value
                    repoCatalogs = repoCatalogs + (url to index)
                    repoStatuses = repoStatuses + (
                        url to RepoStatus.Ready(
                            pluginCount = index.providers.size,
                            description = index.description,
                            iconUrl = index.icon,
                        )
                    )
                }
                is arrow.core.Either.Left -> {
                    repoCatalogs = repoCatalogs - url
                    val errorMsg = result.value.message
                    repoStatuses = repoStatuses + (url to RepoStatus.Error(message = errorMsg))
                }
            }
        }
    }

    suspend fun installDirect(url: String) {
        when (
            val result = component.providerLoader.installFromUrl(
                downloadUrl = url,
                sha256 = "",
            )
        ) {
            is arrow.core.Either.Right -> {
                isDirectInstalling = false
                showDirectInstallDialog = false
            }
            is arrow.core.Either.Left -> {
                isDirectInstalling = false
                directInstallError = result.value.message
            }
        }
    }

    LaunchedEffect(repositories) {
        val currentUrls = repositories.toSet()
        repoStatuses = repoStatuses.filterKeys { it in currentUrls }
        repoCatalogs = repoCatalogs.filterKeys { it in currentUrls }

        for (repoUrl in repositories) {
            if (repoStatuses[repoUrl] == null) {
                loadRepo(repoUrl)
            }
        }
    }

    val catalogEntries = remember(repoCatalogs) {
        repoCatalogs.values.flatMap { it.providers }.distinctBy { it.id }
    }
    val entryRepoNames = remember(repoCatalogs) {
        val map = mutableMapOf<ProviderId, String>()
        repoCatalogs.forEach { (repoUrl, catalog) ->
            val name = deriveRepoDisplayName(repoUrl, catalog.name)
            catalog.providers.forEach { p ->
                map.putIfAbsent(p.id, name)
            }
        }
        map
    }
    val filteredEntries = remember(catalogEntries, searchQuery, selectedFilter) {
        catalogEntries.filter { entry ->
            val matchesFilter = selectedFilter.matches(entry.capabilities)
            val matchesQuery = searchQuery.isBlank() ||
                entry.name.contains(searchQuery, ignoreCase = true) ||
                (entry.description?.contains(searchQuery, ignoreCase = true) == true) ||
                entry.id.value.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }
    val isLoadingAnyCatalog = repoStatuses.values.any { it is RepoStatus.Loading }
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val isNavRail = rememberNavigationSuiteType() == NavigationSuiteType.NavigationRail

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
            if (!sandboxAvailable) {
                ProviderSecurityWarningCard(
                    sandboxAvailable = false,
                )
            }

            // Quick Actions Row
            ProviderStoreQuickActions(
                onAddRepoClick = { showAddRepoDialog = true },
                onDirectInstallClick = {
                    directInstallError = null
                    showDirectInstallDialog = true
                },
            )

            // Repositories Section Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Dns,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.store_repositories_section),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Repositories Cards List
            if (repositories.isEmpty()) {
                ZenithGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(Res.string.store_repo_empty_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    repositories.forEach { repoUrl ->
                        val status = repoStatuses[repoUrl] ?: RepoStatus.Loading
                        val catalog = repoCatalogs[repoUrl]
                        val displayName = deriveRepoDisplayName(repoUrl, catalog?.name)
                        ConnectedRepositoryCard(
                            repoUrl = repoUrl,
                            status = status,
                            repoName = displayName,
                            onRefresh = { loadRepo(repoUrl) },
                            onDelete = {
                                coroutineScope.launch {
                                    component.extensionRepoRepository.removeRepository(repoUrl)
                                }
                            },
                            onCopyUrl = {
                                component.copyToClipboard(repoUrl, "Repository URL")
                                feedbackMessage = linkCopiedText
                            },
                        )
                    }
                }
            }

            // Catalog Header & List
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.store_catalog_section),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (isLoadingAnyCatalog) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }

            if (catalogEntries.isNotEmpty()) {
                ProviderStoreFilterBar(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    selectedFilter = selectedFilter,
                    onFilterSelect = { selectedFilter = it },
                )
            }

            if (catalogEntries.isEmpty() && !isLoadingAnyCatalog) {
                ZenithGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(Res.string.store_catalog_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else if (filteredEntries.isEmpty() && !isLoadingAnyCatalog) {
                ZenithGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(Res.string.store_search_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                ProviderCatalogInstallSection(
                    entries = filteredEntries,
                    installedProviders = installedProviders,
                    entryRepoNames = entryRepoNames,
                    providerLoader = component.providerLoader,
                    onFeedbackMessage = { feedbackMessage = it },
                )
            }

            Spacer(
                modifier = Modifier.height(
                    com.pilldev.zenith.ui.layout
                        .zenithBottomContentPadding()
                )
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = if (isNavRail) 16.dp else 88.dp),
        )
    }

    if (showAddRepoDialog) {
        AddRepoDialog(
            onDismissRequest = { showAddRepoDialog = false },
            onAdd = { url ->
                showAddRepoDialog = false
                coroutineScope.launch {
                    component.extensionRepoRepository.addRepository(url)
                }
            },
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
}

@Composable
private fun ProviderStoreQuickActions(
    onAddRepoClick: () -> Unit,
    onDirectInstallClick: () -> Unit,
) {
    val contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth < 360.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onAddRepoClick,
                    contentPadding = contentPadding,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.store_add_repo_button),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onDirectInstallClick,
                    contentPadding = contentPadding,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.providers_install_direct_link),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onAddRepoClick,
                    contentPadding = contentPadding,
                    modifier = Modifier.weight(1f).fillMaxHeight().minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.store_add_repo_button),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onDirectInstallClick,
                    contentPadding = contentPadding,
                    modifier = Modifier.weight(1f).fillMaxHeight().minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.providers_install_direct_link),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
