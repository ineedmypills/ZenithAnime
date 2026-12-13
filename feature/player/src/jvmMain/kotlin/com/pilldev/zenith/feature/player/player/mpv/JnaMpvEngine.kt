package com.pilldev.zenith.feature.player.player.mpv

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.sun.jna.Pointer
import java.util.concurrent.atomic.AtomicBoolean

internal class JnaMpvEngine(
    private val lib: LibMpv,
    private val handle: Pointer,
) : MpvEngine {
    internal val mpvHandle: Pointer get() = handle
    private val callGate = MpvCallGate()
    private val isRunning = AtomicBoolean(true)

    @Volatile private var eventThread: Thread? = null

    @Volatile private var listener: MpvEventListener? = null

    init {
        eventThread =
            Thread(::runEventLoop, "Zenith-JnaMpvEngine-EventLoop").apply {
                isDaemon = true
                start()
            }
    }

    private fun runEventLoop() {
        while (isRunning.get()) {
            val event = lib.mpvWaitEvent(handle, -1.0) ?: continue
            if (!isRunning.get()) break
            dispatchNativeEvent(event)
        }
    }

    private fun dispatchNativeEvent(event: MpvEventStructure) {
        when (event.eventId) {
            LibMpv.MPV_EVENT_NONE -> Unit
            LibMpv.MPV_EVENT_START_FILE -> listener?.onEvent(MpvEvent.StartFile)
            LibMpv.MPV_EVENT_FILE_LOADED -> listener?.onEvent(MpvEvent.FileLoaded)
            LibMpv.MPV_EVENT_SHUTDOWN -> listener?.onEvent(MpvEvent.Shutdown)
            LibMpv.MPV_EVENT_END_FILE -> handleEndFile(event.data)
            LibMpv.MPV_EVENT_LOG_MESSAGE -> handleLogMessage(event.data)
            LibMpv.MPV_EVENT_PROPERTY_CHANGE -> handlePropertyChange(event.data)
        }
    }

    override fun setOption(
        name: String,
        value: String,
    ): Either<MpvError, Unit> =
        gatedUnitCall("set-option:$name") {
            lib.mpvSetOptionString(handle, name, value)
        }

    override fun setProperty(
        name: String,
        value: String,
    ): Either<MpvError, Unit> =
        gatedUnitCall("set-property:$name") {
            lib.mpvSetPropertyString(handle, name, value)
        }

    override fun getProperty(name: String): Either<MpvError, String> =
        callGate.withCall(onClosed = { MpvError.EngineClosed.left() }) {
            val ptr = lib.mpvGetPropertyString(handle, name)
                ?: return@withCall MpvError
                    .fromCode(
                        MpvError.CODE_PROPERTY_UNAVAILABLE,
                        "get-property:$name",
                        "Property '$name' unavailable",
                    ).left()
            try {
                ptr.getString(0).right()
            } finally {
                lib.mpvFree(ptr)
            }
        }

    override fun command(vararg args: String): Either<MpvError, Unit> =
        gatedUnitCall("command:${args.firstOrNull().orEmpty()}") {
            val nullTerminated = arrayOfNulls<String>(args.size + 1)
            for (i in args.indices) nullTerminated[i] = args[i]
            nullTerminated[args.size] = null
            lib.mpvCommand(handle, nullTerminated)
        }

    override fun observe(
        name: String,
        format: MpvFormat,
    ): Either<MpvError, Unit> {
        val jnaFormat =
            when (format) {
                MpvFormat.NONE -> LibMpv.MPV_FORMAT_NONE
                MpvFormat.STRING -> LibMpv.MPV_FORMAT_STRING
                MpvFormat.FLAG -> LibMpv.MPV_FORMAT_FLAG
                MpvFormat.INT64 -> LibMpv.MPV_FORMAT_INT64
                MpvFormat.DOUBLE -> LibMpv.MPV_FORMAT_DOUBLE
            }
        return gatedUnitCall("observe:$name") {
            lib.mpvObserveProperty(handle, 0, name, jnaFormat)
        }
    }

    override fun setListener(listener: MpvEventListener?) {
        this.listener = listener
    }

    override fun release() {
        if (!callGate.beginClosing()) return
        isRunning.set(false)
        runCatching {
            lib.mpvCommand(handle, arrayOf("stop", null))
            lib.mpvSetPropertyString(handle, "wid", "0")
            lib.mpvSetPropertyString(handle, "vid", "no")
            lib.mpvSetPropertyString(handle, "vo", "null")
        }.let { }
        runCatching { lib.mpvWakeup(handle) }.let { }
        val thread = eventThread
        eventThread = null
        if (thread != null && Thread.currentThread() !== thread) {
            runCatching { thread.join() }.let { }
        }
        callGate.closeWhenIdle(onWaitStep = { Thread.yield() }) {
            runCatching {
                lib.mpvTerminateDestroy(handle)
            }.onFailure {
                runCatching { lib.mpvDestroy(handle) }.let { }
            }
        }
    }

    private inline fun gatedUnitCall(
        operation: String,
        call: () -> Int,
    ): Either<MpvError, Unit> =
        callGate.withCall(onClosed = { MpvError.EngineClosed.left() }) {
            val code = call()
            if (code >= 0) {
                Unit.right()
            } else {
                MpvError.fromCode(code, operation, runCatching { lib.mpvErrorString(code) }.getOrNull()).left()
            }
        }

    private fun handleEndFile(dataPtr: Pointer?) {
        if (dataPtr == null) {
            listener?.onEvent(MpvEvent.EndFile(MpvEndFileReason.UNKNOWN))
            return
        }
        val endFile = MpvEventEndFileStructure(dataPtr)
        val reason = MpvEndFileReason.fromCode(endFile.reason)
        val err =
            if (endFile.error < 0) {
                val detail = runCatching { lib.mpvErrorString(endFile.error) }.getOrNull()
                MpvError.fromCode(endFile.error, "end-file", detail)
            } else {
                null
            }
        listener?.onEvent(MpvEvent.EndFile(reason, err))
    }

    private fun handleLogMessage(dataPtr: Pointer?) {
        if (dataPtr == null) return
        val log = MpvEventLogMessageStructure(dataPtr)
        val prefix = runCatching { log.prefix?.getString(0) }.getOrNull().orEmpty()
        val text = runCatching { log.text?.getString(0) }.getOrNull().orEmpty()
        val level = MpvLogLevel.fromMpvLevel(log.logLevel)
        listener?.onEvent(MpvEvent.LogMessage(MpvLogEntry(prefix, level, text)))
    }

    private fun handlePropertyChange(propPtr: Pointer?) {
        if (propPtr == null) return
        val prop = MpvEventPropertyStructure(propPtr)
        val name = prop.name ?: return
        val dataPtr = prop.data
        val value: Any? =
            when {
                dataPtr == null -> null
                prop.format == LibMpv.MPV_FORMAT_DOUBLE -> dataPtr.getDouble(0)
                prop.format == LibMpv.MPV_FORMAT_FLAG -> dataPtr.getInt(0) != 0
                prop.format == LibMpv.MPV_FORMAT_INT64 -> dataPtr.getLong(0)
                prop.format == LibMpv.MPV_FORMAT_STRING -> runCatching { dataPtr.getPointer(0)?.getString(0) }.getOrNull()
                else -> null
            }
        listener?.onEvent(MpvEvent.PropertyChange(name, value))
    }

    companion object {
        fun create(options: List<Pair<String, String>>): JnaMpvEngine? {
            val lib = LibMpv.INSTANCE ?: return null
            val handle = lib.mpvCreate() ?: return null
            for ((name, value) in options) {
                lib.mpvSetOptionString(handle, name, value)
            }
            val res = lib.mpvInitialize(handle)
            if (res < 0) {
                runCatching { lib.mpvDestroy(handle) }.let { }
                return null
            }
            runCatching { lib.mpvRequestLogMessages(handle, "warn") }.let { }
            return JnaMpvEngine(lib, handle)
        }
    }
}
