package com.pilldev.zenith.feature.player.session

import com.sun.jna.Pointer
import org.freedesktop.dbus.DBusPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DesktopMediaSessionTest {
    private class FakeNativeBackend(
        private val shouldCreate: Boolean = true,
    ) : NativeMediaBridgeBackend {
        var created = false
        var destroyed = false
        var lastTitle: String? = null
        var lastSubtitle: String? = null
        var lastStatus: Int? = null
        var lastCommandMask: Long = 0L
        var callback: NativeMediaCommandCallback? = null

        override fun create(callback: NativeMediaCommandCallback): Pointer? {
            if (!shouldCreate) return null
            created = true
            this.callback = callback
            return Pointer.createConstant(1L)
        }

        override fun destroy(context: Pointer) {
            destroyed = true
        }

        override fun updateMetadata(
            context: Pointer,
            title: String?,
            subtitle: String?,
        ) {
            lastTitle = title
            lastSubtitle = subtitle
        }

        override fun updateState(
            context: Pointer,
            status: Int,
            positionMillis: Long,
            durationMillis: Long,
            speed: Double,
            commandMask: Long,
        ) {
            lastStatus = status
            lastCommandMask = commandMask
        }
    }

    @Test
    fun detectDesktopOs_identifiesAllSupportedOperatingSystems() {
        assertEquals(DesktopOs.LINUX, detectDesktopOs("Linux"))
        assertEquals(DesktopOs.WINDOWS, detectDesktopOs("Windows 11"))
        assertEquals(DesktopOs.MACOS, detectDesktopOs("Mac OS X"))
        assertEquals(DesktopOs.MACOS, detectDesktopOs("Darwin"))
        assertEquals(DesktopOs.UNSUPPORTED, detectDesktopOs("FreeBSD"))
    }

    @Test
    fun nativeBridgeMediaSession_routesCommandsAndUpdatesState() {
        val backend = FakeNativeBackend()
        val session = NativeBridgeMediaSession(platform = "windows", backend = backend)
        val received = mutableListOf<MediaSessionCommand>()

        session.activate { received += it }
        assertTrue(session.isActive)
        assertTrue(backend.created)

        session.updateMetadata(
            MediaSessionMetadata(
                animeId = 1,
                title = "Frieren",
                subtitle = "ProviderC",
                episodeNumber = 12,
            ),
        )
        assertEquals("Frieren", backend.lastTitle)
        assertEquals("Ep. 12 • ProviderC", backend.lastSubtitle)

        session.updatePlaybackState(
            MediaSessionPlaybackState(
                isPlaying = true,
                isBuffering = false,
                positionMs = 45_000L,
                durationMs = 1_440_000L,
                speed = 1.0f,
                canGoPrevious = true,
                canGoNext = false,
            ),
        )
        assertEquals(NativeBridgeMediaSession.STATUS_PLAYING, backend.lastStatus)
        assertTrue((backend.lastCommandMask and (1L shl NativeBridgeMediaSession.CMD_PREVIOUS)) != 0L)
        assertFalse((backend.lastCommandMask and (1L shl NativeBridgeMediaSession.CMD_NEXT)) != 0L)

        backend.callback?.invoke(NativeBridgeMediaSession.CMD_PLAY, 0.0)
        backend.callback?.invoke(NativeBridgeMediaSession.CMD_PAUSE, 0.0)
        backend.callback?.invoke(NativeBridgeMediaSession.CMD_TOGGLE, 0.0)
        backend.callback?.invoke(NativeBridgeMediaSession.CMD_STOP, 0.0)
        backend.callback?.invoke(NativeBridgeMediaSession.CMD_SEEK_TO, 12_000.0)
        backend.callback?.invoke(NativeBridgeMediaSession.CMD_SEEK_BY, -5_000.0)
        backend.callback?.invoke(NativeBridgeMediaSession.CMD_NEXT, 0.0)
        backend.callback?.invoke(NativeBridgeMediaSession.CMD_PREVIOUS, 0.0)

        assertEquals(
            listOf(
                MediaSessionCommand.Play,
                MediaSessionCommand.Pause,
                MediaSessionCommand.TogglePlayPause,
                MediaSessionCommand.Stop,
                MediaSessionCommand.SeekTo(12_000L),
                MediaSessionCommand.SeekBy(-5_000L),
                MediaSessionCommand.NextEpisode,
                MediaSessionCommand.PreviousEpisode,
            ),
            received,
        )

        session.deactivate()
        assertFalse(session.isActive)
        assertTrue(backend.destroyed)
    }

    @Test
    fun nativeBridgeMediaSession_degradesSafelyWhenBackendReturnsNull() {
        val backend = FakeNativeBackend(shouldCreate = false)
        val session = NativeBridgeMediaSession(platform = "darwin", backend = backend)
        session.activate {}
        assertFalse(session.isActive)
        session.updateMetadata(MediaSessionMetadata(1, "Test", "", 1))
        session.updatePlaybackState(MediaSessionPlaybackState(false, false, 0L, 0L, 1f, false, false))
        session.deactivate()
        assertFalse(backend.destroyed)
    }

    @Test
    fun mprisExportedObject_exposesPropertiesAndRoutesDbusCommands() {
        val commands = mutableListOf<MediaSessionCommand>()
        val mpris = MprisExportedObject { commands += it }

        val rootProps = mpris.GetAll(MPRIS_ROOT_INTERFACE)
        assertEquals("Zenith", rootProps["Identity"]?.value)
        assertEquals("zenith", rootProps["DesktopEntry"]?.value)

        mpris.updateMetadata(MediaSessionMetadata(7, "Steins;Gate", "TV", 5, "https://example.com/poster.jpg"))
        mpris.updateSnapshot(MediaSessionPlaybackState(true, false, 30_000L, 1_400_000L, 1.25f, true, true))

        val playerProps = mpris.GetAll(MPRIS_PLAYER_INTERFACE)
        assertEquals("Playing", playerProps["PlaybackStatus"]?.value)
        assertEquals(1.25, playerProps["Rate"]?.value)
        assertEquals(30_000_000L, playerProps["Position"]?.value)
        assertEquals(true, playerProps["CanGoNext"]?.value)
        assertEquals(true, playerProps["CanGoPrevious"]?.value)
        assertNotNull(playerProps["Metadata"]?.value)

        mpris.play()
        mpris.pause()
        mpris.playPause()
        mpris.stop()
        mpris.next()
        mpris.previous()
        mpris.seek(10_000_000L)
        mpris.setPosition(DBusPath("/com/pilldev/zenith/track/7_5"), 60_000_000L)

        assertEquals(
            listOf(
                MediaSessionCommand.Play,
                MediaSessionCommand.Pause,
                MediaSessionCommand.TogglePlayPause,
                MediaSessionCommand.Stop,
                MediaSessionCommand.NextEpisode,
                MediaSessionCommand.PreviousEpisode,
                MediaSessionCommand.SeekBy(10_000L),
                MediaSessionCommand.SeekTo(60_000L),
            ),
            commands,
        )
    }
}
