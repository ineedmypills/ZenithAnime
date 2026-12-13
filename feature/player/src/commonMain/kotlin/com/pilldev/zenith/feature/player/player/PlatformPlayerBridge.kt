package com.pilldev.zenith.feature.player.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

public interface PlatformPlayerBridge {
    public fun getBrightness(): Float

    public fun setBrightness(brightness: Float)

    public fun getVolume(): Float

    public fun setVolume(volume: Float)

    public fun setScreenOrientation(landscapeOnly: Boolean)

    public val isPipSupported: Boolean get() = false

    public val isInPipMode: Boolean get() = false

    public fun enterPip(): Boolean = false

    public fun setAutoPipEnabled(enabled: Boolean) {}

    public fun setKeepScreenOn(enabled: Boolean) {}

    public fun setSystemBarsVisible(visible: Boolean) {}
}

public val LocalPlatformPlayerBridge: androidx.compose.runtime.ProvidableCompositionLocal<PlatformPlayerBridge> =
    staticCompositionLocalOf {
        object : PlatformPlayerBridge {
            private var mockBrightness = 0.5f
            private var mockVolume = 1.0f

            override fun getBrightness(): Float = mockBrightness

            override fun setBrightness(brightness: Float) {
                mockBrightness = brightness.coerceIn(0.01f, 1.0f)
            }

            override fun getVolume(): Float = mockVolume

            override fun setVolume(volume: Float) {
                mockVolume = volume.coerceIn(0f, 1f)
            }

            override fun setScreenOrientation(landscapeOnly: Boolean) {}
        }
    }

@Composable
public expect fun rememberPlatformPlayerBridge(player: ZenithPlayer): PlatformPlayerBridge
