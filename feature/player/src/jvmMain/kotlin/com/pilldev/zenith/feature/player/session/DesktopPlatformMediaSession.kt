package com.pilldev.zenith.feature.player.session

internal enum class DesktopOs {
    LINUX,
    WINDOWS,
    MACOS,
    UNSUPPORTED,
}

internal fun detectDesktopOs(osName: String = System.getProperty("os.name").orEmpty()): DesktopOs =
    when {
        osName.contains("mac", ignoreCase = true) || osName.contains("darwin", ignoreCase = true) -> DesktopOs.MACOS
        osName.contains("linux", ignoreCase = true) -> DesktopOs.LINUX
        osName.contains("win", ignoreCase = true) -> DesktopOs.WINDOWS
        else -> DesktopOs.UNSUPPORTED
    }

/** Creates the OS-appropriate [PlatformMediaSession] for Desktop JVM (Linux MPRIS, Windows SMTC, macOS Now Playing). */
public fun createDesktopPlatformMediaSession(): PlatformMediaSession =
    when (detectDesktopOs()) {
        DesktopOs.LINUX -> LinuxMprisMediaSession()
        DesktopOs.WINDOWS -> NativeBridgeMediaSession(platform = "windows")
        DesktopOs.MACOS -> MacosMediaSession()
        DesktopOs.UNSUPPORTED -> NoopPlatformMediaSession
    }

private class MacosMediaSession : PlatformMediaSession {
    private val nativeBridge = NativeBridgeMediaSession(platform = "darwin")
    private val objcFallback = MacosObjcRuntimeMediaSession()
    private var activeDelegate: PlatformMediaSession? = null

    override fun activate(onCommand: (MediaSessionCommand) -> Unit) {
        nativeBridge.activate(onCommand)
        activeDelegate =
            if (nativeBridge.isActive) {
                nativeBridge
            } else {
                objcFallback.activate(onCommand)
                objcFallback
            }
    }

    override fun updateMetadata(metadata: MediaSessionMetadata?) {
        activeDelegate?.updateMetadata(metadata)
    }

    override fun updatePlaybackState(state: MediaSessionPlaybackState) {
        activeDelegate?.updatePlaybackState(state)
    }

    override fun deactivate() {
        activeDelegate?.deactivate()
        activeDelegate = null
    }
}
