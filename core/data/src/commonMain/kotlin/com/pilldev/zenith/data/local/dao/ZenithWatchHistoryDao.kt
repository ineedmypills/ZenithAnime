package com.pilldev.zenith.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pilldev.zenith.data.local.WatchHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ZenithWatchHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchHistory(history: WatchHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchHistories(histories: List<WatchHistoryEntity>)

    @Query("SELECT * FROM watchHistoryEntity WHERE mediaId = :mediaId AND episodeNumber = :episodeNumber LIMIT 1")
    suspend fun getWatchHistory(
        mediaId: String,
        episodeNumber: Int
    ): WatchHistoryEntity?

    @Query("SELECT * FROM watchHistoryEntity WHERE mediaId = :mediaId")
    fun getAllWatchHistoryForAnime(mediaId: String): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watchHistoryEntity ORDER BY timestamp DESC")
    fun getAllWatchHistory(): Flow<List<WatchHistoryEntity>>

    @Query("SELECT episodeNumber FROM watchHistoryEntity WHERE mediaId = :mediaId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastWatchedEpisode(mediaId: String): Int?

    @Query("DELETE FROM watchHistoryEntity WHERE mediaId = :mediaId AND episodeNumber = :episodeNumber")
    suspend fun deleteWatchHistory(
        mediaId: String,
        episodeNumber: Int
    )

    @Query("DELETE FROM watchHistoryEntity")
    suspend fun deleteAllWatchHistory()
}
