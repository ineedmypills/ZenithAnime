package com.pilldev.zenith.ui.compatibility

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalWindowInfo
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.DeviceCapabilities
import com.pilldev.zenith.ui.components.DesktopVulkanCapabilities
import com.pilldev.zenith.ui.theme.DesktopAccentColorProber
import java.io.File

@OptIn(ExperimentalComposeUiApi::class)
@Composable
public actual fun rememberPlatformDeviceCapabilities(
    isPowerSaveMode: Boolean,
    isOffline: Boolean,
    isOfflineModeUserEnabled: Boolean,
    isMeteredNetwork: Boolean,
    hasMpvEngine: Boolean,
    hasVapourSynth: Boolean,
    vapourSynthMissingDetail: String?,
    notificationsGranted: Boolean,
    blockedNotificationChannels: Set<String>,
    thermalHeadroomScore: Float,
    isInPipMode: Boolean,
): DeviceCapabilities {
    val windowInfo = LocalWindowInfo.current
    val vulkanProbe = remember { DesktopVulkanCapabilities.probe() }
    val accentProbe = remember { DesktopAccentColorProber.probe() }
    val diskBytes = remember {
        runCatching { File(System.getProperty("user.home").orEmpty().ifBlank { "." }).usableSpace }
            .getOrDefault(10L * 1024L * 1024L * 1024L)
    }

    val widthDp = windowInfo.containerSize.width.takeIf { it > 0 } ?: 1280
    val heightDp = windowInfo.containerSize.height.takeIf { it > 0 } ?: 800

    return remember(
        vulkanProbe,
        accentProbe,
        diskBytes,
        isPowerSaveMode,
        isOffline,
        isOfflineModeUserEnabled,
        isMeteredNetwork,
        hasMpvEngine,
        hasVapourSynth,
        vapourSynthMissingDetail,
        thermalHeadroomScore,
        isInPipMode,
        widthDp,
        heightDp,
    ) {
        DeviceCapabilities(
            platform = AppPlatform.Desktop,
            osSdkInt = 0,
            isPowerSaveMode = isPowerSaveMode,
            isOffline = isOffline,
            isOfflineModeUserEnabled = isOfflineModeUserEnabled,
            isMeteredNetwork = isMeteredNetwork,
            isLowRamDevice = false,
            hasTouchscreen = false,
            hasVibrator = false,
            supportsPip = false,
            supportsLauncherIconSwitch = false,
            supportsSystemDynamicColor = accentProbe.isSupported,
            supportsWindowBlur = true,
            hasMpvEngine = hasMpvEngine,
            hasVulkanHardware = vulkanProbe.hasVulkanHardware,
            vulkanSoftwareRenderer = vulkanProbe.isSoftwareRenderer,
            hasVapourSynth = hasVapourSynth,
            vapourSynthMissingDetail = vapourSynthMissingDetail,
            notificationsGranted = true,
            blockedNotificationChannels = emptySet(),
            availableDiskBytes = diskBytes,
            thermalHeadroomScore = thermalHeadroomScore,
            windowWidthDp = widthDp,
            windowHeightDp = heightDp,
            isInPipMode = isInPipMode,
        )
    }
}
