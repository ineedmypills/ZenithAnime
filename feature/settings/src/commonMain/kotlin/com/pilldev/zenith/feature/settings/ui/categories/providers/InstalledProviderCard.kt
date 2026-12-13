package com.pilldev.zenith.feature.settings.ui.categories.providers

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.feature.settings.ui.categories.ProviderIconSquircle
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.localizedDescription
import com.pilldev.zenith.provider.model.localizedName
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.provider_fallback_hint
import zenith.core.ui.generated.resources.provider_mode_api
import zenith.core.ui.generated.resources.provider_mode_api_builtin
import zenith.core.ui.generated.resources.provider_mode_api_custom
import zenith.core.ui.generated.resources.provider_mode_api_only
import zenith.core.ui.generated.resources.provider_mode_scraping
import zenith.core.ui.generated.resources.provider_mode_scraping_only
import zenith.core.ui.generated.resources.provider_tab_balancers
import zenith.core.ui.generated.resources.providers_badge_catalog
import zenith.core.ui.generated.resources.providers_badge_import
import zenith.core.ui.generated.resources.providers_badge_media
import zenith.core.ui.generated.resources.providers_badge_posters
import zenith.core.ui.generated.resources.providers_badge_subtitles
import zenith.core.ui.generated.resources.providers_badge_timecodes
import zenith.core.ui.generated.resources.providers_badge_torrents
import zenith.core.ui.generated.resources.providers_badge_tracker
import zenith.core.ui.generated.resources.settings_title
import zenith.core.ui.generated.resources.store_details_uninstall

@Composable
public fun InstalledProviderCard(
    provider: ZenithProvider,
    isSelected: Boolean,
    onSelectToggle: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onRequestUninstall: () -> Unit,
    modifier: Modifier = Modifier,
    isRadio: Boolean = false,
    showDragHandle: Boolean = false,
    showToggle: Boolean = true,
    activeMode: String? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    canMoveUp: Boolean = true,
    canMoveDown: Boolean = true,
) {
    val manifest = provider.manifest
    val isCardSelected = isSelected && showToggle
    val currentLanguage = LocalLocale.current.language
    val displayName = manifest.localizedName(currentLanguage).ifBlank { manifest.name }

    val motion = MaterialTheme.zenithMotion
    val containerColor by animateColorAsState(
        targetValue = if (isCardSelected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = motion.fastEffects(),
        label = "InstalledProviderCardContainerColor",
    )
    val titleColor by animateColorAsState(
        targetValue = if (isCardSelected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = motion.fastEffects(),
        label = "InstalledProviderCardTitleColor",
    )

    var showMenu by rememberSaveable { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = if (isCardSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (showDragHandle) {
                    Icon(
                        imageVector = Icons.Outlined.DragIndicator,
                        contentDescription = stringResource(Res.string.provider_fallback_hint),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 4.dp).size(22.dp),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .zenithPointerHand()
                        .clickable(onClick = onOpenSettings)
                        .padding(vertical = 2.dp),
                ) {
                    ProviderIconSquircle(
                        iconUrl = manifest.icon,
                        providerName = displayName,
                        size = 40.dp,
                        shape = CircleShape,
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "v${manifest.version}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )

                            val supportedModes = manifest.supportedModes
                            if (supportedModes.isNotEmpty()) {
                                val isSingleMode = supportedModes.size == 1
                                val current = activeMode?.takeIf { it in supportedModes }
                                    ?: supportedModes.firstOrNull()
                                    ?: "API"
                                val (badgeText, badgeContainer, badgeContent) = if (isSingleMode) {
                                    when (supportedModes.first()) {
                                        "API" -> Triple(
                                            stringResource(Res.string.provider_mode_api_only),
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        "SCRAPING" -> Triple(
                                            stringResource(Res.string.provider_mode_scraping_only),
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                            MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                        else -> Triple(
                                            supportedModes.first(),
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    when (current) {
                                        "API" -> Triple(
                                            stringResource(Res.string.provider_mode_api),
                                            MaterialTheme.colorScheme.primaryContainer,
                                            MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                        "API_BUILTIN" -> Triple(
                                            stringResource(Res.string.provider_mode_api_builtin),
                                            MaterialTheme.colorScheme.primaryContainer,
                                            MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                        "API_CUSTOM" -> Triple(
                                            stringResource(Res.string.provider_mode_api_custom),
                                            MaterialTheme.colorScheme.tertiaryContainer,
                                            MaterialTheme.colorScheme.onTertiaryContainer,
                                        )
                                        "SCRAPING" -> Triple(
                                            stringResource(Res.string.provider_mode_scraping),
                                            MaterialTheme.colorScheme.secondaryContainer,
                                            MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                        else -> Triple(
                                            current,
                                            MaterialTheme.colorScheme.primaryContainer,
                                            MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = badgeContainer,
                                ) {
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = badgeContent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val moveHint = stringResource(Res.string.provider_fallback_hint)
                    if (onMoveUp != null) {
                        ZenithTooltip(text = moveHint) {
                            IconButton(
                                onClick = onMoveUp,
                                enabled = canMoveUp,
                                modifier = Modifier.minimumInteractiveComponentSize().zenithPointerHand(enabled = canMoveUp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardArrowUp,
                                    contentDescription = moveHint,
                                )
                            }
                        }
                    }
                    if (onMoveDown != null) {
                        ZenithTooltip(text = moveHint) {
                            IconButton(
                                onClick = onMoveDown,
                                enabled = canMoveDown,
                                modifier = Modifier.minimumInteractiveComponentSize().zenithPointerHand(enabled = canMoveDown),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = moveHint,
                                )
                            }
                        }
                    }
                    if (showToggle) {
                        if (isRadio) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectToggle(true) },
                            )
                        } else {
                            Switch(
                                checked = isSelected,
                                onCheckedChange = onSelectToggle,
                            )
                        }
                    }

                    Box {
                        val settingsDesc = stringResource(Res.string.settings_title)
                        ZenithTooltip(text = settingsDesc) {
                            IconButton(
                                onClick = { showMenu = true },
                                modifier = Modifier.zenithPointerHand(),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = settingsDesc,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.settings_title)) },
                                onClick = {
                                    showMenu = false
                                    onOpenSettings()
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = null,
                                    )
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(Res.string.store_details_uninstall),
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onRequestUninstall()
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                },
                            )
                        }
                    }
                }
            }

            val desc = manifest.localizedDescription(currentLanguage).ifBlank { manifest.description }
            if (desc.isNotBlank()) {
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val capSummary = manifest.capabilities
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
