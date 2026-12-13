package com.pilldev.zenith.feature.settings.ui.categories.providers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import com.pilldev.zenith.ui.theme.zenithShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import arrow.core.Either
import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.model.ProviderCatalogEntry
import com.pilldev.zenith.domain.model.ProviderSandboxState
import com.pilldev.zenith.domain.repository.ProviderLoader
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.store_batch_install_error
import zenith.core.ui.generated.resources.store_batch_install_success
import zenith.core.ui.generated.resources.store_install_all
import zenith.core.ui.generated.resources.store_install_item_error
import zenith.core.ui.generated.resources.store_install_item_success
import zenith.core.ui.generated.resources.store_sandbox_unavailable
import zenith.core.ui.generated.resources.store_selected_count
import zenith.core.ui.generated.resources.store_uninstall_error
import zenith.core.ui.generated.resources.store_uninstall_success
import zenith.core.ui.generated.resources.store_unsupported_platform_artifact

private val logger = Logger.withTag("ProviderStore")

@Composable
internal fun ProviderCatalogInstallSection(
    entries: List<ProviderCatalogEntry>,
    installedProviders: List<ZenithProvider>,
    entryRepoNames: Map<ProviderId, String>,
    providerLoader: ProviderLoader,
    onFeedbackMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    var selectedIds by rememberSaveable(
        stateSaver = listSaver(
            save = { set -> set.map { it.value } },
            restore = { list -> list.map(::ProviderId).toSet() },
        ),
    ) { mutableStateOf<Set<ProviderId>>(emptySet()) }
    var detailEntry by remember { mutableStateOf<ProviderCatalogEntry?>(null) }
    val installingIds by providerLoader.installingIds.collectAsState()
    val batchSuccessText = stringResource(Res.string.store_batch_install_success)
    val batchErrorText = stringResource(Res.string.store_batch_install_error)
    val unsupportedPlatformText = stringResource(Res.string.store_unsupported_platform_artifact)
    val sandboxUnavailableText = stringResource(Res.string.store_sandbox_unavailable)
    val sandboxAvailable = providerLoader.sandboxState == ProviderSandboxState.AVAILABLE

    fun performInstall(
        entry: ProviderCatalogEntry,
        successMessage: String,
        errorMessagePrefix: String,
    ) {
        val artifact = entry.artifactFor(providerLoader.platform)
        if (artifact == null) {
            onFeedbackMessage(unsupportedPlatformText)
            return
        }
        if (installingIds.contains(entry.id)) {
            return
        }
        logger.i { "Starting provider installation from ${artifact.url}" }
        providerLoader.launchInstall(
            downloadUrl = artifact.url,
            sha256 = artifact.sha256,
            providerId = entry.id,
        ) { result ->
            when (result) {
                is Either.Right -> logger.i { "Successfully installed provider package ${result.value.manifest.name} (${result.value.manifest.id.value})" }
                is Either.Left -> logger.e(result.value.cause) { "Failed to install provider package from ${artifact.url}: ${result.value.message}" }
            }
            onFeedbackMessage(
                when (result) {
                    is Either.Right -> successMessage
                    is Either.Left -> "$errorMessagePrefix${result.value.message}"
                },
            )
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isTwoColumn = maxWidth >= 600.dp
        if (isTwoColumn) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                entries.chunked(2).forEach { rowEntries ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowEntries.forEach { entry ->
                            val isInstalled = installedProviders.any { it.manifest.id == entry.id }
                            val isSelected = selectedIds.contains(entry.id)
                            val isItemInstalling = installingIds.contains(entry.id)
                            val artifact = entry.artifactFor(providerLoader.platform)
                            val localIcon = installedProviders.firstOrNull { it.manifest.id == entry.id }?.manifest?.icon
                            val successText = stringResource(Res.string.store_install_item_success, entry.name)
                            val errorText = stringResource(Res.string.store_install_item_error, "")

                            StorePluginCard(
                                entry = entry,
                                isInstalled = isInstalled,
                                isSelected = isSelected,
                                isInstalling = isItemInstalling,
                                isPlatformSupported = artifact != null,
                                isSandboxAvailable = sandboxAvailable,
                                sandboxUnavailableMessage = sandboxUnavailableText,
                                repoName = entryRepoNames[entry.id],
                                localIcon = localIcon,
                                onClick = { detailEntry = entry },
                                onToggleSelect = { checked ->
                                    selectedIds = if (checked) selectedIds + entry.id else selectedIds - entry.id
                                },
                                onInstall = {
                                    performInstall(entry, successText, errorText)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rowEntries.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                entries.forEach { entry ->
                    val isInstalled = installedProviders.any { it.manifest.id == entry.id }
                    val isSelected = selectedIds.contains(entry.id)
                    val isItemInstalling = installingIds.contains(entry.id)
                    val artifact = entry.artifactFor(providerLoader.platform)
                    val localIcon = installedProviders.firstOrNull { it.manifest.id == entry.id }?.manifest?.icon
                    val successText = stringResource(Res.string.store_install_item_success, entry.name)
                    val errorText = stringResource(Res.string.store_install_item_error, "")

                    StorePluginCard(
                        entry = entry,
                        isInstalled = isInstalled,
                        isSelected = isSelected,
                        isInstalling = isItemInstalling,
                        isPlatformSupported = artifact != null,
                        isSandboxAvailable = sandboxAvailable,
                        sandboxUnavailableMessage = sandboxUnavailableText,
                        repoName = entryRepoNames[entry.id],
                        localIcon = localIcon,
                        onClick = { detailEntry = entry },
                        onToggleSelect = { checked ->
                            selectedIds = if (checked) selectedIds + entry.id else selectedIds - entry.id
                        },
                        onInstall = {
                            performInstall(entry, successText, errorText)
                        },
                    )
                }
            }
        }
    }

    detailEntry?.let { selectedDetail ->
        val isInstalled = installedProviders.any { it.manifest.id == selectedDetail.id }
        val isItemInstalling = installingIds.contains(selectedDetail.id)
        val artifact = selectedDetail.artifactFor(providerLoader.platform)
        val localIcon = installedProviders.firstOrNull { it.manifest.id == selectedDetail.id }?.manifest?.icon
        val successText = stringResource(Res.string.store_install_item_success, selectedDetail.name)
        val errorText = stringResource(Res.string.store_install_item_error, "")
        val uninstallSuccessText = stringResource(Res.string.store_uninstall_success)
        val uninstallErrorText = stringResource(Res.string.store_uninstall_error, "")

        ProviderStoreDetailModal(
            entry = selectedDetail,
            isInstalled = isInstalled,
            isInstalling = isItemInstalling,
            isPlatformSupported = artifact != null,
            isSandboxAvailable = sandboxAvailable,
            sandboxUnavailableMessage = sandboxUnavailableText,
            repoName = entryRepoNames[selectedDetail.id],
            localIcon = localIcon,
            onDismissRequest = { detailEntry = null },
            onInstall = {
                performInstall(selectedDetail, successText, errorText)
            },
            onUninstall = {
                coroutineScope.launch {
                    when (val result = providerLoader.uninstall(selectedDetail.id)) {
                        is Either.Right -> {
                            onFeedbackMessage(uninstallSuccessText)
                            detailEntry = null
                        }
                        is Either.Left -> onFeedbackMessage("$uninstallErrorText${result.value.message}")
                    }
                }
            },
        )
    }

    AnimatedVisibility(visible = selectedIds.isNotEmpty()) {
        Surface(
            shape = MaterialTheme.zenithShapes.largeIncreased,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.store_selected_count, selectedIds.size),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                val isAnySelectedInstalling = selectedIds.any { installingIds.contains(it) }
                Button(
                    onClick = {
                        val selectedEntries = entries.filter { selectedIds.contains(it.id) }
                        val unsupportedCount = selectedEntries.count { it.artifactFor(providerLoader.platform) == null }
                        repeat(unsupportedCount) {
                            onFeedbackMessage(unsupportedPlatformText)
                        }
                        val eligible = selectedEntries.filterNot { installingIds.contains(it.id) }
                        selectedIds = emptySet()
                        eligible.forEach { entry ->
                            entry.artifactFor(providerLoader.platform)?.let { artifact ->
                                logger.i { "Starting batch provider installation from ${artifact.url}" }
                                providerLoader.launchInstall(
                                    downloadUrl = artifact.url,
                                    sha256 = artifact.sha256,
                                    providerId = entry.id,
                                ) { result ->
                                    when (result) {
                                        is Either.Right -> logger.i { "Successfully installed provider package ${result.value.manifest.name} (${result.value.manifest.id.value})" }
                                        is Either.Left -> logger.e(result.value.cause) { "Failed to install provider package from ${artifact.url}: ${result.value.message}" }
                                    }
                                    onFeedbackMessage(
                                        when (result) {
                                            is Either.Right -> batchSuccessText
                                            is Either.Left -> "$batchErrorText: ${result.value.message}"
                                        },
                                    )
                                }
                            }
                        }
                    },
                    enabled = !isAnySelectedInstalling && sandboxAvailable,
                ) {
                    if (isAnySelectedInstalling) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text(stringResource(Res.string.store_install_all))
                    }
                }
            }
        }
    }
}
