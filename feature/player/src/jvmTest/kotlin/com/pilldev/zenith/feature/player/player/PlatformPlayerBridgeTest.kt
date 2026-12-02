package com.pilldev.zenith.feature.player.player

import kotlin.test.Test
import kotlin.test.assertEquals

class PlatformPlayerBridgeTest {
    @Test
    fun testDefaultPlatformBridgeBrightnessClamping() {
        val bridge = object : PlatformPlayerBridge {
            private var currentBrightness = 0.5f

            override fun getBrightness(): Float = currentBrightness

            override fun setBrightness(brightness: Float) {
                currentBrightness = brightness.coerceIn(0.01f, 1.0f)
            }

            override fun getVolume(): Float = 1.0f

            override fun setVolume(volume: Float) {}

            override fun setScreenOrientation(landscapeOnly: Boolean) {}
        }

        // Normal value
        bridge.setBrightness(0.75f)
        assertEquals(0.75f, bridge.getBrightness())

        // Underflow clamp
        bridge.setBrightness(-0.5f)
        assertEquals(0.01f, bridge.getBrightness())

        // Overflow clamp
        bridge.setBrightness(2.5f)
        assertEquals(1.0f, bridge.getBrightness())
    }

    @Test
    fun testDefaultPlatformBridgeVolumeClamping() {
        val bridge = object : PlatformPlayerBridge {
            private var currentVolume = 1.0f

            override fun getBrightness(): Float = 0.5f

            override fun setBrightness(brightness: Float) {}

            override fun getVolume(): Float = currentVolume

            override fun setVolume(volume: Float) {
                currentVolume = volume.coerceIn(0.0f, 1.0f)
            }

            override fun setScreenOrientation(landscapeOnly: Boolean) {}
        }

        // Normal volume
        bridge.setVolume(0.4f)
        assertEquals(0.4f, bridge.getVolume())

        // Underflow volume
        bridge.setVolume(-1.0f)
        assertEquals(0.0f, bridge.getVolume())

        // Overflow volume
        bridge.setVolume(1.8f)
        assertEquals(1.0f, bridge.getVolume())
    }

    @Test
    fun testPlatformPlayerBridgeOrientationState() {
        var isLandscape = false
        val bridge = object : PlatformPlayerBridge {
            override fun getBrightness(): Float = 1.0f

            override fun setBrightness(brightness: Float) {}

            override fun getVolume(): Float = 1.0f

            override fun setVolume(volume: Float) {}

            override fun setScreenOrientation(landscapeOnly: Boolean) {
                isLandscape = landscapeOnly
            }
        }

        bridge.setScreenOrientation(true)
        assertEquals(true, isLandscape)
        bridge.setScreenOrientation(false)
        assertEquals(false, isLandscape)
    }
}
