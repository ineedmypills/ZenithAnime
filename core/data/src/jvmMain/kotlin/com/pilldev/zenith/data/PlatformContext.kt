package com.pilldev.zenith.data

import okio.Path
import okio.Path.Companion.toPath
import java.io.File

public actual abstract class PlatformContext

public class DesktopPlatformContext(
    public val customFilesDir: Path? = null
) : PlatformContext()

public actual val PlatformContext.filesDir: Path
    get() {
        val custom = (this as? DesktopPlatformContext)?.customFilesDir
            ?: System.getProperty("zenith.data.dir")?.toPath()
        return custom ?: (System.getProperty("user.home") + "/.zenith").toPath()
    }

public actual val PlatformContext.cacheDir: Path
    get() {
        val custom = (this as? DesktopPlatformContext)?.customFilesDir
            ?: System.getProperty("zenith.data.dir")?.toPath()
        return if (custom != null) {
            custom / "cache"
        } else {
            (System.getProperty("user.home") + "/.zenith/cache").toPath()
        }
    }
public actual val PlatformContext.externalCacheDir: Path? get() = cacheDir
public actual val PlatformContext.freeDiskSpaceBytes: Long get() = File(System.getProperty("user.home")).freeSpace
public actual val PlatformContext.totalDiskSpaceBytes: Long get() = File(System.getProperty("user.home")).totalSpace
public actual val PlatformContext.isAndroid: Boolean get() = false
public actual val PlatformContext.downloadsDir: Path
    get() {
        val userHome = System.getProperty("user.home", ".")
        val downloads = (userHome + "/Downloads").toPath()
        return if (okio.FileSystem.SYSTEM.exists(downloads)) downloads else userHome.toPath()
    }
