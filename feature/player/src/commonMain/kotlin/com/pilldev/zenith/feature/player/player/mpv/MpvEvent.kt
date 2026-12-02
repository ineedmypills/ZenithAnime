package com.pilldev.zenith.feature.player.player.mpv

/** Reason why libmpv finished playing the current file (`mpv_end_file_reason`). */
public enum class MpvEndFileReason {
    EOF,
    STOP,
    QUIT,
    ERROR,
    REDIRECT,
    UNKNOWN,
    ;

    public companion object {
        public fun fromCode(code: Int): MpvEndFileReason =
            when (code) {
                0 -> EOF
                2 -> STOP
                3 -> QUIT
                4 -> ERROR
                5 -> REDIRECT
                else -> UNKNOWN
            }

        public fun fromName(name: String?): MpvEndFileReason =
            when (name?.lowercase()) {
                "eof" -> EOF
                "stop" -> STOP
                "quit" -> QUIT
                "error" -> ERROR
                "redirect" -> REDIRECT
                else -> UNKNOWN
            }
    }
}

/** Severity level of a libmpv log message (`mpv_log_level`). */
public enum class MpvLogLevel {
    FATAL,
    ERROR,
    WARN,
    INFO,
    VERBOSE,
    DEBUG,
    TRACE,
    ;

    public companion object {
        public fun fromMpvLevel(level: Int): MpvLogLevel =
            when {
                level <= 10 -> FATAL
                level <= 20 -> ERROR
                level <= 30 -> WARN
                level <= 40 -> INFO
                level <= 50 -> VERBOSE
                level <= 60 -> DEBUG
                else -> TRACE
            }

        public fun fromName(level: String?): MpvLogLevel =
            when (level?.trim()?.lowercase()) {
                "fatal" -> FATAL
                "error" -> ERROR
                "warn" -> WARN
                "info" -> INFO
                "v", "verbose" -> VERBOSE
                "debug" -> DEBUG
                "trace" -> TRACE
                else -> INFO
            }
    }
}

/** Structured diagnostic message emitted by libmpv. */
public data class MpvLogEntry(
    val prefix: String,
    val level: MpvLogLevel,
    val text: String,
)

/** Typed event stream emitted by an [MpvEngine] implementation. */
internal sealed interface MpvEvent {
    data object StartFile : MpvEvent

    data object FileLoaded : MpvEvent

    data class EndFile(
        val reason: MpvEndFileReason,
        val error: MpvError? = null,
    ) : MpvEvent

    data class PropertyChange(
        val name: String,
        val value: Any?,
    ) : MpvEvent

    data class LogMessage(
        val entry: MpvLogEntry,
    ) : MpvEvent

    data object Shutdown : MpvEvent
}
