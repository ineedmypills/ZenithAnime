package com.pilldev.zenith.feature.settings.ui.categories

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.feature.settings.store.SettingsStore
import com.pilldev.zenith.feature.settings.ui.SettingsCategoryTitle
import com.pilldev.zenith.feature.settings.ui.SettingsGroupCard
import com.pilldev.zenith.feature.settings.ui.SettingsGroupDivider
import com.pilldev.zenith.feature.settings.ui.SettingsHeader
import com.pilldev.zenith.ui.components.ExpressiveLeadingAvatar
import com.pilldev.zenith.ui.components.ZenithScaffold
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.NavigationSuiteType
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.rememberNavigationSuiteType
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.account_cloud_sync_title
import zenith.core.ui.generated.resources.account_connect_google
import zenith.core.ui.generated.resources.account_google_account_default
import zenith.core.ui.generated.resources.account_google_backup_title
import zenith.core.ui.generated.resources.account_google_connected_format
import zenith.core.ui.generated.resources.account_google_sync_desc
import zenith.core.ui.generated.resources.account_import_bookmarks_desc
import zenith.core.ui.generated.resources.account_logout_google
import zenith.core.ui.generated.resources.account_memory_management_desc
import zenith.core.ui.generated.resources.account_memory_management_title
import zenith.core.ui.generated.resources.account_offline_mode_desc
import zenith.core.ui.generated.resources.account_offline_mode_title
import zenith.core.ui.generated.resources.account_provider_backup_warning
import zenith.core.ui.generated.resources.account_restore_settings
import zenith.core.ui.generated.resources.account_storage_import_title
import zenith.core.ui.generated.resources.bookmark_import_title
import zenith.core.ui.generated.resources.settings_section_account_title
import zenith.core.ui.generated.resources.sync_now

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun AccountCategory(
    component: SettingsComponent,
    onNavigateToBookmarkImport: () -> Unit,
    onNavigateToMemoryManagement: () -> Unit,
    onBack: () -> Unit,
    state: SettingsStore.State,
    modifier: Modifier = Modifier,
    onIntent: (SettingsStore.Intent) -> Unit = component::onIntent,
) {
    val googleDriveManager = component.googleDriveManager
    val playerSettingsManager = component.playerSettingsManager
    val isOffline by playerSettingsManager.isOfflineMode.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val isNavRail = rememberNavigationSuiteType() == NavigationSuiteType.NavigationRail
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val bottomSpacerHeight by animateDpAsState(
        targetValue = com.pilldev.zenith.ui.layout
            .zenithBottomContentPadding(),
        animationSpec = MaterialTheme.zenithMotion.defaultSpatial(),
        label = "account_bottom_spacer",
    )

    LaunchedEffect(component) {
        component.labels.collect { label ->
            when (label) {
                is SettingsStore.Label.ShowMessage -> snackbarHostState.showSnackbar(label.message)
            }
        }
    }

    ZenithScaffold(
        modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            SettingsHeader(
                title = stringResource(Res.string.settings_section_account_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = widthSizeClass.horizontalMargin),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Spacer(modifier = Modifier.height(padding.calculateTopPadding() + 8.dp))

                Column {
                    SettingsCategoryTitle(
                        text = stringResource(Res.string.account_cloud_sync_title),
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(animationSpec = MaterialTheme.zenithMotion.defaultSpatial()),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            ListItem(
                                leadingContent = {
                                    ExpressiveLeadingAvatar(
                                        imageVector = Icons.Outlined.CloudDownload,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                },
                                supportingContent = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text =
                                                if (state.isGoogleLoggedIn) {
                                                    stringResource(
                                                        Res.string.account_google_connected_format,
                                                        state.googleName
                                                            ?: stringResource(Res.string.account_google_account_default),
                                                    )
                                                } else {
                                                    stringResource(Res.string.account_google_sync_desc)
                                                },
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        Text(
                                            text = stringResource(Res.string.account_provider_backup_warning),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = {
                                    Text(stringResource(Res.string.account_google_backup_title))
                                },
                            )

                            val deviceCapabilities = com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities.current
                            val driveAvailability = remember(deviceCapabilities) {
                                com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
                                    optionId = com.pilldev.zenith.domain.model.AppOptionId.GOOGLE_DRIVE_SYNC,
                                    capabilities = deviceCapabilities,
                                    providers = com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
                                    input = com.pilldev.zenith.domain.model
                                        .OptionCompatibilityInput(),
                                )
                            }
                            val driveEnabled = driveAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Available
                            if (driveAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Blocked) {
                                com.pilldev.zenith.ui.compatibility.OptionBlockNotice(
                                    availability = driveAvailability,
                                    onResolve = { res ->
                                        if (res is com.pilldev.zenith.domain.model.OptionResolution.DisableOfflineMode) {
                                            component.playerSettingsManager.setOfflineMode(false)
                                        }
                                    },
                                    modifier = Modifier.padding(top = 8.dp),
                                    testTag = "notice_google_drive_offline",
                                )
                            }

                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (state.isGoogleLoggedIn) {
                                    Button(
                                        onClick = { onIntent(SettingsStore.Intent.SyncNow) },
                                        enabled = driveEnabled,
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).zenithPointerHand(enabled = driveEnabled),
                                        shape = CircleShape,
                                    ) {
                                        Text(stringResource(Res.string.sync_now))
                                    }
                                    FilledTonalButton(
                                        onClick = { onIntent(SettingsStore.Intent.RestoreSettingsFromDrive) },
                                        enabled = driveEnabled,
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).zenithPointerHand(enabled = driveEnabled),
                                        shape = CircleShape,
                                    ) {
                                        Text(stringResource(Res.string.account_restore_settings))
                                    }
                                    OutlinedButton(
                                        onClick = { onIntent(SettingsStore.Intent.LogoutGoogle) },
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).zenithPointerHand(),
                                        shape = CircleShape,
                                        colors =
                                            ButtonDefaults.outlinedButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error,
                                            ),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                    ) {
                                        Text(stringResource(Res.string.account_logout_google))
                                    }
                                } else {
                                    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                                    Button(
                                        onClick = {
                                            val authUrl = googleDriveManager.getAuthorizationRequestUrl()
                                            if (!authUrl.isNullOrBlank()) {
                                                uriHandler.openUri(authUrl)
                                            }
                                        },
                                        enabled = driveEnabled,
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).zenithPointerHand(enabled = driveEnabled),
                                        shape = CircleShape,
                                    ) {
                                        Text(stringResource(Res.string.account_connect_google))
                                    }
                                }
                            }
                        }
                    }
                }

                Column {
                    SettingsCategoryTitle(
                        text = stringResource(Res.string.account_storage_import_title),
                    )
                    SettingsGroupCard {
                        ListItem(
                            modifier =
                                Modifier
                                    .zenithPointerHand()
                                    .toggleable(
                                        value = isOffline,
                                        role = Role.Switch,
                                        onValueChange = { playerSettingsManager.setOfflineMode(it) },
                                    ),
                            leadingContent = {
                                ExpressiveLeadingAvatar(
                                    imageVector = Icons.Outlined.CloudOff,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            },
                            trailingContent = {
                                Switch(
                                    checked = isOffline,
                                    onCheckedChange = null,
                                )
                            },
                            supportingContent = {
                                Text(
                                    text = stringResource(Res.string.account_offline_mode_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = {
                                Text(stringResource(Res.string.account_offline_mode_title))
                            },
                        )
                        SettingsGroupDivider()

                        ListItem(
                            modifier =
                                Modifier
                                    .zenithPointerHand()
                                    .clickable { onNavigateToMemoryManagement() },
                            leadingContent = {
                                ExpressiveLeadingAvatar(
                                    imageVector = Icons.Outlined.Storage,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            },
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            supportingContent = {
                                Text(
                                    text = stringResource(Res.string.account_memory_management_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = {
                                Text(stringResource(Res.string.account_memory_management_title))
                            },
                        )
                        SettingsGroupDivider()

                        ListItem(
                            modifier =
                                Modifier
                                    .zenithPointerHand()
                                    .clickable { onNavigateToBookmarkImport() },
                            leadingContent = {
                                ExpressiveLeadingAvatar(
                                    imageVector = Icons.Outlined.SwapHoriz,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            },
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            supportingContent = {
                                Text(
                                    text = stringResource(Res.string.account_import_bookmarks_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = {
                                Text(stringResource(Res.string.bookmark_import_title))
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(bottomSpacerHeight + padding.calculateBottomPadding()))
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = if (isNavRail) 16.dp else 88.dp),
            )
        }
    }
}
