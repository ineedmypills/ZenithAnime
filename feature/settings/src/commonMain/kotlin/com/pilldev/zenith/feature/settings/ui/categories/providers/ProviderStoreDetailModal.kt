package com.pilldev.zenith.feature.settings.ui.categories.providers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import com.pilldev.zenith.ui.theme.zenithShapes
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.pilldev.zenith.domain.model.ProviderCatalogEntry
import com.pilldev.zenith.feature.settings.ui.categories.ProviderIconSquircle
import com.pilldev.zenith.provider.model.ContentType
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.ui.layout.LocalWindowSizeClass
import com.pilldev.zenith.ui.layout.isCompactWidth
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.content_type_anime
import zenith.core.ui.generated.resources.content_type_asian_drama
import zenith.core.ui.generated.resources.content_type_cartoon
import zenith.core.ui.generated.resources.content_type_manga
import zenith.core.ui.generated.resources.content_type_movies_series
import zenith.core.ui.generated.resources.provider_mode_api
import zenith.core.ui.generated.resources.provider_mode_api_builtin
import zenith.core.ui.generated.resources.provider_mode_api_custom
import zenith.core.ui.generated.resources.provider_mode_scraping
import zenith.core.ui.generated.resources.provider_tab_balancers
import zenith.core.ui.generated.resources.providers_badge_catalog
import zenith.core.ui.generated.resources.providers_badge_import
import zenith.core.ui.generated.resources.providers_badge_media
import zenith.core.ui.generated.resources.providers_badge_posters
import zenith.core.ui.generated.resources.providers_badge_subtitles
import zenith.core.ui.generated.resources.providers_badge_timecodes
import zenith.core.ui.generated.resources.providers_badge_torrents
import zenith.core.ui.generated.resources.providers_badge_tracker
import zenith.core.ui.generated.resources.store_details_author
import zenith.core.ui.generated.resources.store_details_capabilities
import zenith.core.ui.generated.resources.store_details_cons
import zenith.core.ui.generated.resources.store_details_content_types
import zenith.core.ui.generated.resources.store_details_highlights
import zenith.core.ui.generated.resources.store_details_homepage
import zenith.core.ui.generated.resources.store_details_modes
import zenith.core.ui.generated.resources.store_details_nsfw_badge
import zenith.core.ui.generated.resources.store_details_pros
import zenith.core.ui.generated.resources.store_details_repo
import zenith.core.ui.generated.resources.store_details_uninstall
import zenith.core.ui.generated.resources.store_details_version
import zenith.core.ui.generated.resources.store_install_button
import zenith.core.ui.generated.resources.store_sandbox_unavailable
import zenith.core.ui.generated.resources.store_unsupported_platform_artifact

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun ProviderStoreDetailModal(
    entry: ProviderCatalogEntry,
    isInstalled: Boolean,
    isInstalling: Boolean,
    isPlatformSupported: Boolean,
    isSandboxAvailable: Boolean,
    sandboxUnavailableMessage: String,
    onDismissRequest: () -> Unit,
    onInstall: () -> Unit,
    onUninstall: () -> Unit,
    modifier: Modifier = Modifier,
    repoName: String? = null,
    localIcon: String? = null,
) {
    val windowSizeClass = LocalWindowSizeClass.current
    val isCompact = windowSizeClass.isCompactWidth

    val content = @Composable { contentPadding: Modifier ->
        ProviderStoreDetailContent(
            entry = entry,
            isInstalled = isInstalled,
            isInstalling = isInstalling,
            isPlatformSupported = isPlatformSupported,
            isSandboxAvailable = isSandboxAvailable,
            sandboxUnavailableMessage = sandboxUnavailableMessage,
            repoName = repoName,
            localIcon = localIcon,
            onInstall = onInstall,
            onUninstall = onUninstall,
            modifier = contentPadding,
        )
    }

    if (isCompact) {
        val sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            )
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = com.pilldev.zenith.ui.theme.CornerExtraLargeTop,
            modifier = modifier,
        ) {
            content(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp))
        }
    } else {
        Dialog(onDismissRequest = onDismissRequest) {
            Surface(
                shape = MaterialTheme.zenithShapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = modifier
                    .widthIn(max = 640.dp)
                    .heightIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                content(Modifier.padding(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderStoreDetailContent(
    entry: ProviderCatalogEntry,
    isInstalled: Boolean,
    isInstalling: Boolean,
    isPlatformSupported: Boolean,
    isSandboxAvailable: Boolean,
    sandboxUnavailableMessage: String,
    repoName: String?,
    localIcon: String?,
    onInstall: () -> Unit,
    onUninstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentLanguage = LocalLocale.current.language

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            ProviderIconSquircle(
                iconUrl = entry.icon,
                fallbackIconUrl = localIcon,
                providerName = entry.localizedName(currentLanguage),
                size = 64.dp,
                shape = MaterialTheme.shapes.medium,
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = entry.localizedName(currentLanguage),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (entry.isNsfw) {
                        Surface(shape = MaterialTheme.shapes.extraSmall, color = MaterialTheme.colorScheme.errorContainer) {
                            Text(
                                text = stringResource(Res.string.store_details_nsfw_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.store_details_version, entry.version),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val author = entry.author
                    if (!author.isNullOrBlank()) {
                        Text(
                            text = "• " + stringResource(Res.string.store_details_author, author),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (!repoName.isNullOrBlank()) {
                    Text(
                        text = stringResource(Res.string.store_details_repo, repoName),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Action Bar (Install / Uninstall / Homepage)
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isInstalled) {
                OutlinedButton(
                    onClick = onUninstall,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(Res.string.store_details_uninstall))
                }
            } else {
                Button(
                    onClick = onInstall,
                    enabled = !isInstalling && isPlatformSupported && isSandboxAvailable,
                    modifier = Modifier.weight(1f),
                ) {
                    if (isInstalling) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(Res.string.store_install_button))
                    }
                }
            }

            val uriHandler = LocalUriHandler.current
            val homepage = entry.homepage
            if (!homepage.isNullOrBlank()) {
                OutlinedButton(onClick = { runCatching { uriHandler.openUri(homepage) }.let { } }) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(Res.string.store_details_homepage))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Full description
        val description = entry.localizedDescription(currentLanguage).orEmpty()
        if (description.isNotBlank()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        if (entry.contentTypes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.store_details_content_types),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                entry.contentTypes.forEach { ct ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = contentTypeLabel(ct),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        if (entry.capabilities.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.store_details_capabilities),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                entry.capabilities.filter { it != ProviderCapability.UNKNOWN }.forEach { cap ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = capabilityLabel(cap),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        if (entry.supportedModes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.store_details_modes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                entry.supportedModes.forEach { mode ->
                    val label = when (mode) {
                        "API" -> stringResource(Res.string.provider_mode_api)
                        "API_BUILTIN" -> stringResource(Res.string.provider_mode_api_builtin)
                        "API_CUSTOM" -> stringResource(Res.string.provider_mode_api_custom)
                        "SCRAPING" -> stringResource(Res.string.provider_mode_scraping)
                        else -> mode
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        val highlights = entry.localizedHighlights(currentLanguage)
        if (highlights.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.store_details_highlights),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                highlights.forEach { highlight ->
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = highlight,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        EvaluationSection(
            title = stringResource(Res.string.store_details_pros),
            items = entry.localizedPros(currentLanguage),
            icon = Icons.Outlined.Check,
            tint = MaterialTheme.colorScheme.primary,
        )

        EvaluationSection(
            title = stringResource(Res.string.store_details_cons),
            items = entry.localizedCons(currentLanguage),
            icon = Icons.Outlined.Close,
            tint = MaterialTheme.colorScheme.error,
        )

        if (!isPlatformSupported && !isInstalled) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(Res.string.store_unsupported_platform_artifact),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        } else if (!isSandboxAvailable && !isInstalled) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = sandboxUnavailableMessage.ifBlank {
                    stringResource(Res.string.store_sandbox_unavailable)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun EvaluationSection(
    title: String,
    items: List<String>,
    icon: ImageVector,
    tint: Color
) {
    if (items.isEmpty()) return
    Spacer(modifier = Modifier.height(16.dp))
    Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tint)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
        items.forEach { item ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = tint)
                Text(text = item, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun contentTypeLabel(ct: ContentType): String =
    when (ct) {
        ContentType.ANIME -> stringResource(Res.string.content_type_anime)
        ContentType.ASIAN_DRAMA -> stringResource(Res.string.content_type_asian_drama)
        ContentType.MOVIES_SERIES -> stringResource(Res.string.content_type_movies_series)
        ContentType.CARTOON -> stringResource(Res.string.content_type_cartoon)
        ContentType.MANGA -> stringResource(Res.string.content_type_manga)
    }

@Composable
private fun capabilityLabel(cap: ProviderCapability): String =
    when (cap) {
        ProviderCapability.MEDIA_SOURCE, ProviderCapability.STREAM_EXTRACTOR -> stringResource(Res.string.providers_badge_media)
        ProviderCapability.POSTER_SOURCE -> stringResource(Res.string.providers_badge_posters)
        ProviderCapability.CATALOG -> stringResource(Res.string.providers_badge_catalog)
        ProviderCapability.SKIP_TIMINGS -> stringResource(Res.string.providers_badge_timecodes)
        ProviderCapability.SUBTITLES -> stringResource(Res.string.providers_badge_subtitles)
        ProviderCapability.IMPORT -> stringResource(Res.string.providers_badge_import)
        ProviderCapability.TRACKER -> stringResource(Res.string.providers_badge_tracker)
        ProviderCapability.TORRENT_SOURCE -> stringResource(Res.string.providers_badge_torrents)
        ProviderCapability.BALANCER -> stringResource(Res.string.provider_tab_balancers)
        ProviderCapability.UNKNOWN -> ""
    }
