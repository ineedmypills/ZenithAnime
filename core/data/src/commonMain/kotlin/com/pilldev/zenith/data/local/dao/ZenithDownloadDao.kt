package com.pilldev.zenith.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pilldev.zenith.data.local.DownloadEntity
import com.pilldev.zenith.data.local.TorrentResumeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ZenithDownloadDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownload(download: DownloadEntity)

    @Query("SELECT * FROM downloadEntity WHERE mediaId = :mediaId AND episodeNumber = :episodeNumber LIMIT 1")
    suspend fun getDownload(
        mediaId: String,
        episodeNumber: Int
    ): DownloadEntity?

    @Query("SELECT * FROM downloadEntity ORDER BY timestamp DESC")
    fun getDownloadsFlow(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloadEntity WHERE mediaId = :mediaId ORDER BY episodeNumber ASC")
    fun getDownloadsForAnimeFlow(mediaId: String): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloadEntity ORDER BY timestamp DESC")
    suspend fun getDownloads(): List<DownloadEntity>

    @Query("SELECT * FROM downloadEntity WHERE mediaId = :mediaId ORDER BY episodeNumber ASC")
    suspend fun getDownloadsForAnime(mediaId: String): List<DownloadEntity>

    @Query(
        """
        UPDATE downloadEntity
        SET progress = :progress,
            downloadedBytes = :downloadedBytes,
            totalBytes = :totalBytes,
            speedBytesPerSecond = :speedBytesPerSecond,
            etaSeconds = :etaSeconds,
            status = :status
        WHERE mediaId = :mediaId AND episodeNumber = :episodeNumber
    """,
    )
    suspend fun updateDownloadProgress(
        mediaId: String,
        episodeNumber: Int,
        status: String,
        progress: Float,
        downloadedBytes: Long,
        totalBytes: Long,
        speedBytesPerSecond: Long = 0,
        etaSeconds: Long = 0,
    )

    @Query(
        """
        UPDATE downloadEntity
        SET status = :status,
            localPath = :localPath,
            errorMessage = :errorMessage
        WHERE mediaId = :mediaId AND episodeNumber = :episodeNumber
    """,
    )
    suspend fun updateDownloadStatus(
        mediaId: String,
        episodeNumber: Int,
        status: String,
        localPath: String?,
        errorMessage: String?,
    )

    @Query("UPDATE downloadEntity SET resumeData = :resumeData WHERE mediaId = :mediaId AND episodeNumber = :episodeNumber")
    suspend fun updateDownloadResumeData(
        mediaId: String,
        episodeNumber: Int,
        resumeData: ByteArray?,
    )

    @Query("DELETE FROM downloadEntity WHERE mediaId = :mediaId AND episodeNumber = :episodeNumber")
    suspend fun deleteDownload(
        mediaId: String,
        episodeNumber: Int
    )

    @Query("DELETE FROM downloadEntity WHERE mediaId = :mediaId AND episodeNumber IN (:episodeNumbers)")
    suspend fun deleteDownloads(
        mediaId: String,
        episodeNumbers: List<Int>
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTorrentResume(torrentResume: TorrentResumeEntity)

    suspend fun insertTorrentResume(
        infoHash: String,
        magnetUri: String,
        targetEpisode: Long,
        resumeData: ByteArray?,
        timestamp: Long,
    ) {
        insertTorrentResume(TorrentResumeEntity(infoHash, magnetUri, targetEpisode, resumeData, timestamp))
    }

    @Query("SELECT * FROM torrentResumeEntity WHERE infoHash = :infoHash LIMIT 1")
    suspend fun getTorrentResume(infoHash: String): TorrentResumeEntity?

    @Query("SELECT * FROM torrentResumeEntity")
    suspend fun getAllTorrentResumes(): List<TorrentResumeEntity>

    @Query("DELETE FROM torrentResumeEntity WHERE infoHash = :infoHash")
    suspend fun deleteTorrentResume(infoHash: String)
}
