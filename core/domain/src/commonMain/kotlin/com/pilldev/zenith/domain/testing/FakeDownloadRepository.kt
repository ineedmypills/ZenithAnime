package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.model.DownloadItem
import com.pilldev.zenith.domain.model.DownloadStatus
import com.pilldev.zenith.domain.repository.DownloadRepository
import com.pilldev.zenith.provider.model.MediaId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

public class FakeDownloadRepository(
    initialDownloads: List<DownloadItem> = emptyList(),
) : DownloadRepository {
    public val downloads: MutableStateFlow<List<DownloadItem>> = MutableStateFlow(initialDownloads)

    override fun getDownloadsFlow(): Flow<List<DownloadItem>> = downloads

    override fun getDownloadsForAnimeFlow(mediaId: MediaId): Flow<List<DownloadItem>> = downloads.map { list -> list.filter { it.mediaId == mediaId } }

    override suspend fun getDownloads(): List<DownloadItem> = downloads.value

    override suspend fun getDownloadsForAnime(mediaId: MediaId): List<DownloadItem> = downloads.value.filter { it.mediaId == mediaId }

    override suspend fun getDownload(
        mediaId: MediaId,
        episodeNumber: Int,
    ): DownloadItem? = downloads.value.firstOrNull { it.mediaId == mediaId && it.episodeNumber == episodeNumber }

    override suspend fun addDownload(
        mediaId: MediaId,
        episodeNumber: Int,
        animeName: String,
        russianName: String?,
        voiceoverName: String,
        sourceType: String,
        videoUrl: String,
    ) {
        val item =
            DownloadItem(
                mediaId = mediaId,
                episodeNumber = episodeNumber,
                animeName = animeName,
                russianName = russianName,
                voiceoverName = voiceoverName,
                sourceType = sourceType,
                videoUrl = videoUrl,
                localPath = null,
                status = DownloadStatus.PENDING,
                progress = 0f,
                downloadedBytes = 0L,
                totalBytes = 0L,
                speedBytesPerSecond = 0L,
                etaSeconds = 0L,
                errorMessage = null,
                timestamp = 0L,
            )
        downloads.value = downloads.value + item
    }

    override suspend fun pauseDownload(
        mediaId: MediaId,
        episodeNumber: Int,
    ) {}

    override suspend fun resumeDownload(
        mediaId: MediaId,
        episodeNumber: Int,
    ) {}

    override suspend fun deleteDownload(
        mediaId: MediaId,
        episodeNumber: Int,
    ) {
        downloads.value = downloads.value.filterNot { it.mediaId == mediaId && it.episodeNumber == episodeNumber }
    }

    override suspend fun deleteDownloads(
        mediaId: MediaId,
        episodeNumbers: List<Int>,
    ) {
        val epSet = episodeNumbers.toSet()
        downloads.value = downloads.value.filterNot { it.mediaId == mediaId && it.episodeNumber in epSet }
    }
}
