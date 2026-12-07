package com.pilldev.zenith.ui.compatibility

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import com.pilldev.zenith.domain.model.DeviceCapabilities

/**
 * Provides the active [DeviceCapabilities] snapshot to shared UI composables.
 */
public val LocalDeviceCapabilities: ProvidableCompositionLocal<DeviceCapabilities> =
    compositionLocalOf { DeviceCapabilities() }

/**
 * Probes and remembers the platform [DeviceCapabilities] snapshot for the current composition.
 */
@Composable
public expect fun rememberPlatformDeviceCapabilities(
    isPowerSaveMode: Boolean = false,
    isOffline: Boolean = false,
    isOfflineModeUserEnabled: Boolean = false,
    isMeteredNetwork: Boolean = false,
    hasMpvEngine: Boolean = true,
    hasVapourSynth: Boolean = false,
    vapourSynthMissingDetail: String? = null,
    notificationsGranted: Boolean = true,
    blockedNotificationChannels: Set<String> = emptySet(),
    thermalHeadroomScore: Float = 0f,
    isInPipMode: Boolean = false,
): DeviceCapabilities
