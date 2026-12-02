package com.pilldev.zenith.feature.player.player

import com.pilldev.zenith.feature.player.player.mpv.MpvEndFileReason
import com.pilldev.zenith.feature.player.player.mpv.MpvEvent
import com.pilldev.zenith.feature.player.player.mpv.MpvEventListener
import com.pilldev.zenith.feature.player.player.mpv.MpvLogLevel
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.MPVNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MpvEventListenerDelegateTest {
    @Test
    fun event_dispatchesLifecycleAndEndFileReasons() {
        val events = mutableListOf<MpvEvent>()
        val delegate = MpvEventListenerDelegate(MpvEventListener { events += it })

        delegate.event(MPV.mpvEvent.MPV_EVENT_START_FILE, MPVNode.None)
        delegate.event(MPV.mpvEvent.MPV_EVENT_FILE_LOADED, MPVNode.None)
        delegate.event(MPV.mpvEvent.MPV_EVENT_END_FILE, MPVNode.None)
        delegate.event(MPV.mpvEvent.MPV_EVENT_SHUTDOWN, MPVNode.None)

        assertEquals(4, events.size)
        assertEquals(MpvEvent.StartFile, events[0])
        assertEquals(MpvEvent.FileLoaded, events[1])
        val endFile = events[2] as MpvEvent.EndFile
        assertEquals(MpvEndFileReason.EOF, endFile.reason)
        assertNull(endFile.error)
        assertEquals(MpvEvent.Shutdown, events[3])
    }

    @Test
    fun eventProperty_andLogMessage_areForwardedTyped() {
        val events = mutableListOf<MpvEvent>()
        val delegate = MpvEventListenerDelegate(MpvEventListener { events += it })

        delegate.eventProperty("time-pos", 12.5)
        delegate.eventProperty("pause", true)
        delegate.eventProperty("height", 1080L)
        delegate.eventProperty("vo", "gpu-next")
        delegate.logMessage("ffmpeg", MPV.mpvLogLevel.MPV_LOG_LEVEL_ERROR, "HTTP 403\n")

        assertEquals(MpvEvent.PropertyChange("time-pos", 12.5), events[0])
        assertEquals(MpvEvent.PropertyChange("pause", true), events[1])
        assertEquals(MpvEvent.PropertyChange("height", 1080L), events[2])
        assertEquals(MpvEvent.PropertyChange("vo", "gpu-next"), events[3])

        val log = (events[4] as? MpvEvent.LogMessage)?.entry
        assertNotNull(log)
        assertEquals("ffmpeg", log?.prefix)
        assertEquals(MpvLogLevel.ERROR, log?.level)
        assertEquals("HTTP 403", log?.text)
        assertTrue(events.size == 5)
    }
}
