package com.pilldev.zenith.ui.components

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
public actual fun rememberVulkanSupported(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@remember false
            val pm = context.packageManager
            val configInfo = pm.systemAvailableFeatures.firstOrNull { it.name == null }
            val glesVersion = configInfo?.reqGlEsVersion ?: 0
            if (glesVersion < 0x00030001) return@remember false
            pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION, 0x00403000)
        } catch (_: Exception) {
            false
        }
    }
}
