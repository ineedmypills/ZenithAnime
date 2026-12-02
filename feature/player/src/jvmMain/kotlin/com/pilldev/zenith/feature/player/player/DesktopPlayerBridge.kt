package com.pilldev.zenith.feature.player.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
public actual fun rememberPlatformPlayerBridge(player: ZenithPlayer): PlatformPlayerBridge =
    remember(player) {
        object : PlatformPlayerBridge {
            private var currentBrightness: Float = 1.0f

            override fun getBrightness(): Float = currentBrightness

            override fun setBrightness(brightness: Float) {
                currentBrightness = brightness.coerceIn(0.1f, 1.0f)
                val mpvBrightness = ((currentBrightness - 0.5f) * 100).toInt()
                player.updateColorSettings(
                    brightness = mpvBrightness,
                    saturation = 0,
                    contrast = 0,
                    gamma = 0,
                    hue = 0,
                    sharpness = 0,
                )
            }

            override fun getVolume(): Float = (player.volume.value / 100f).coerceIn(0f, 1f)

            override fun setVolume(volume: Float) {
                val clamped = (volume.coerceIn(0f, 1f) * 100).toInt()
                player.setVolume(clamped)
            }

            override fun setScreenOrientation(landscapeOnly: Boolean) {}
        }
    }
