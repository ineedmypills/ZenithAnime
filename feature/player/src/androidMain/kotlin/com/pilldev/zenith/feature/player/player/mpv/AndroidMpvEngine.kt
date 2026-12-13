package com.pilldev.zenith.feature.player.player.mpv

import android.content.Context
import android.net.Uri
import android.view.Surface
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.pilldev.zenith.feature.player.player.MpvEventListenerDelegate
import `is`.xyz.mpv.MPV

internal class AndroidMpvEngine(
    val mpv: MPV,
    private val context: Context,
) : MpvEngine {
    private val callGate = MpvCallGate()
    private var observer: MpvEventListenerDelegate? = null

    override fun setOption(
        name: String,
        value: String,
    ): Either<MpvError, Unit> =
        callGate.withCall(onClosed = { MpvError.EngineClosed.left() }) {
            val code = mpv.setOptionString(name, value)
            if (code >= 0) Unit.right() else MpvError.fromCode(code, "set-option:$name").left()
        }

    override fun setProperty(
        name: String,
        value: String,
    ): Either<MpvError, Unit> =
        callGate.withCall(onClosed = { MpvError.EngineClosed.left() }) {
            runCatching {
                mpv.setPropertyString(name, value)
                Unit.right()
            }.getOrElse { error ->
                MpvError.fromCode(-1, "set-property:$name", error.message).left()
            }
        }

    override fun getProperty(name: String): Either<MpvError, String> =
        callGate.withCall(onClosed = { MpvError.EngineClosed.left() }) {
            val value = runCatching { mpv.getPropertyString(name) }.getOrNull()
            value?.right()
                ?: MpvError
                    .fromCode(
                        MpvError.CODE_PROPERTY_UNAVAILABLE,
                        "get-property:$name",
                        "Property '$name' unavailable",
                    ).left()
        }

    override fun command(vararg args: String): Either<MpvError, Unit> =
        callGate.withCall(onClosed = { MpvError.EngineClosed.left() }) {
            runCatching {
                val resolvedArgs =
                    if (args.size >= 2 && args[0] == "loadfile" && args[1].startsWith("content://")) {
                        val fd =
                            context.contentResolver
                                .openFileDescriptor(Uri.parse(args[1]), "r")
                                ?.detachFd()
                                ?: error("Cannot open content URI: ${args[1]}")
                        arrayOf("loadfile", "fdclose://$fd") + args.drop(2).toTypedArray()
                    } else {
                        args
                    }
                mpv.command(*resolvedArgs)
                Unit.right()
            }.getOrElse { error ->
                MpvError.fromCode(-1, "command:${args.firstOrNull().orEmpty()}", error.message).left()
            }
        }

    override fun observe(
        name: String,
        format: MpvFormat,
    ): Either<MpvError, Unit> =
        callGate.withCall(onClosed = { MpvError.EngineClosed.left() }) {
            runCatching {
                mpv.observeProperty(name, format.code)
                Unit.right()
            }.getOrElse { error ->
                MpvError.fromCode(-1, "observe:$name", error.message).left()
            }
        }

    override fun setListener(listener: MpvEventListener?) {
        observer?.let { existing ->
            runCatching { mpv.removeObserver(existing) }.let { }
            runCatching { mpv.removeLogObserver(existing) }.let { }
        }
        observer =
            listener?.let {
                MpvEventListenerDelegate(it).also { delegate ->
                    mpv.addObserver(delegate)
                    mpv.addLogObserver(delegate)
                }
            }
    }

    fun attachSurface(surface: Surface) {
        callGate.withCall(onClosed = {}) {
            runCatching { mpv.attachSurface(surface) }.let { }
        }
    }

    fun detachSurface() {
        callGate.withCall(onClosed = {}) {
            runCatching { mpv.detachSurface() }.let { }
        }
    }

    override fun release() {
        if (!callGate.beginClosing()) return
        observer?.let { existing ->
            runCatching { mpv.removeObserver(existing) }.let { }
            runCatching { mpv.removeLogObserver(existing) }.let { }
        }
        observer = null
        callGate.closeWhenIdle(onWaitStep = { Thread.yield() }) {
            runCatching { mpv.detachSurface() }.let { }
            runCatching { mpv.close() }.let { }
        }
    }
}
