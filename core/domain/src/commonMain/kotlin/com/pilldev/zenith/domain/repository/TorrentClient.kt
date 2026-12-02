package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.TorrentMetrics
import kotlinx.coroutines.flow.StateFlow

public interface TorrentClient {
    public val metrics: StateFlow<TorrentMetrics>
    public val proxyUrl: StateFlow<String?>

    public fun start(
        magnetUri: String,
        targetEpisode: Int,
        resumeData: ByteArray? = null,
    )

    public fun getResumeData(): ByteArray?

    public fun prioritizeRange(
        offset: Long,
        length: Long,
    )

    public fun isRangeDownloaded(
        fileOffset: Long,
        length: Long,
    ): Boolean

    public fun stop()

    public fun release()

    public fun getSelectedFilePath(): String?

    public val selectedFilePathFlow: StateFlow<String?>
}
