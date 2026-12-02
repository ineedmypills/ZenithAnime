package com.pilldev.zenith.data.network

import io.ktor.http.fromHttpToGmtDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RetryAfterParserTest {
    @Test
    fun testParseIntegerSeconds() {
        assertEquals(5000L, RetryAfterParser.parseDelayMs("5"))
        assertEquals(120000L, RetryAfterParser.parseDelayMs("120"))
        assertEquals(0L, RetryAfterParser.parseDelayMs("0"))
        assertEquals(0L, RetryAfterParser.parseDelayMs("-10"))
        assertEquals(3000L, RetryAfterParser.parseDelayMs("  3  "))
    }

    @Test
    fun testParseHttpDateFuture() {
        val dateString = "Wed, 21 Oct 2026 07:28:00 GMT"
        val targetTimestamp = dateString.fromHttpToGmtDate().timestamp
        val nowMs = targetTimestamp - 15000L

        val parsedDelay = RetryAfterParser.parseDelayMs(dateString, nowMs = nowMs)
        assertEquals(15000L, parsedDelay)
    }

    @Test
    fun testParseHttpDatePastReturnsZero() {
        val dateString = "Wed, 21 Oct 2026 07:28:00 GMT"
        val targetTimestamp = dateString.fromHttpToGmtDate().timestamp
        val nowMs = targetTimestamp + 5000L

        val parsedDelay = RetryAfterParser.parseDelayMs(dateString, nowMs = nowMs)
        assertEquals(0L, parsedDelay)
    }

    @Test
    fun testParseNullAndInvalidReturnsNull() {
        assertNull(RetryAfterParser.parseDelayMs(null))
        assertNull(RetryAfterParser.parseDelayMs(""))
        assertNull(RetryAfterParser.parseDelayMs("   "))
        assertNull(RetryAfterParser.parseDelayMs("invalid-date-string"))
        assertNull(RetryAfterParser.parseDelayMs("not a number"))
    }
}
