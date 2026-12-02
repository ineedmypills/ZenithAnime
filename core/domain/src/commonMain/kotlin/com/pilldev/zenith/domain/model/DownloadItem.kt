package com.pilldev.zenith.domain.model

import com.pilldev.zenith.provider.model.MediaId
import kotlinx.serialization.Serializable

@Serializable
public enum class DownloadStatus {
    PENDING,
    DOWNLOADING,
    COMPLETED,
    FAILED,
}

@Serializable
public data class DownloadItem(
    val mediaId: MediaId,
    val episodeNumber: Int,
    val animeName: String,
    val russianName: String?,
    val voiceoverName: String,
    val sourceType: String,
    val videoUrl: String,
    val localPath: String?,
    val status: DownloadStatus,
    val progress: Float,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSecond: Long,
    val etaSeconds: Long,
    val errorMessage: String?,
    val timestamp: Long,
)
