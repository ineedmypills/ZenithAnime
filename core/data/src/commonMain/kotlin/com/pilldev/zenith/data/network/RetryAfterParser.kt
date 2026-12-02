package com.pilldev.zenith.data.network

import io.ktor.http.fromHttpToGmtDate
import kotlin.time.Clock

public object RetryAfterParser {
    /**
     * Parses the HTTP `Retry-After` header value into milliseconds.
     * Supports both RFC 7231 formats:
     * 1. Integer seconds (e.g., "120" -> 120000ms)
     * 2. HTTP-date (IMF-fixdate, e.g., "Wed, 21 Oct 2026 07:28:00 GMT" -> delta ms relative to [nowMs])
     *
     * Returns null if the header is null, blank, or cannot be parsed.
     */
    public fun parseDelayMs(
        headerValue: String?,
        nowMs: Long = Clock.System.now().toEpochMilliseconds(),
    ): Long? {
        if (headerValue.isNullOrBlank()) return null
        val trimmed = headerValue.trim()

        // 1. Seconds (non-negative integer)
        val seconds = trimmed.toLongOrNull()
        if (seconds != null) {
            return if (seconds >= 0) seconds * 1000L else 0L
        }

        // 2. HTTP-date
        return runCatching {
            val gmtDate = trimmed.fromHttpToGmtDate()
            (gmtDate.timestamp - nowMs).coerceAtLeast(0L)
        }.getOrNull()
    }
}
