package com.pilldev.zenith.data.torrent.proxy

import okio.Path

public interface StreamProxy {
    public fun start(
        file: Path,
        isRangeDownloaded: (offset: Long, length: Long) -> Boolean,
        onRangeRequested: (offset: Long, length: Long) -> Unit,
    ): String

    public fun stop()
}
