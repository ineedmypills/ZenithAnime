package com.pilldev.zenith.desktop.control

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject

public data class ControlLogEntry(
    val timestampMs: Long,
    val severity: Severity,
    val tag: String,
    val message: String,
    val throwable: String?,
)

/**
 * Thread-safe ring buffer capturing Kermit logs for the Zenith Control Protocol.
 */
public class ControlLogBuffer(
    private val maxCapacity: Int = 1000,
) : LogWriter() {
    private val lock = Any()
    private val entries = ArrayDeque<ControlLogEntry>(maxCapacity)

    override fun log(
        severity: Severity,
        message: String,
        tag: String,
        throwable: Throwable?
    ) {
        val entry = ControlLogEntry(
            timestampMs = System.currentTimeMillis(),
            severity = severity,
            tag = tag,
            message = message,
            throwable = throwable?.stackTraceToString(),
        )
        synchronized(lock) {
            if (entries.size >= maxCapacity) {
                entries.removeFirst()
            }
            entries.addLast(entry)
        }
    }

    public fun query(
        tag: String? = null,
        minSeverityName: String? = null,
        limit: Int = 100,
        sinceMs: Long = 0L,
    ): JsonArray {
        val minSeverity = minSeverityName?.let { parseSeverity(it) }
        val snapshot: List<ControlLogEntry> = synchronized(lock) {
            entries
                .filter { entry ->
                    (sinceMs <= 0 || entry.timestampMs >= sinceMs) &&
                        (tag == null || entry.tag.equals(tag, ignoreCase = true)) &&
                        (minSeverity == null || entry.severity.ordinal >= minSeverity.ordinal)
                }.takeLast(limit.coerceIn(1, 1000))
        }

        return buildJsonArray {
            for (entry in snapshot) {
                add(
                    buildJsonObject {
                        put("timestampMs", JsonPrimitive(entry.timestampMs))
                        put("severity", JsonPrimitive(entry.severity.name))
                        put("tag", JsonPrimitive(entry.tag))
                        put("message", JsonPrimitive(entry.message))
                        if (entry.throwable != null) {
                            put("throwable", JsonPrimitive(entry.throwable))
                        }
                    }
                )
            }
        }
    }

    public fun clear() {
        synchronized(lock) {
            entries.clear()
        }
    }

    private fun parseSeverity(name: String): Severity? =
        when (name.uppercase()) {
            "VERBOSE" -> Severity.Verbose
            "DEBUG" -> Severity.Debug
            "INFO" -> Severity.Info
            "WARN", "WARNING" -> Severity.Warn
            "ERROR" -> Severity.Error
            "ASSERT" -> Severity.Assert
            else -> null
        }
}
