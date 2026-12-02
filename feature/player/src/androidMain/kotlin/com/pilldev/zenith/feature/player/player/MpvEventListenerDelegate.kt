package com.pilldev.zenith.feature.player.player

import com.pilldev.zenith.feature.player.player.mpv.MpvEndFileReason
import com.pilldev.zenith.feature.player.player.mpv.MpvError
import com.pilldev.zenith.feature.player.player.mpv.MpvEvent
import com.pilldev.zenith.feature.player.player.mpv.MpvEventListener
import com.pilldev.zenith.feature.player.player.mpv.MpvLogEntry
import com.pilldev.zenith.feature.player.player.mpv.MpvLogLevel
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.MPVNode

internal class MpvEventListenerDelegate(
    private val listener: MpvEventListener,
) : MPV.EventObserver,
    MPV.LogObserver {
    override fun eventProperty(property: String) {
        listener.onEvent(MpvEvent.PropertyChange(property, null))
    }

    override fun eventProperty(
        property: String,
        value: Long,
    ) {
        listener.onEvent(MpvEvent.PropertyChange(property, value))
    }

    override fun eventProperty(
        property: String,
        value: Boolean,
    ) {
        listener.onEvent(MpvEvent.PropertyChange(property, value))
    }

    override fun eventProperty(
        property: String,
        value: String,
    ) {
        listener.onEvent(MpvEvent.PropertyChange(property, value))
    }

    override fun eventProperty(
        property: String,
        value: Double,
    ) {
        listener.onEvent(MpvEvent.PropertyChange(property, value))
    }

    override fun eventProperty(
        property: String,
        value: MPVNode,
    ) {
        listener.onEvent(MpvEvent.PropertyChange(property, null))
    }

    override fun event(
        eventId: Int,
        data: MPVNode,
    ) {
        when (eventId) {
            MPV.mpvEvent.MPV_EVENT_SHUTDOWN -> listener.onEvent(MpvEvent.Shutdown)
            MPV.mpvEvent.MPV_EVENT_START_FILE -> listener.onEvent(MpvEvent.StartFile)
            MPV.mpvEvent.MPV_EVENT_END_FILE -> listener.onEvent(parseEndFile(data))
            MPV.mpvEvent.MPV_EVENT_FILE_LOADED -> listener.onEvent(MpvEvent.FileLoaded)
        }
    }

    override fun logMessage(
        prefix: String,
        level: Int,
        text: String,
    ) {
        listener.onEvent(
            MpvEvent.LogMessage(
                MpvLogEntry(
                    prefix = prefix,
                    level = MpvLogLevel.fromMpvLevel(level),
                    text = text.trimEnd(),
                ),
            ),
        )
    }

    private fun parseEndFile(data: MPVNode): MpvEvent.EndFile {
        val map = runCatching { data.asMap() }.getOrNull().orEmpty()
        val reasonNode = map["reason"]
        val reason =
            reasonNode?.let { node ->
                runCatching { node.asInt()?.toInt() }.getOrNull()?.let(MpvEndFileReason::fromCode)
                    ?: runCatching { node.asString() }.getOrNull()?.let(MpvEndFileReason::fromName)
            } ?: MpvEndFileReason.EOF
        val errorCode = runCatching { map["error"]?.asInt()?.toInt() }.getOrNull() ?: 0
        val error =
            if (errorCode < 0) {
                MpvError.fromCode(errorCode, "end-file")
            } else {
                null
            }
        return MpvEvent.EndFile(reason = reason, error = error)
    }
}
