package com.pilldev.zenith.feature.settings.ui.categories.providers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.ExtensionOff
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.AppOptionId
import com.pilldev.zenith.domain.model.OptionAvailability
import com.pilldev.zenith.domain.model.OptionCompatibilityInput
import com.pilldev.zenith.domain.model.OptionCompatibilityValidator
import com.pilldev.zenith.domain.model.OptionResolution
import com.pilldev.zenith.domain.model.ProviderAvailability
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.CatalogContentPolicy
import com.pilldev.zenith.ui.compatibility.GroupBlockBanner
import com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities
import com.pilldev.zenith.ui.compatibility.OptionBlockNotice
import com.pilldev.zenith.ui.components.ZenithGlassCard
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.NavigationSuiteType
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.rememberNavigationSuiteType
import com.pilldev.zenith.ui.theme.zenithMotion
import com.pilldev.zenith.ui.theme.zenithShapes
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.provider_catalog_metadata_count_format
import zenith.core.ui.generated.resources.provider_catalog_single_choice_hint
import zenith.core.ui.generated.resources.provider_current_rating_format
import zenith.core.ui.generated.resources.provider_filtering_and_censorship
import zenith.core.ui.generated.resources.provider_show_hentai_desc
import zenith.core.ui.generated.resources.provider_show_hentai_title
import zenith.core.ui.generated.resources.provider_tab_empty_catalog
import zenith.core.ui.generated.resources.providers_install_direct_link
import zenith.core.ui.generated.resources.providers_open_store
import zenith.core.ui.generated.resources.setting_max_rating

@Composable
public fun CatalogProvidersTabContent(
    providers: List<ZenithProvider>,
    selectedId: String,
    onSelect: (String) -> Unit,
    currentRatingTitle: String,
    onRatingClick: () -> Unit,
    showHentai: Boolean,
    onToggleShowHentai: (Boolean) -> Unit,
    onNavigateToProviderSettings: (String) -> Unit,
    onRequestUninstall: (ZenithProvider) -> Unit,
    onOpenStore: () -> Unit,
    onDirectInstallClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeModes: Map<String, String> = emptyMap(),
    showCatalogFilters: Boolean = true,
    emptyTextOverride: String? = null,
    currentRatingId: String = "r_plus",
    contentPolicy: CatalogContentPolicy? = null,
    onSwitchProviderApiMode: ((String) -> Unit)? = null,
) {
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
                            text = emptyTextOverride ?: stringResource(Res.string.provider_tab_empty_catalog),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(Res.string.provider_catalog_single_choice_hint),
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
                            text = stringResource(Res.string.provider_catalog_metadata_count_format, providers.size),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(Res.string.provider_catalog_single_choice_hint),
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

                providers.forEach { provider ->
                    val isSelected = selectedId == provider.manifest.id.value
                    InstalledProviderCard(
                        provider = provider,
                        isSelected = isSelected,
                        onSelectToggle = { onSelect(provider.manifest.id.value) },
                        onOpenSettings = { onNavigateToProviderSettings(provider.manifest.id.value) },
                        onRequestUninstall = { onRequestUninstall(provider) },
                        isRadio = true,
                        showDragHandle = false,
                        activeMode = activeModes[provider.manifest.id.value],
                    )
                }
            }

            if (showCatalogFilters) {
                val deviceCapabilities = LocalDeviceCapabilities.current
                val isScraping = activeModes[selectedId].equals("SCRAPING", ignoreCase = true)
                val compatInput = remember(currentRatingId, showHentai, selectedId, isScraping, contentPolicy) {
                    OptionCompatibilityInput(
                        maxRating = currentRatingId,
                        showHentai = showHentai,
                        activeCatalogProviderId = selectedId.ifBlank { null },
                        activeCatalogIsScraping = isScraping,
                        catalogContentPolicy = contentPolicy,
                    )
                }
                val ageRatingAvail = remember(deviceCapabilities, compatInput) {
                    OptionCompatibilityValidator.evaluate(
                        AppOptionId.CATALOG_AGE_RATING,
                        deviceCapabilities,
                        ProviderAvailability.NONE,
                        compatInput,
                    )
                }
                val adultToggleAvail = remember(deviceCapabilities, compatInput) {
                    OptionCompatibilityValidator.evaluate(
                        AppOptionId.CATALOG_ADULT_TOGGLE,
                        deviceCapabilities,
                        ProviderAvailability.NONE,
                        compatInput,
                    )
                }
                val ageRatingEnabled = ageRatingAvail is OptionAvailability.Available
                val adultToggleEnabled = adultToggleAvail is OptionAvailability.Available
                val bothBlocked = ageRatingAvail is OptionAvailability.Blocked && adultToggleAvail is OptionAvailability.Blocked
                val motion = MaterialTheme.zenithMotion
                val adultVisibleByPolicy =
                    if (contentPolicy?.supportsAgeRating == true && contentPolicy.supportsAdultToggle) {
                        val tierAllows = contentPolicy.ratingTiers
                            .firstOrNull { it.id == currentRatingId }
                            ?.allowsAdultToggle
                            ?: (currentRatingId == "r_plus")
                        tierAllows
                    } else {
                        true
                    }
                val handlePolicyResolution: (OptionResolution) -> Unit = { res ->
                    if (res is OptionResolution.SwitchProviderApiMode) {
                        onSwitchProviderApiMode?.invoke(res.providerId)
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.zenithShapes.largeIncreased,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(Res.string.provider_filtering_and_censorship),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                        if (bothBlocked) {
                            GroupBlockBanner(
                                availability = ageRatingAvail,
                                onResolve = if (onSwitchProviderApiMode != null) handlePolicyResolution else null,
                                modifier = Modifier.padding(bottom = 10.dp),
                                testTag = "notice_catalog_censorship_group",
                            )
                        }
                        ListItem(
                            modifier = Modifier
                                .alpha(if (ageRatingEnabled) 1f else 0.38f)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable(enabled = ageRatingEnabled) { onRatingClick() }
                                .testTag("catalog_max_rating_row"),
                            headlineContent = {
                                Text(
                                    text = stringResource(Res.string.setting_max_rating),
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            supportingContent = {
                                Text(
                                    text = stringResource(Res.string.provider_current_rating_format, currentRatingTitle),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                        if (!bothBlocked && ageRatingAvail is OptionAvailability.Blocked) {
                            OptionBlockNotice(
                                availability = ageRatingAvail,
                                onResolve = if (onSwitchProviderApiMode != null) handlePolicyResolution else null,
                                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                                testTag = "notice_catalog_age_rating",
                            )
                        }
                        AnimatedVisibility(
                            visible = adultVisibleByPolicy,
                            enter = expandVertically(motion.defaultSpatial()) + fadeIn(motion.defaultEffects()),
                            exit = shrinkVertically(motion.defaultSpatial()) + fadeOut(motion.defaultEffects()),
                        ) {
                            Column {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                                ListItem(
                                    modifier = Modifier
                                        .alpha(if (adultToggleEnabled) 1f else 0.38f)
                                        .clip(MaterialTheme.shapes.medium)
                                        .toggleable(
                                            value = showHentai && adultToggleEnabled,
                                            enabled = adultToggleEnabled,
                                            role = Role.Switch,
                                            onValueChange = onToggleShowHentai,
                                        ).testTag("catalog_show_hentai_row"),
                                    headlineContent = {
                                        Text(stringResource(Res.string.provider_show_hentai_title), fontWeight = FontWeight.Bold)
                                    },
                                    supportingContent = {
                                        Text(
                                            text = stringResource(Res.string.provider_show_hentai_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    },
                                    trailingContent = {
                                        Switch(
                                            checked = showHentai && adultToggleEnabled,
                                            enabled = adultToggleEnabled,
                                            onCheckedChange = null,
                                        )
                                    },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                )
                                if (!bothBlocked && adultToggleAvail is OptionAvailability.Blocked) {
                                    OptionBlockNotice(
                                        availability = adultToggleAvail,
                                        onResolve = if (onSwitchProviderApiMode != null) handlePolicyResolution else null,
                                        modifier = Modifier.padding(top = 6.dp),
                                        testTag = "notice_catalog_adult_toggle",
                                    )
                                }
                            }
                        }
                    }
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
