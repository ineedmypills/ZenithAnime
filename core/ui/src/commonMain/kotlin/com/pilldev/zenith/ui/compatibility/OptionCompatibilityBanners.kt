package com.pilldev.zenith.ui.compatibility

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.OptionAdvisory
import com.pilldev.zenith.domain.model.OptionAvailability
import com.pilldev.zenith.domain.model.OptionBlockReason
import com.pilldev.zenith.domain.model.OptionResolution
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.compat_action_disable_offline
import zenith.core.ui.generated.resources.compat_action_enable_dark_theme
import zenith.core.ui.generated.resources.compat_action_enable_gestures
import zenith.core.ui.generated.resources.compat_action_grant_permission
import zenith.core.ui.generated.resources.compat_action_open_memory
import zenith.core.ui.generated.resources.compat_action_open_notification_settings
import zenith.core.ui.generated.resources.compat_action_open_providers
import zenith.core.ui.generated.resources.compat_action_reduce_subtitles
import zenith.core.ui.generated.resources.compat_action_switch_api_mode
import zenith.core.ui.generated.resources.compat_action_switch_hwdec_copy
import zenith.core.ui.generated.resources.compat_action_switch_renderer_gpu
import zenith.core.ui.generated.resources.compat_action_switch_smart_skip
import zenith.core.ui.generated.resources.compat_reason_desktop_accent_unavailable
import zenith.core.ui.generated.resources.compat_reason_direct_hwdec
import zenith.core.ui.generated.resources.compat_reason_fixed_skip_mode
import zenith.core.ui.generated.resources.compat_reason_gpu_next_sharpness
import zenith.core.ui.generated.resources.compat_reason_low_disk_space
import zenith.core.ui.generated.resources.compat_reason_low_ram
import zenith.core.ui.generated.resources.compat_reason_metered_network
import zenith.core.ui.generated.resources.compat_reason_missing_skip_timings
import zenith.core.ui.generated.resources.compat_reason_missing_streaming
import zenith.core.ui.generated.resources.compat_reason_missing_torrent
import zenith.core.ui.generated.resources.compat_reason_mpv_missing
import zenith.core.ui.generated.resources.compat_reason_narrow_viewport
import zenith.core.ui.generated.resources.compat_reason_no_swipe_gestures
import zenith.core.ui.generated.resources.compat_reason_notification_channel_blocked
import zenith.core.ui.generated.resources.compat_reason_notification_permission
import zenith.core.ui.generated.resources.compat_reason_offline
import zenith.core.ui.generated.resources.compat_reason_oversized_subtitles
import zenith.core.ui.generated.resources.compat_reason_power_save
import zenith.core.ui.generated.resources.compat_reason_provider_policy_unsupported
import zenith.core.ui.generated.resources.compat_reason_requires_android_api
import zenith.core.ui.generated.resources.compat_reason_requires_dark_theme
import zenith.core.ui.generated.resources.compat_reason_thermal_throttling
import zenith.core.ui.generated.resources.compat_reason_vapoursynth_missing
import zenith.core.ui.generated.resources.compat_reason_vapoursynth_missing_generic
import zenith.core.ui.generated.resources.compat_reason_vulkan_missing
import zenith.core.ui.generated.resources.compat_reason_vulkan_software

/**
 * Formats a localized explanation string for a compatibility block or advisory reason.
 */
@Composable
public fun formatOptionBlockReason(reason: OptionBlockReason): String =
    when (reason) {
        is OptionBlockReason.RequiresAndroidApi ->
            stringResource(Res.string.compat_reason_requires_android_api, reason.minSdk)
        OptionBlockReason.DesktopAccentUnavailable ->
            stringResource(Res.string.compat_reason_desktop_accent_unavailable)
        OptionBlockReason.RequiresDarkTheme ->
            stringResource(Res.string.compat_reason_requires_dark_theme)
        OptionBlockReason.PowerSaveModeActive ->
            stringResource(Res.string.compat_reason_power_save)
        OptionBlockReason.MpvEngineMissing ->
            stringResource(Res.string.compat_reason_mpv_missing)
        OptionBlockReason.DirectHwdecActive ->
            stringResource(Res.string.compat_reason_direct_hwdec)
        OptionBlockReason.GpuNextRendererActive ->
            stringResource(Res.string.compat_reason_gpu_next_sharpness)
        OptionBlockReason.VulkanHardwareMissing ->
            stringResource(Res.string.compat_reason_vulkan_missing)
        OptionBlockReason.VulkanSoftwareOnly ->
            stringResource(Res.string.compat_reason_vulkan_software)
        is OptionBlockReason.VapourSynthMissing -> {
            val detail = reason.detail
            if (!detail.isNullOrBlank()) {
                stringResource(Res.string.compat_reason_vapoursynth_missing, detail)
            } else {
                stringResource(Res.string.compat_reason_vapoursynth_missing_generic)
            }
        }
        OptionBlockReason.MissingSkipTimingsProvider ->
            stringResource(Res.string.compat_reason_missing_skip_timings)
        OptionBlockReason.FixedSkipModeActive ->
            stringResource(Res.string.compat_reason_fixed_skip_mode)
        OptionBlockReason.NoSwipeGesturesEnabled ->
            stringResource(Res.string.compat_reason_no_swipe_gestures)
        OptionBlockReason.OfflineActive ->
            stringResource(Res.string.compat_reason_offline)
        OptionBlockReason.NotificationPermissionDenied ->
            stringResource(Res.string.compat_reason_notification_permission)
        is OptionBlockReason.NotificationChannelBlocked ->
            stringResource(Res.string.compat_reason_notification_channel_blocked)
        OptionBlockReason.MissingStreamingProvider ->
            stringResource(Res.string.compat_reason_missing_streaming)
        OptionBlockReason.MissingTorrentProvider ->
            stringResource(Res.string.compat_reason_missing_torrent)
        OptionBlockReason.LowDiskSpace ->
            stringResource(Res.string.compat_reason_low_disk_space)
        OptionBlockReason.ThermalThrottling ->
            stringResource(Res.string.compat_reason_thermal_throttling)
        OptionBlockReason.LowRamDevice ->
            stringResource(Res.string.compat_reason_low_ram)
        OptionBlockReason.MeteredNetwork ->
            stringResource(Res.string.compat_reason_metered_network)
        OptionBlockReason.NarrowViewportOrPip ->
            stringResource(Res.string.compat_reason_narrow_viewport)
        OptionBlockReason.OversizedSubtitlesOnNarrowScreen ->
            stringResource(Res.string.compat_reason_oversized_subtitles)
        is OptionBlockReason.ProviderPolicyUnsupported ->
            reason.customMessage?.takeIf { it.isNotBlank() }
                ?: stringResource(Res.string.compat_reason_provider_policy_unsupported)
    }

/**
 * Formats a localized action button label for an [OptionResolution].
 */
@Composable
public fun formatOptionResolutionLabel(resolution: OptionResolution): String =
    when (resolution) {
        OptionResolution.EnableDarkTheme -> stringResource(Res.string.compat_action_enable_dark_theme)
        OptionResolution.SwitchHwdecCopy -> stringResource(Res.string.compat_action_switch_hwdec_copy)
        OptionResolution.SwitchRendererGpu -> stringResource(Res.string.compat_action_switch_renderer_gpu)
        OptionResolution.OpenProvidersCatalog -> stringResource(Res.string.compat_action_open_providers)
        OptionResolution.SwitchSkipModeSmart -> stringResource(Res.string.compat_action_switch_smart_skip)
        OptionResolution.EnableAnySwipeGesture -> stringResource(Res.string.compat_action_enable_gestures)
        OptionResolution.DisableOfflineMode -> stringResource(Res.string.compat_action_disable_offline)
        OptionResolution.RequestNotificationPermission -> stringResource(Res.string.compat_action_grant_permission)
        OptionResolution.OpenSystemNotificationSettings -> stringResource(Res.string.compat_action_open_notification_settings)
        OptionResolution.OpenMemoryManagement -> stringResource(Res.string.compat_action_open_memory)
        OptionResolution.ReduceSubtitleScale -> stringResource(Res.string.compat_action_reduce_subtitles)
        is OptionResolution.SwitchProviderApiMode -> stringResource(Res.string.compat_action_switch_api_mode)
    }

/**
 * Inline full-contrast explanation and optional one-click fix rendered outside disabled alpha containers.
 */
@Composable
public fun OptionBlockNotice(
    availability: OptionAvailability.Blocked,
    onResolve: ((OptionResolution) -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    val containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val contentColor = MaterialTheme.colorScheme.onSurface
    val resolution = availability.resolution

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        color = containerColor,
        contentColor = contentColor,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatOptionBlockReason(availability.reason),
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor,
                )
            }
            if (resolution != null && onResolve != null) {
                FilledTonalButton(
                    onClick = { onResolve(resolution) },
                    modifier = if (testTag != null) Modifier.testTag("${testTag}_action") else Modifier,
                ) {
                    Text(text = formatOptionResolutionLabel(resolution))
                }
            }
        }
    }
}

/**
 * Deduplicated banner for a group of options sharing the same block reason.
 */
@Composable
public fun GroupBlockBanner(
    availability: OptionAvailability.Blocked,
    platform: AppPlatform = LocalDeviceCapabilities.current.platform,
    onResolve: ((OptionResolution) -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OptionBlockNotice(
            availability = availability,
            onResolve = onResolve,
            testTag = testTag,
        )
        if (platform == AppPlatform.AndroidTV && availability.resolution == null) {
            Box(
                modifier = Modifier
                    .size(1.dp)
                    .focusable(),
            )
        }
    }
}

/**
 * Tier 2 non-blocking advisory banner for resource, thermal, network, or viewport constraints.
 */
@Composable
public fun OptionAdvisoryBanner(
    advisories: List<OptionAdvisory>,
    onResolve: ((OptionResolution) -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    if (advisories.isEmpty()) return
    val primary = advisories.first()
    val containerColor = MaterialTheme.colorScheme.secondaryContainer
    val contentColor = MaterialTheme.colorScheme.onSecondaryContainer

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        color = containerColor,
        contentColor = contentColor,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            advisories.forEach { advisory ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatOptionBlockReason(advisory.reason),
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor,
                    )
                }
            }
            val resolution = primary.resolution
            if (resolution != null && onResolve != null) {
                FilledTonalButton(
                    onClick = { onResolve(resolution) },
                    modifier = if (testTag != null) Modifier.testTag("${testTag}_action") else Modifier,
                ) {
                    Text(text = formatOptionResolutionLabel(resolution))
                }
            }
        }
    }
}
