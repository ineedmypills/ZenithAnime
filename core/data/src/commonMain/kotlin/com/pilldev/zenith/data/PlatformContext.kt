package com.pilldev.zenith.data

import okio.Path

public expect abstract class PlatformContext

public expect val PlatformContext.filesDir: Path
public expect val PlatformContext.cacheDir: Path
public expect val PlatformContext.externalCacheDir: Path?
public expect val PlatformContext.freeDiskSpaceBytes: Long
public expect val PlatformContext.totalDiskSpaceBytes: Long
public expect val PlatformContext.isAndroid: Boolean
public expect val PlatformContext.downloadsDir: Path
