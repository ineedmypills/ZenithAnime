package com.pilldev.zenith.feature.player.player
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import co.touchlab.kermit.Logger

public object VulkanShaderCapabilities {
    private const val TAG = "VulkanShaderCapabilities"

    /**
     * Checks if the device supports Vulkan 1.3+ for MPV rendering.
     *
     * Requirements:
     * - Android 13 (API 33) minimum
     * - Vulkan 1.3 (0x00403000) hardware version
     * - OpenGL ES 3.1 or higher
     */
    public fun isVulkanSupported(context: Context): Boolean {
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                Logger.withTag(TAG).d { "Vulkan not supported: Android version ${Build.VERSION.SDK_INT} < 33 (Tiramisu)" }
                return false
            }

            val packageManager = context.packageManager
            val configInfo =
                packageManager.systemAvailableFeatures
                    .firstOrNull { it.name == null }

            val glesVersion = configInfo?.reqGlEsVersion ?: 0
            val glesMajor = glesVersion shr 16
            val glesMinor = glesVersion and 0xFFFF

            Logger.withTag(TAG).d { "Device OpenGL ES version: $glesMajor.$glesMinor (raw: 0x${glesVersion.toString(16)})" }

            if (glesVersion < 0x00030001) {
                Logger.withTag(TAG).d { "Vulkan not supported: OpenGL ES $glesMajor.$glesMinor < 3.1" }
                return false
            }

            if (packageManager.hasSystemFeature(
                    PackageManager.FEATURE_VULKAN_HARDWARE_VERSION,
                    0x00403000, // Vulkan 1.3
                )
            ) {
                Logger.withTag(TAG).d { "Vulkan 1.3 supported ✓" }
                return true
            }

            Logger.withTag(TAG).d { "Vulkan not supported: Vulkan 1.3 not available" }
            return false
        } catch (e: Exception) {
            Logger.withTag(TAG).e(e) { "Error checking Vulkan support" }
            return false
        }
    }
}
