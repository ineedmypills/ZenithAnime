package com.pilldev.zenith.feature.settings.ui.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.lifecycle.LifecycleOwner
import com.pilldev.zenith.domain.model.NotificationChannels
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.feature.settings.ui.SettingsCategoryTitle
import com.pilldev.zenith.feature.settings.ui.SettingsGroupCard
import com.pilldev.zenith.feature.settings.ui.SettingsGroupDivider
import com.pilldev.zenith.ui.components.ExpressiveLeadingAvatar
import com.pilldev.zenith.ui.components.ZenithScaffold
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.haptic.HapticType
import com.pilldev.zenith.ui.haptic.LocalHapticManager
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.NavigationSuiteType
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.rememberNavigationSuiteType
import com.pilldev.zenith.ui.theme.onSuccessContainer
import com.pilldev.zenith.ui.theme.successContainer
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.notification_category_channels_desc
import zenith.core.ui.generated.resources.notification_category_channels_title
import zenith.core.ui.generated.resources.notification_channel_downloads_desc
import zenith.core.ui.generated.resources.notification_channel_downloads_title
import zenith.core.ui.generated.resources.notification_channel_import_desc
import zenith.core.ui.generated.resources.notification_channel_import_title
import zenith.core.ui.generated.resources.notification_channel_new_episodes_desc
import zenith.core.ui.generated.resources.notification_channel_new_episodes_title
import zenith.core.ui.generated.resources.notification_channel_new_seasons_desc
import zenith.core.ui.generated.resources.notification_channel_new_seasons_title
import zenith.core.ui.generated.resources.notification_channel_open_system
import zenith.core.ui.generated.resources.notification_haptics_desc
import zenith.core.ui.generated.resources.notification_haptics_title
import zenith.core.ui.generated.resources.notification_status_channel_blocked
import zenith.core.ui.generated.resources.notification_status_denied
import zenith.core.ui.generated.resources.notification_status_granted
import zenith.core.ui.generated.resources.notification_status_open_settings
import zenith.core.ui.generated.resources.notification_status_title
import zenith.core.ui.generated.resources.settings_section_notifications_title

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun NotificationsCategory(
    component: SettingsComponent,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val notificationSettingsRepository = component.notificationSettingsRepository
    val notificationPermissionManager = component.notificationPermissionManager
    val hapticManager = LocalHapticManager.current

    val notifyDownloads by notificationSettingsRepository.notifyDownloads.collectAsState()
    val notifyImports by notificationSettingsRepository.notifyImports.collectAsState()
    val notifyNewEpisodes by notificationSettingsRepository.notifyNewEpisodes.collectAsState()
    val notifyNewSeasons by notificationSettingsRepository.notifyNewSeasons.collectAsState()
    val hapticFeedbackEnabled by notificationSettingsRepository.hapticFeedbackEnabled.collectAsState()
    val baseCapabilities = com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities.current

    var refreshTick by remember { mutableIntStateOf(0) }
    var isPermissionGranted by remember {
        mutableStateOf(notificationPermissionManager.isPermissionGranted())
    }
    val refreshPermissionStatus: () -> Unit = {
        isPermissionGranted = notificationPermissionManager.isPermissionGranted()
        refreshTick++
    }

    val lifecycleOwner = component as? LifecycleOwner
    DisposableEffect(lifecycleOwner, notificationPermissionManager) {
        val lifecycle = lifecycleOwner?.lifecycle
        if (lifecycle != null) {
            val callback = object : Lifecycle.Callbacks {
                override fun onResume() {
                    refreshPermissionStatus()
                }
            }
            lifecycle.subscribe(callback)
            onDispose { lifecycle.unsubscribe(callback) }
        } else {
            onDispose {}
        }
    }

    val isWindowFocused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(isWindowFocused) {
        if (isWindowFocused) {
            refreshPermissionStatus()
        }
    }

    val widthSizeClass = LocalZenithWidthSizeClass.current
    val isNavRail = rememberNavigationSuiteType() == NavigationSuiteType.NavigationRail
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    ZenithScaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            com.pilldev.zenith.feature.settings.ui.SettingsHeader(
                title = stringResource(Res.string.settings_section_notifications_title),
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
                        .widthIn(max = 840.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = widthSizeClass.horizontalMargin),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Spacer(modifier = Modifier.height(padding.calculateTopPadding() + 8.dp))
                // Card 1: System Permission Status
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                ExpressiveLeadingAvatar(
                                    imageVector = Icons.Outlined.Notifications,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(Res.string.notification_status_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color =
                                    if (isPermissionGranted) {
                                        MaterialTheme.colorScheme.successContainer
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer
                                    },
                                contentColor =
                                    if (isPermissionGranted) {
                                        MaterialTheme.colorScheme.onSuccessContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Icon(
                                        imageVector =
                                            if (isPermissionGranted) Icons.Default.Check else Icons.Default.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text =
                                            stringResource(
                                                if (isPermissionGranted) {
                                                    Res.string.notification_status_granted
                                                } else {
                                                    Res.string.notification_status_denied
                                                },
                                            ),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                notificationPermissionManager.openSystemNotificationSettings()
                                refreshPermissionStatus()
                            },
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).zenithPointerHand(),
                            shape = CircleShape,
                        ) {
                            Text(stringResource(Res.string.notification_status_open_settings))
                        }
                    }
                }

                val hapticsAvailability = remember(baseCapabilities) {
                    com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
                        optionId = com.pilldev.zenith.domain.model.AppOptionId.HAPTIC_FEEDBACK,
                        capabilities = baseCapabilities,
                        providers = com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
                        input = com.pilldev.zenith.domain.model
                            .OptionCompatibilityInput(),
                    )
                }
                val channelsAvailability = remember(baseCapabilities, isPermissionGranted) {
                    com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
                        optionId = com.pilldev.zenith.domain.model.AppOptionId.NOTIFICATION_CHANNELS,
                        capabilities = baseCapabilities.copy(notificationsGranted = isPermissionGranted),
                        providers = com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
                        input = com.pilldev.zenith.domain.model
                            .OptionCompatibilityInput(),
                    )
                }

                if (channelsAvailability !is com.pilldev.zenith.domain.model.OptionAvailability.Hidden) {
                    Column {
                        SettingsCategoryTitle(
                            text = stringResource(Res.string.notification_category_channels_title),
                        )
                        Text(
                            text = stringResource(Res.string.notification_category_channels_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                        )
                        if (channelsAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Blocked) {
                            com.pilldev.zenith.ui.compatibility.GroupBlockBanner(
                                availability = channelsAvailability,
                                onResolve = { res ->
                                    when (res) {
                                        com.pilldev.zenith.domain.model.OptionResolution.RequestNotificationPermission,
                                        com.pilldev.zenith.domain.model.OptionResolution.OpenSystemNotificationSettings,
                                        -> notificationPermissionManager.openSystemNotificationSettings()
                                        else -> Unit
                                    }
                                },
                                modifier = Modifier.padding(bottom = 8.dp),
                                testTag = "notice_notification_channels",
                            )
                        }
                        SettingsGroupCard {
                            val channelsEnabled = channelsAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Available
                            val isDownloadsBlocked = remember(refreshTick) {
                                notificationPermissionManager.isChannelBlocked(
                                    NotificationChannels.CHANNEL_DOWNLOADS_COMPLETED,
                                )
                            }
                            NotificationChannelRow(
                                title = stringResource(Res.string.notification_channel_downloads_title),
                                description = stringResource(Res.string.notification_channel_downloads_desc),
                                checked = notifyDownloads && channelsEnabled && !isDownloadsBlocked,
                                enabled = channelsEnabled && !isDownloadsBlocked,
                                onCheckedChange = { notificationSettingsRepository.setNotifyDownloads(it) },
                                isChannelBlocked = isDownloadsBlocked,
                                onOpenChannelSettings = {
                                    notificationPermissionManager.openChannelNotificationSettings(
                                        NotificationChannels.CHANNEL_DOWNLOADS_COMPLETED,
                                    )
                                },
                            )
                            SettingsGroupDivider()

                            val isImportsBlocked = remember(refreshTick) {
                                notificationPermissionManager.isChannelBlocked(
                                    NotificationChannels.CHANNEL_IMPORT,
                                )
                            }
                            NotificationChannelRow(
                                title = stringResource(Res.string.notification_channel_import_title),
                                description = stringResource(Res.string.notification_channel_import_desc),
                                checked = notifyImports && channelsEnabled && !isImportsBlocked,
                                enabled = channelsEnabled && !isImportsBlocked,
                                onCheckedChange = { notificationSettingsRepository.setNotifyImports(it) },
                                isChannelBlocked = isImportsBlocked,
                                onOpenChannelSettings = {
                                    notificationPermissionManager.openChannelNotificationSettings(
                                        NotificationChannels.CHANNEL_IMPORT,
                                    )
                                },
                            )
                            SettingsGroupDivider()

                            val isNewEpisodesBlocked = remember(refreshTick) {
                                notificationPermissionManager.isChannelBlocked(
                                    NotificationChannels.CHANNEL_NEW_EPISODES,
                                )
                            }
                            NotificationChannelRow(
                                title = stringResource(Res.string.notification_channel_new_episodes_title),
                                description = stringResource(Res.string.notification_channel_new_episodes_desc),
                                checked = notifyNewEpisodes && channelsEnabled && !isNewEpisodesBlocked,
                                enabled = channelsEnabled && !isNewEpisodesBlocked,
                                onCheckedChange = { notificationSettingsRepository.setNotifyNewEpisodes(it) },
                                isChannelBlocked = isNewEpisodesBlocked,
                                onOpenChannelSettings = {
                                    notificationPermissionManager.openChannelNotificationSettings(
                                        NotificationChannels.CHANNEL_NEW_EPISODES,
                                    )
                                },
                            )
                            SettingsGroupDivider()

                            val isNewSeasonsBlocked = remember(refreshTick) {
                                notificationPermissionManager.isChannelBlocked(
                                    NotificationChannels.CHANNEL_NEW_SEASONS,
                                )
                            }
                            NotificationChannelRow(
                                title = stringResource(Res.string.notification_channel_new_seasons_title),
                                description = stringResource(Res.string.notification_channel_new_seasons_desc),
                                checked = notifyNewSeasons && channelsEnabled && !isNewSeasonsBlocked,
                                enabled = channelsEnabled && !isNewSeasonsBlocked,
                                onCheckedChange = { notificationSettingsRepository.setNotifyNewSeasons(it) },
                                isChannelBlocked = isNewSeasonsBlocked,
                                onOpenChannelSettings = {
                                    notificationPermissionManager.openChannelNotificationSettings(
                                        NotificationChannels.CHANNEL_NEW_SEASONS,
                                    )
                                },
                            )
                        }
                    }
                }

                // Card 3: Tactile Feedback (Haptics)
                if (hapticsAvailability !is com.pilldev.zenith.domain.model.OptionAvailability.Hidden) {
                    SettingsGroupCard {
                        ListItem(
                            modifier =
                                Modifier
                                    .zenithPointerHand()
                                    .toggleable(
                                        value = hapticFeedbackEnabled,
                                        role = Role.Switch,
                                        onValueChange = { next ->
                                            notificationSettingsRepository.setHapticFeedbackEnabled(next)
                                            if (next) {
                                                hapticManager.performHapticFeedback(HapticType.CLICK)
                                            }
                                        },
                                    ),
                            leadingContent = {
                                ExpressiveLeadingAvatar(
                                    imageVector = Icons.Outlined.Vibration,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            },
                            headlineContent = {
                                Text(text = stringResource(Res.string.notification_haptics_title))
                            },
                            supportingContent = {
                                Text(text = stringResource(Res.string.notification_haptics_desc))
                            },
                            trailingContent = {
                                Switch(
                                    checked = hapticFeedbackEnabled,
                                    onCheckedChange = null,
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                    }
                }

                Spacer(
                    modifier = Modifier.height(
                        padding.calculateBottomPadding() + com.pilldev.zenith.ui.layout
                            .zenithBottomContentPadding(),
                    ),
                )
            }
        }
    }
}

@Composable
private fun NotificationChannelRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isChannelBlocked: Boolean,
    onOpenChannelSettings: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ListItem(
            modifier =
                Modifier
                    .weight(1f)
                    .alpha(if (enabled) 1f else 0.38f)
                    .zenithPointerHand(enabled = enabled)
                    .toggleable(
                        value = checked,
                        enabled = enabled,
                        role = Role.Switch,
                        onValueChange = onCheckedChange,
                    ),
            headlineContent = {
                Text(text = title)
            },
            supportingContent = {
                Column {
                    Text(text = description)
                    if (isChannelBlocked) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(Res.string.notification_status_channel_blocked),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            },
            trailingContent = {
                Switch(
                    checked = checked,
                    enabled = enabled,
                    onCheckedChange = null,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
        val channelSettingsDesc = stringResource(Res.string.notification_channel_open_system)
        ZenithTooltip(text = channelSettingsDesc) {
            IconButton(
                onClick = onOpenChannelSettings,
                modifier = Modifier.minimumInteractiveComponentSize().zenithPointerHand(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = channelSettingsDesc,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
