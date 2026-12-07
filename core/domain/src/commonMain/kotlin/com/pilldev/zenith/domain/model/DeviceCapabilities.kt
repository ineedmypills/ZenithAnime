package com.pilldev.zenith.domain.model

import kotlinx.serialization.Serializable

/**
 * Snapshot of hardware, OS, and runtime capabilities for the active device.
 */
@Serializable
public data class DeviceCapabilities(
    val platform: AppPlatform = AppPlatform.Android,
    val osSdkInt: Int = 34,
    val isPowerSaveMode: Boolean = false,
    val isOffline: Boolean = false,
    val isOfflineModeUserEnabled: Boolean = false,
    val isMeteredNetwork: Boolean = false,
    val isLowRamDevice: Boolean = false,
    val hasTouchscreen: Boolean = true,
    val hasVibrator: Boolean = true,
    val supportsPip: Boolean = true,
    val supportsLauncherIconSwitch: Boolean = true,
    val supportsSystemDynamicColor: Boolean = true,
    val supportsWindowBlur: Boolean = true,
    val hasMpvEngine: Boolean = true,
    val hasVulkanHardware: Boolean = true,
    val vulkanSoftwareRenderer: Boolean = false,
    val hasVapourSynth: Boolean = false,
    val vapourSynthMissingDetail: String? = null,
    val notificationsGranted: Boolean = true,
    val blockedNotificationChannels: Set<String> = emptySet(),
    val availableDiskBytes: Long = 2L * 1024L * 1024L * 1024L,
    val thermalHeadroomScore: Float = 0f,
    val windowWidthDp: Int = 412,
    val windowHeightDp: Int = 915,
    val isInPipMode: Boolean = false,
) {
    public val isNarrowPortraitOrPip: Boolean
        get() = isInPipMode || (windowWidthDp < windowHeightDp && windowWidthDp < 420)

    public val isLowDiskSpace: Boolean
        get() = availableDiskBytes in 0L until LOW_DISK_THRESHOLD_BYTES

    public val isThermalThrottled: Boolean
        get() = thermalHeadroomScore > THERMAL_ADVISORY_THRESHOLD

    public companion object {
        public const val LOW_DISK_THRESHOLD_BYTES: Long = 500L * 1024L * 1024L
        public const val THERMAL_ADVISORY_THRESHOLD: Float = 0.80f

        public fun defaultAndroidPhone(sdkInt: Int = 34): DeviceCapabilities =
            DeviceCapabilities(
                platform = AppPlatform.Android,
                osSdkInt = sdkInt,
                supportsSystemDynamicColor = sdkInt >= 31,
                supportsWindowBlur = sdkInt >= 31,
                hasVapourSynth = false,
            )

        public fun defaultAndroidTv(sdkInt: Int = 34): DeviceCapabilities =
            DeviceCapabilities(
                platform = AppPlatform.AndroidTV,
                osSdkInt = sdkInt,
                hasTouchscreen = false,
                hasVibrator = false,
                supportsPip = false,
                supportsLauncherIconSwitch = false,
                supportsSystemDynamicColor = sdkInt >= 31,
                supportsWindowBlur = sdkInt >= 31,
                hasVapourSynth = false,
                windowWidthDp = 960,
                windowHeightDp = 540,
            )

        public fun defaultDesktop(
            hasMpvEngine: Boolean = true,
            hasVulkanHardware: Boolean = true,
            hasVapourSynth: Boolean = true,
            supportsSystemDynamicColor: Boolean = true,
        ): DeviceCapabilities =
            DeviceCapabilities(
                platform = AppPlatform.Desktop,
                osSdkInt = 0,
                hasTouchscreen = false,
                hasVibrator = false,
                supportsPip = false,
                supportsLauncherIconSwitch = false,
                supportsSystemDynamicColor = supportsSystemDynamicColor,
                supportsWindowBlur = true,
                hasMpvEngine = hasMpvEngine,
                hasVulkanHardware = hasVulkanHardware,
                hasVapourSynth = hasVapourSynth,
                windowWidthDp = 1280,
                windowHeightDp = 800,
            )
    }
}
