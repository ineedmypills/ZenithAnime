package com.pilldev.zenith.ui.format

import kotlin.test.Test
import kotlin.test.assertEquals

class TimeFormattersTest {
    @Test
    fun testFormatPlayerTimeZeroAndNegative() {
        assertEquals("00:00", formatPlayerTime(0L))
        assertEquals("00:00", formatPlayerTime(-5000L))
    }

    @Test
    fun testFormatPlayerTimeMinutesAndSeconds() {
        assertEquals("00:05", formatPlayerTime(5_000L))
        assertEquals("01:23", formatPlayerTime(83_000L))
        assertEquals("59:59", formatPlayerTime(3_599_000L))
    }

    @Test
    fun testFormatPlayerTimeHours() {
        assertEquals("1:00:00", formatPlayerTime(3_600_000L))
        assertEquals("2:15:30", formatPlayerTime(8_130_000L))
        assertEquals("10:05:01", formatPlayerTime(36_301_000L))
    }
}
