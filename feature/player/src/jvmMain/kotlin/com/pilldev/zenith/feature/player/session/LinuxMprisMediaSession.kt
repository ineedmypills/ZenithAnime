package com.pilldev.zenith.feature.player.session

import co.touchlab.kermit.Logger
import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder

/** Linux MPRIS 2 D-Bus media integration via `dbus-java`. */
internal class LinuxMprisMediaSession : PlatformMediaSession {
    private val logger = Logger.withTag("LinuxMpris")

    @Volatile private var commandHandler: ((MediaSessionCommand) -> Unit)? = null

    @Volatile private var connection: DBusConnection? = null

    @Volatile private var activeBusName: String? = null

    private val exportedObject =
        MprisExportedObject { command ->
            commandHandler?.invoke(command)
        }

    @Synchronized
    override fun activate(onCommand: (MediaSessionCommand) -> Unit) {
        if (connection != null) {
            commandHandler = onCommand
            return
        }
        commandHandler = onCommand
        runCatching {
            val newConnection =
                DBusConnectionBuilder
                    .forSessionBus()
                    .withShared(false)
                    .build()
            val primaryName = MPRIS_BUS_PREFIX
            val busName =
                runCatching {
                    newConnection.requestBusName(primaryName)
                    primaryName
                }.getOrElse {
                    val pidName = "$MPRIS_BUS_PREFIX.instance${ProcessHandle.current().pid()}"
                    newConnection.requestBusName(pidName)
                    pidName
                }
            newConnection.exportObject(MPRIS_OBJECT_PATH, exportedObject)
            connection = newConnection
            activeBusName = busName
            exportedObject.attach(newConnection)
            logger.i { "MPRIS 2 registered on D-Bus as $busName" }
        }.onFailure { error ->
            logger.w(error) { "MPRIS 2 unavailable on this host; continuing without D-Bus media controls" }
            deactivate()
        }
    }

    override fun updateMetadata(metadata: MediaSessionMetadata?) {
        exportedObject.updateMetadata(metadata)
    }

    override fun updatePlaybackState(state: MediaSessionPlaybackState) {
        exportedObject.updateSnapshot(state)
    }

    @Synchronized
    override fun deactivate() {
        val currentConnection = connection ?: run {
            commandHandler = null
            return
        }
        val busName = activeBusName
        connection = null
        activeBusName = null
        commandHandler = null
        exportedObject.detach()
        runCatching { currentConnection.unExportObject(MPRIS_OBJECT_PATH) }.let { }
        if (busName != null) {
            runCatching { currentConnection.releaseBusName(busName) }.let { }
        }
        runCatching { currentConnection.close() }.let { }
    }
}
