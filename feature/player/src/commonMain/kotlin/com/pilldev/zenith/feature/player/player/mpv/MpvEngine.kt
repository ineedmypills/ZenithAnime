package com.pilldev.zenith.feature.player.player.mpv

import arrow.core.Either

/** `mpv_format` values accepted by `mpv_observe_property`. */
internal enum class MpvFormat(
    val code: Int,
) {
    NONE(0),
    STRING(1),
    FLAG(3),
    INT64(4),
    DOUBLE(5),
}

/**
 * Receives typed libmpv events on a native or engine thread.
 */
internal fun interface MpvEventListener {
    fun onEvent(event: MpvEvent)
}

/** Typed facade over one libmpv handle. Implemented via JNI on Android and JNA on Desktop. */
internal interface MpvEngine {
    fun setOption(
        name: String,
        value: String,
    ): Either<MpvError, Unit>

    fun setProperty(
        name: String,
        value: String,
    ): Either<MpvError, Unit>

    fun getProperty(name: String): Either<MpvError, String>

    fun command(vararg args: String): Either<MpvError, Unit>

    fun observe(
        name: String,
        format: MpvFormat,
    ): Either<MpvError, Unit>

    fun setListener(listener: MpvEventListener?)

    fun release()
}
