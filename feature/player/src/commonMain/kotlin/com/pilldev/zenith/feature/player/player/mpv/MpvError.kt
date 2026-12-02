package com.pilldev.zenith.feature.player.player.mpv

/** Typed error returned by [MpvEngine] operations and playback failures. */
public data class MpvError(
    val code: Int,
    val message: String,
    val operation: String = "",
) {
    public companion object {
        public const val CODE_ENGINE_CLOSED: Int = -1001
        public const val CODE_PROPERTY_UNAVAILABLE: Int = -10

        public val EngineClosed: MpvError =
            MpvError(
                code = CODE_ENGINE_CLOSED,
                message = "MPV engine is closed",
                operation = "call",
            )

        public fun fromCode(
            code: Int,
            operation: String,
            detail: String? = null,
        ): MpvError =
            MpvError(
                code = code,
                message = detail?.takeIf { it.isNotBlank() } ?: "MPV $operation failed ($code)",
                operation = operation,
            )
    }
}
