package com.pilldev.zenith.feature.settings.ui.categories.providers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.ProviderCatalogEntry
import com.pilldev.zenith.feature.settings.ui.categories.ProviderIconSquircle
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.localizedDescription
import com.pilldev.zenith.provider.model.localizedName
import com.pilldev.zenith.ui.components.zenithPointerHand
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.provider_tab_balancers
import zenith.core.ui.generated.resources.providers_badge_catalog
import zenith.core.ui.generated.resources.providers_badge_import
import zenith.core.ui.generated.resources.providers_badge_media
import zenith.core.ui.generated.resources.providers_badge_posters
import zenith.core.ui.generated.resources.providers_badge_subtitles
import zenith.core.ui.generated.resources.providers_badge_timecodes
import zenith.core.ui.generated.resources.providers_badge_torrents
import zenith.core.ui.generated.resources.providers_badge_tracker
import zenith.core.ui.generated.resources.store_details_nsfw_badge
import zenith.core.ui.generated.resources.store_install_button
import zenith.core.ui.generated.resources.store_installed_badge
import zenith.core.ui.generated.resources.store_sandbox_unavailable
import zenith.core.ui.generated.resources.store_unsupported_platform_artifact

@Composable
public fun StorePluginCard(
    entry: ProviderCatalogEntry,
    isInstalled: Boolean,
    isSelected: Boolean,
    isInstalling: Boolean,
    isPlatformSupported: Boolean,
    isSandboxAvailable: Boolean,
    onToggleSelect: (Boolean) -> Unit,
    onInstall: () -> Unit,
    sandboxUnavailableMessage: String,
    modifier: Modifier = Modifier,
    repoName: String? = null,
    localIcon: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val currentLanguage = LocalLocale.current.language

    val localizedTitle = entry.localizedName(currentLanguage)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (!isInstalled) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = onToggleSelect,
                        enabled = isPlatformSupported && isSandboxAvailable,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .let { base -> if (onClick != null) base.zenithPointerHand().clickable(onClick = onClick) else base }
                        .padding(vertical = 2.dp),
                ) {
                    ProviderIconSquircle(
                        iconUrl = entry.icon,
                        fallbackIconUrl = localIcon,
                        providerName = localizedTitle,
                        size = 44.dp,
                        shape = MaterialTheme.shapes.small,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = localizedTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (entry.isNsfw) {
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.errorContainer,
                                ) {
                                    Text(
                                        text = stringResource(Res.string.store_details_nsfw_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "v${entry.version}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (!entry.author.isNullOrBlank()) {
                                Text(
                                    text = "• ${entry.author}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!repoName.isNullOrBlank()) {
                                Text(
                                    text = "• $repoName",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (isInstalled) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(Res.string.store_installed_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = onInstall,
                        enabled = !isInstalling && isPlatformSupported && isSandboxAvailable,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        if (isInstalling) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(Res.string.store_install_button),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }

            if (!isPlatformSupported && !isInstalled) {
                Text(
                    text = stringResource(Res.string.store_unsupported_platform_artifact),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else if (!isSandboxAvailable && !isInstalled) {
                Text(
                    text = sandboxUnavailableMessage.ifBlank {
                        stringResource(Res.string.store_sandbox_unavailable)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            val desc = entry.localizedDescription(currentLanguage).orEmpty()
            if (desc.isNotBlank()) {
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val capSummary = entry.capabilities
                .filter { it != ProviderCapability.UNKNOWN }
                .map { cap ->
                    when (cap) {
                        ProviderCapability.MEDIA_SOURCE,
                        ProviderCapability.STREAM_EXTRACTOR -> stringResource(Res.string.providers_badge_media)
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
                }.filter { it.isNotBlank() }
                .distinct()
                .joinToString(" • ")

            if (capSummary.isNotBlank()) {
                Text(
                    text = capSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
