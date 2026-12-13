package com.pilldev.zenith.feature.player.session

import org.freedesktop.dbus.DBusPath
import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.annotations.DBusMemberName
import org.freedesktop.dbus.annotations.DBusProperty
import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.interfaces.DBusInterface
import org.freedesktop.dbus.interfaces.Properties
import org.freedesktop.dbus.messages.DBusSignal
import org.freedesktop.dbus.types.Variant

internal const val MPRIS_OBJECT_PATH = "/org/mpris/MediaPlayer2"
internal const val MPRIS_ROOT_INTERFACE = "org.mpris.MediaPlayer2"
internal const val MPRIS_PLAYER_INTERFACE = "org.mpris.MediaPlayer2.Player"
internal const val MPRIS_BUS_PREFIX = "org.mpris.MediaPlayer2.zenith"

@DBusInterfaceName(MPRIS_ROOT_INTERFACE)
@DBusProperty(name = "CanQuit", type = Boolean::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "CanRaise", type = Boolean::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "HasTrackList", type = Boolean::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "Identity", type = String::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "DesktopEntry", type = String::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "SupportedUriSchemes", type = List::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "SupportedMimeTypes", type = List::class, access = DBusProperty.Access.READ)
internal interface MprisRoot : DBusInterface {
    @DBusMemberName("Raise")
    fun raise()

    @DBusMemberName("Quit")
    fun quit()
}

@DBusInterfaceName(MPRIS_PLAYER_INTERFACE)
@DBusProperty(name = "PlaybackStatus", type = String::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "Rate", type = Double::class)
@DBusProperty(name = "Metadata", type = Map::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "Volume", type = Double::class)
@DBusProperty(name = "Position", type = Long::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "MinimumRate", type = Double::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "MaximumRate", type = Double::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "CanGoNext", type = Boolean::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "CanGoPrevious", type = Boolean::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "CanPlay", type = Boolean::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "CanPause", type = Boolean::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "CanSeek", type = Boolean::class, access = DBusProperty.Access.READ)
@DBusProperty(name = "CanControl", type = Boolean::class, access = DBusProperty.Access.READ)
internal interface MprisPlayer : DBusInterface {
    @DBusMemberName("Next")
    fun next()

    @DBusMemberName("Previous")
    fun previous()

    @DBusMemberName("Pause")
    fun pause()

    @DBusMemberName("PlayPause")
    fun playPause()

    @DBusMemberName("Stop")
    fun stop()

    @DBusMemberName("Play")
    fun play()

    @DBusMemberName("Seek")
    fun seek(offset: Long)

    @DBusMemberName("SetPosition")
    fun setPosition(
        trackId: DBusPath,
        position: Long,
    )

    @DBusMemberName("OpenUri")
    fun openUri(uri: String)

    class Seeked(
        path: String,
        val position: Long,
    ) : DBusSignal(path, position)
}

internal class MprisExportedObject(
    private val onCommand: (MediaSessionCommand) -> Unit,
) : MprisRoot,
    MprisPlayer,
    Properties {
    @Volatile private var connection: DBusConnection? = null

    @Volatile private var metadata: MediaSessionMetadata? = null

    @Volatile private var playbackState =
        MediaSessionPlaybackState(
            isPlaying = false,
            isBuffering = false,
            positionMs = 0L,
            durationMs = 0L,
            speed = 1.0f,
            canGoPrevious = false,
            canGoNext = false,
        )

    fun attach(connection: DBusConnection) {
        this.connection = connection
    }

    fun detach() {
        this.connection = null
    }

    fun updateMetadata(next: MediaSessionMetadata?) {
        metadata = next
        emitPropertiesChanged(mapOf("Metadata" to Variant(buildMetadataMap(next), "a{sv}")))
    }

    fun updateSnapshot(next: MediaSessionPlaybackState) {
        val prev = playbackState
        playbackState = next
        val changed = mutableMapOf<String, Variant<*>>()
        if (prev.isPlaying != next.isPlaying) {
            changed["PlaybackStatus"] = Variant(playbackStatusString(next))
        }
        if (prev.speed != next.speed) {
            changed["Rate"] = Variant(next.speed.toDouble())
        }
        if (prev.canGoPrevious != next.canGoPrevious) {
            changed["CanGoPrevious"] = Variant(next.canGoPrevious)
        }
        if (prev.canGoNext != next.canGoNext) {
            changed["CanGoNext"] = Variant(next.canGoNext)
        }
        if (prev.durationMs != next.durationMs) {
            changed["Metadata"] = Variant(buildMetadataMap(metadata), "a{sv}")
        }
        if (changed.isNotEmpty()) {
            emitPropertiesChanged(changed)
        }
        if (kotlin.math.abs(next.positionMs - prev.positionMs) >= 1500L) {
            runCatching {
                connection?.sendMessage(MprisPlayer.Seeked(MPRIS_OBJECT_PATH, next.positionMs * 1000L))
            }.let { }
        }
    }

    override fun getObjectPath(): String = MPRIS_OBJECT_PATH

    override fun isRemote(): Boolean = false

    override fun raise() {}

    override fun quit() {}

    override fun next() = onCommand(MediaSessionCommand.NextEpisode)

    override fun previous() = onCommand(MediaSessionCommand.PreviousEpisode)

    override fun pause() = onCommand(MediaSessionCommand.Pause)

    override fun playPause() = onCommand(MediaSessionCommand.TogglePlayPause)

    override fun stop() = onCommand(MediaSessionCommand.Stop)

    override fun play() = onCommand(MediaSessionCommand.Play)

    override fun seek(offset: Long) = onCommand(MediaSessionCommand.SeekBy(offset / 1000L))

    override fun setPosition(
        trackId: DBusPath,
        position: Long,
    ) = onCommand(MediaSessionCommand.SeekTo((position / 1000L).coerceAtLeast(0L)))

    override fun openUri(uri: String) {}

    @Suppress("UNCHECKED_CAST")
    override fun <A> Get(
        interfaceName: String,
        propertyName: String,
    ): A = GetAll(interfaceName)[propertyName] as A

    override fun <A> Set(
        interfaceName: String,
        propertyName: String,
        value: A,
    ) {}

    override fun GetAll(interfaceName: String): Map<String, Variant<*>> =
        when (interfaceName) {
            MPRIS_ROOT_INTERFACE ->
                mapOf(
                    "CanQuit" to Variant(false),
                    "CanRaise" to Variant(false),
                    "HasTrackList" to Variant(false),
                    "Identity" to Variant("Zenith"),
                    "DesktopEntry" to Variant("zenith"),
                    "SupportedUriSchemes" to Variant(arrayListOf("https", "http", "file"), "as"),
                    "SupportedMimeTypes" to Variant(arrayListOf("video/mp4", "video/x-matroska"), "as"),
                )
            MPRIS_PLAYER_INTERFACE ->
                mapOf(
                    "PlaybackStatus" to Variant(playbackStatusString(playbackState)),
                    "Rate" to Variant(playbackState.speed.toDouble()),
                    "Metadata" to Variant(buildMetadataMap(metadata), "a{sv}"),
                    "Volume" to Variant(1.0),
                    "Position" to Variant(playbackState.positionMs * 1000L),
                    "MinimumRate" to Variant(0.25),
                    "MaximumRate" to Variant(4.0),
                    "CanGoNext" to Variant(playbackState.canGoNext),
                    "CanGoPrevious" to Variant(playbackState.canGoPrevious),
                    "CanPlay" to Variant(true),
                    "CanPause" to Variant(true),
                    "CanSeek" to Variant(true),
                    "CanControl" to Variant(true),
                )
            else -> emptyMap()
        }

    private fun playbackStatusString(state: MediaSessionPlaybackState): String = if (state.isPlaying) "Playing" else "Paused"

    private fun buildMetadataMap(meta: MediaSessionMetadata?): Map<String, Variant<*>> {
        val map = LinkedHashMap<String, Variant<*>>()
        if (meta == null) return map
        val trackPath = DBusPath("/com/pilldev/zenith/track/${meta.animeId}_${meta.episodeNumber}")
        map["mpris:trackid"] = Variant(trackPath)
        map["xesam:title"] = Variant(meta.title)
        val subtitle =
            if (meta.subtitle.isNotBlank()) {
                "Ep. ${meta.episodeNumber} • ${meta.subtitle}"
            } else {
                "Ep. ${meta.episodeNumber}"
            }
        map["xesam:artist"] = Variant(arrayListOf(subtitle), "as")
        if (playbackState.durationMs > 0L) {
            map["mpris:length"] = Variant(playbackState.durationMs * 1000L)
        }
        meta.posterUrl?.takeIf { it.isNotBlank() }?.let {
            map["mpris:artUrl"] = Variant(it)
        }
        return map
    }

    private fun emitPropertiesChanged(changed: Map<String, Variant<*>>) {
        val conn = connection ?: return
        runCatching {
            conn.sendMessage(
                Properties.PropertiesChanged(
                    MPRIS_OBJECT_PATH,
                    MPRIS_PLAYER_INTERFACE,
                    changed,
                    emptyList(),
                ),
            )
        }.let { }
    }
}
