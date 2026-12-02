package com.pilldev.zenith.feature.player.player.mpv

import co.touchlab.kermit.Logger
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Bounded diagnostic ring buffer for libmpv log messages and playback errors.
 * Forwards WARN/ERROR/FATAL messages to Kermit and retains the latest entries for the diagnostic HUD.
 */
internal class MpvDiagnosticsBuffer(
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
) {
    private val logger = Logger.withTag("mpv")
    private val entries = ArrayDeque<MpvLogEntry>(maxEntries)

    private val _recentLogs = MutableStateFlow<ImmutableList<MpvLogEntry>>(persistentListOf())
    val recentLogs: StateFlow<ImmutableList<MpvLogEntry>> = _recentLogs.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    fun recordLog(entry: MpvLogEntry) {
        val cleanText = entry.text.trim()
        if (cleanText.isEmpty()) return
        val normalized = entry.copy(text = cleanText)
        when (normalized.level) {
            MpvLogLevel.FATAL, MpvLogLevel.ERROR -> logger.e { "[${normalized.prefix}] $cleanText" }
            MpvLogLevel.WARN -> logger.w { "[${normalized.prefix}] $cleanText" }
            MpvLogLevel.INFO -> logger.i { "[${normalized.prefix}] $cleanText" }
            MpvLogLevel.VERBOSE, MpvLogLevel.DEBUG, MpvLogLevel.TRACE -> logger.d { "[${normalized.prefix}] $cleanText" }
        }
        if (entries.size >= maxEntries) {
            entries.removeFirst()
        }
        entries.addLast(normalized)
        _recentLogs.value = entries.toPersistentList()
    }

    fun recordError(message: String) {
        if (message.isBlank()) return
        logger.e { message }
        _lastError.value = message
    }

    fun clearError() {
        _lastError.value = null
    }

    fun clearAll() {
        entries.clear()
        _recentLogs.value = persistentListOf()
        _lastError.value = null
    }

    private companion object {
        const val DEFAULT_MAX_ENTRIES = 30
    }
}
