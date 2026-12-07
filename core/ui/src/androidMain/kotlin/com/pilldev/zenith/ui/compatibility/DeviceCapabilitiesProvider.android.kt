package com.pilldev.zenith.ui.compatibility

import android.app.ActivityManager
import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.DeviceCapabilities
import com.pilldev.zenith.ui.components.rememberVulkanSupported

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
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val vulkanSupported = rememberVulkanSupported()

    val staticCaps = remember(context) {
        val pm = context.packageManager
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val isTv =
            uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
                pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        val hasTouch = pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
        val hasVibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.hasVibrator() == true
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.hasVibrator() == true
        }
        val supportsPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            pm.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) &&
            !isTv
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = activityManager?.isLowRamDevice == true
        val diskBytes = runCatching {
            StatFs(Environment.getDataDirectory().path).availableBytes
        }.getOrDefault(2L * 1024L * 1024L * 1024L)

        StaticAndroidCapabilities(
            platform = if (isTv) AppPlatform.AndroidTV else AppPlatform.Android,
            hasTouchscreen = hasTouch,
            hasVibrator = hasVibrator,
            supportsPip = supportsPip,
            isLowRamDevice = isLowRam,
            availableDiskBytes = diskBytes,
        )
    }

    return remember(
        staticCaps,
        vulkanSupported,
        isPowerSaveMode,
        isOffline,
        isOfflineModeUserEnabled,
        isMeteredNetwork,
        hasMpvEngine,
        notificationsGranted,
        blockedNotificationChannels,
        thermalHeadroomScore,
        isInPipMode,
        configuration.screenWidthDp,
        configuration.screenHeightDp,
    ) {
        DeviceCapabilities(
            platform = staticCaps.platform,
            osSdkInt = Build.VERSION.SDK_INT,
            isPowerSaveMode = isPowerSaveMode,
            isOffline = isOffline,
            isOfflineModeUserEnabled = isOfflineModeUserEnabled,
            isMeteredNetwork = isMeteredNetwork,
            isLowRamDevice = staticCaps.isLowRamDevice,
            hasTouchscreen = staticCaps.hasTouchscreen,
            hasVibrator = staticCaps.hasVibrator,
            supportsPip = staticCaps.supportsPip,
            supportsLauncherIconSwitch = staticCaps.platform != AppPlatform.AndroidTV,
            supportsSystemDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            supportsWindowBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            hasMpvEngine = hasMpvEngine,
            hasVulkanHardware = vulkanSupported,
            vulkanSoftwareRenderer = false,
            hasVapourSynth = false,
            vapourSynthMissingDetail = null,
            notificationsGranted = notificationsGranted,
            blockedNotificationChannels = blockedNotificationChannels,
            availableDiskBytes = staticCaps.availableDiskBytes,
            thermalHeadroomScore = thermalHeadroomScore,
            windowWidthDp = configuration.screenWidthDp,
            windowHeightDp = configuration.screenHeightDp,
            isInPipMode = isInPipMode,
        )
    }
}

private data class StaticAndroidCapabilities(
    val platform: AppPlatform,
    val hasTouchscreen: Boolean,
    val hasVibrator: Boolean,
    val supportsPip: Boolean,
    val isLowRamDevice: Boolean,
    val availableDiskBytes: Long,
)
