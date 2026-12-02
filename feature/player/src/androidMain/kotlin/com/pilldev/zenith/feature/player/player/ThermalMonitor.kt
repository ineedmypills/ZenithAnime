package com.pilldev.zenith.feature.player.player

import android.content.Context
import android.os.Build
import android.os.PowerManager
import co.touchlab.kermit.Logger

public object ThermalMonitor {
    private const val TAG = "ThermalMonitor"
    private const val FORECAST_SECONDS = 10

    /**
     * Returns the device's current thermal headroom as a value in [0f, 1f]+.
     *
     * - 0.0 – device is cool; full quality is safe.
     * - 1.0 – device is at its thermal limit (throttling starts).
     *
     * Falls back to 0.0f (cool) on devices below API 30, or when the API call fails.
     */
    public fun getHeadroom(context: Context): Float {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return 0.0f
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            pm.getThermalHeadroom(FORECAST_SECONDS).coerceIn(0f, 2f)
        } catch (e: Exception) {
            Logger.withTag(TAG).w { "Thermal headroom unavailable: ${e.message}" }
            0.0f
        }
    }

    /**
     * Returns true when the device's thermal state is severe enough that
     * Anime4K should be reduced or disabled to avoid worsening throttling.
     *
     * We trigger throttling when headroom > 0.80f (near thermal limit).
     */
    public fun shouldThrottleAnime4K(headroom: Float): Boolean = headroom > 0.80f
}
