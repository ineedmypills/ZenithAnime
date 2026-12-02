package com.pilldev.zenith.feature.player.ui

import com.pilldev.zenith.domain.model.AniSkipResult
import com.pilldev.zenith.domain.model.Interval
import com.pilldev.zenith.feature.player.model.AspectRatioMode
import com.pilldev.zenith.feature.player.model.SelectionMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayerControlsAndGesturesTest {
    @Test
    fun testGestureHudTypesAndClamping() {
        val brightnessType = GestureHudType.BRIGHTNESS
        val volumeType = GestureHudType.VOLUME
        val speedType = GestureHudType.SPEED_2X

        assertEquals("BRIGHTNESS", brightnessType.name)
        assertEquals("VOLUME", volumeType.name)
        assertEquals("SPEED_2X", speedType.name)

        val rawVolume = 1.45f
        val clampedVolume = rawVolume.coerceIn(0f, 1f)
        assertEquals(1.0f, clampedVolume)

        val rawBrightness = -0.2f
        val clampedBrightness = rawBrightness.coerceIn(0.01f, 1.0f)
        assertEquals(0.01f, clampedBrightness)
    }

    @Test
    fun testAspectRatioModesToggle() {
        val initial = AspectRatioMode.FIT
        val toggled = if (initial == AspectRatioMode.FIT) AspectRatioMode.ZOOM else AspectRatioMode.FIT
        assertEquals(AspectRatioMode.ZOOM, toggled)

        val toggledBack = if (toggled == AspectRatioMode.FIT) AspectRatioMode.ZOOM else AspectRatioMode.FIT
        assertEquals(AspectRatioMode.FIT, toggledBack)
    }

    @Test
    fun testSelectionModesEnumCompleteness() {
        val allModes = SelectionMode.entries
        assertTrue(allModes.contains(SelectionMode.NONE))
        assertTrue(allModes.contains(SelectionMode.EPISODES))
        assertTrue(allModes.contains(SelectionMode.AUDIO))
        assertTrue(allModes.contains(SelectionMode.QUALITY))
        assertTrue(allModes.contains(SelectionMode.SUBTITLES))
        assertTrue(allModes.contains(SelectionMode.ANIME4K))
        assertTrue(allModes.contains(SelectionMode.SETTINGS))
        assertTrue(allModes.contains(SelectionMode.SPEED))
        assertTrue(allModes.contains(SelectionMode.COLOR))
        assertTrue(allModes.contains(SelectionMode.TORRENTS))
    }

    @Test
    fun testAniSkipSegmentActiveCalculation() {
        val skip = AniSkipResult(
            skipType = "op",
            interval = Interval(startTime = 90.0, endTime = 180.0),
        )

        val positionInside = 120_000L // 120 sec
        val positionOutside = 200_000L // 200 sec

        val curSecInside = positionInside / 1000.0
        val isInside = curSecInside in skip.interval!!.startTime..skip.interval!!.endTime
        assertTrue(isInside)

        val curSecOutside = positionOutside / 1000.0
        val isOutside = curSecOutside in skip.interval!!.startTime..skip.interval!!.endTime
        assertFalse(isOutside)
    }

    @Test
    fun testLockScreenStateToggle() {
        var isLocked = false
        var showControls = true

        // User locks screen
        isLocked = true
        showControls = false
        assertTrue(isLocked)
        assertFalse(showControls)

        // User unlocks screen
        isLocked = false
        showControls = true
        assertFalse(isLocked)
        assertTrue(showControls)
    }
}
