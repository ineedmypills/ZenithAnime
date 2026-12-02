package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.DownloadItem
import com.pilldev.zenith.provider.model.MediaId
import kotlinx.coroutines.flow.Flow

public interface DownloadRepository {
    public fun getDownloadsFlow(): Flow<List<DownloadItem>>

    public fun getDownloadsForAnimeFlow(mediaId: MediaId): Flow<List<DownloadItem>>

    public suspend fun getDownloads(): List<DownloadItem>

    public suspend fun getDownloadsForAnime(mediaId: MediaId): List<DownloadItem>

    public suspend fun getDownload(
        mediaId: MediaId,
        episodeNumber: Int,
    ): DownloadItem?

    public suspend fun addDownload(
        mediaId: MediaId,
        episodeNumber: Int,
        animeName: String,
        russianName: String?,
        voiceoverName: String,
        sourceType: String,
        videoUrl: String,
    )

    public suspend fun pauseDownload(
        mediaId: MediaId,
        episodeNumber: Int,
    )

    public suspend fun resumeDownload(
        mediaId: MediaId,
        episodeNumber: Int,
    )

    public suspend fun deleteDownload(
        mediaId: MediaId,
        episodeNumber: Int,
    )

    public suspend fun deleteDownloads(
        mediaId: MediaId,
        episodeNumbers: List<Int>,
    )
}
