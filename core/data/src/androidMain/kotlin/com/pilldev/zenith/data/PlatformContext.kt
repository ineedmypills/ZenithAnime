package com.pilldev.zenith.data

import okio.Path
import okio.Path.Companion.toPath

public actual typealias PlatformContext = android.content.Context

public actual val PlatformContext.filesDir: Path get() = this.filesDir.path.toPath()
public actual val PlatformContext.cacheDir: Path get() = this.cacheDir.path.toPath()
public actual val PlatformContext.externalCacheDir: Path? get() = this.externalCacheDir?.path?.toPath()
public actual val PlatformContext.freeDiskSpaceBytes: Long get() = this.filesDir.freeSpace
public actual val PlatformContext.totalDiskSpaceBytes: Long get() = this.filesDir.totalSpace
public actual val PlatformContext.isAndroid: Boolean get() = true
public actual val PlatformContext.downloadsDir: Path
    get() {
        val publicDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
        return (if (publicDir != null && publicDir.exists()) publicDir.absolutePath else (this.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS) ?: this.filesDir).absolutePath).toPath()
    }
