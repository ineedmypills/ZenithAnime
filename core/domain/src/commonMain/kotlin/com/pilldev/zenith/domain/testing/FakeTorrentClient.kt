package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.model.TorrentMetrics
import com.pilldev.zenith.domain.repository.TorrentClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

public class FakeTorrentClient(
    initialMetrics: TorrentMetrics = TorrentMetrics(),
    initialProxyUrl: String? = null,
) : TorrentClient {
    public val mutableMetrics: MutableStateFlow<TorrentMetrics> = MutableStateFlow(initialMetrics)
    public val mutableProxyUrl: MutableStateFlow<String?> = MutableStateFlow(initialProxyUrl)
    public val mutableSelectedFilePath: MutableStateFlow<String?> = MutableStateFlow(null)

    override val metrics: StateFlow<TorrentMetrics> = mutableMetrics
    override val proxyUrl: StateFlow<String?> = mutableProxyUrl
    override val selectedFilePathFlow: StateFlow<String?> = mutableSelectedFilePath

    public var startedMagnetUri: String? = null
    public var startedTargetEpisode: Int? = null
    public var lastLoadedResumeData: ByteArray? = null
    public var fakeResumeData: ByteArray? = null
    public var isStopped: Boolean = false
    public var isReleased: Boolean = false

    override fun start(
        magnetUri: String,
        targetEpisode: Int,
        resumeData: ByteArray?,
    ) {
        startedMagnetUri = magnetUri
        startedTargetEpisode = targetEpisode
        lastLoadedResumeData = resumeData
        isStopped = false
    }

    override fun getResumeData(): ByteArray? = fakeResumeData

    override fun prioritizeRange(
        offset: Long,
        length: Long
    ) {}

    override fun isRangeDownloaded(
        fileOffset: Long,
        length: Long
    ): Boolean = true

    override fun stop() {
        isStopped = true
    }

    override fun release() {
        isReleased = true
    }

    override fun getSelectedFilePath(): String? = mutableSelectedFilePath.value
}
