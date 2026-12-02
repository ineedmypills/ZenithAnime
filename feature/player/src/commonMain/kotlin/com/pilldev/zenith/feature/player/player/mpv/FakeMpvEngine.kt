package com.pilldev.zenith.feature.player.player.mpv

import arrow.core.Either
import arrow.core.left
import arrow.core.right

/** In-memory [MpvEngine] for deterministic tests, guarded by [MpvCallGate]. */
internal class FakeMpvEngine : MpvEngine {
    private val callGate = MpvCallGate()

    val options = mutableMapOf<String, String>()
    val properties = mutableMapOf<String, String>()
    val commands = mutableListOf<List<String>>()
    val observed = mutableMapOf<String, MpvFormat>()
    private var listener: MpvEventListener? = null
    var released: Boolean = false
        private set
    var simulatedCommandError: MpvError? = null
    var simulatedPropertyError: MpvError? = null

    override fun setOption(
        name: String,
        value: String,
    ): Either<MpvError, Unit> =
        callGate.withCall(onClosed = { MpvError.EngineClosed.left() }) {
            options[name] = value
            Unit.right()
        }

    override fun setProperty(
        name: String,
        value: String,
    ): Either<MpvError, Unit> =
        callGate.withCall(onClosed = { MpvError.EngineClosed.left() }) {
            simulatedPropertyError?.let { return@withCall it.left() }
            properties[name] = value
            Unit.right()
        }

    override fun getProperty(name: String): Either<MpvError, String> =
        callGate.withCall(onClosed = { MpvError.EngineClosed.left() }) {
            val value = properties[name]
            if (value != null) {
                value.right()
            } else {
                MpvError.fromCode(MpvError.CODE_PROPERTY_UNAVAILABLE, "get-property", "Property '$name' unavailable").left()
            }
        }

    override fun command(vararg args: String): Either<MpvError, Unit> =
        callGate.withCall(onClosed = { MpvError.EngineClosed.left() }) {
            simulatedCommandError?.let { return@withCall it.left() }
            commands += args.toList()
            Unit.right()
        }

    override fun observe(
        name: String,
        format: MpvFormat,
    ): Either<MpvError, Unit> =
        callGate.withCall(onClosed = { MpvError.EngineClosed.left() }) {
            observed[name] = format
            Unit.right()
        }

    override fun setListener(listener: MpvEventListener?) {
        this.listener = listener
    }

    override fun release() {
        if (!callGate.beginClosing()) return
        callGate.closeWhenIdle {
            released = true
        }
    }

    fun emitEvent(event: MpvEvent) {
        listener?.onEvent(event)
    }

    fun emit(
        name: String,
        value: Any?,
    ) {
        listener?.onEvent(MpvEvent.PropertyChange(name, value))
    }

    fun emitStartFile() {
        listener?.onEvent(MpvEvent.StartFile)
    }

    fun emitFileLoaded() {
        listener?.onEvent(MpvEvent.FileLoaded)
    }

    fun emitEndFile(
        reason: MpvEndFileReason,
        error: MpvError? = null,
    ) {
        listener?.onEvent(MpvEvent.EndFile(reason, error))
    }

    fun emitLog(
        prefix: String,
        level: MpvLogLevel,
        text: String,
    ) {
        listener?.onEvent(MpvEvent.LogMessage(MpvLogEntry(prefix, level, text)))
    }
}
