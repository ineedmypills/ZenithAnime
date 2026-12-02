package com.pilldev.zenith.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pilldev.zenith.data.local.AnimeCacheEntity
import com.pilldev.zenith.data.local.PosterCacheEntity

@Dao
interface ZenithAnimeCacheDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnimeCache(cache: List<AnimeCacheEntity>)

    @Query("SELECT * FROM animeCacheEntity WHERE type = :type ORDER BY timestamp DESC")
    suspend fun getAnimeCacheByType(type: String): List<AnimeCacheEntity>

    @Query("SELECT * FROM animeCacheEntity WHERE mediaId = :mediaId AND type = :type LIMIT 1")
    suspend fun getAnimeCacheByMediaIdAndType(
        mediaId: String,
        type: String
    ): AnimeCacheEntity?

    suspend fun getAnimeCacheByIdAndType(
        id: Int,
        type: String
    ): AnimeCacheEntity? = getAnimeCacheByMediaIdAndType(id.toString(), type)

    @Query("SELECT * FROM animeCacheEntity WHERE type = :type AND timestamp >= :minTimestamp ORDER BY timestamp DESC")
    suspend fun getAnimeCacheByTypeAndMinTimestamp(
        type: String,
        minTimestamp: Long
    ): List<AnimeCacheEntity>

    @Query("SELECT * FROM animeCacheEntity WHERE type = 'search' AND query = :query ORDER BY timestamp DESC")
    suspend fun getSearchCache(query: String): List<AnimeCacheEntity>

    @Query("DELETE FROM animeCacheEntity WHERE type = :type")
    suspend fun clearAnimeCacheByType(type: String)

    @Query("DELETE FROM animeCacheEntity WHERE timestamp < :minTimestamp")
    suspend fun deleteExpiredAnimeCache(minTimestamp: Long)

    @Query("DELETE FROM animeCacheEntity")
    suspend fun clearAllCache()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPosterCache(poster: PosterCacheEntity)

    @Query("SELECT * FROM posterCacheEntity WHERE mediaId = :mediaId AND provider = :provider LIMIT 1")
    suspend fun getPoster(
        mediaId: String,
        provider: String
    ): PosterCacheEntity?

    @Query("SELECT * FROM posterCacheEntity WHERE mediaId = :mediaId")
    suspend fun getPostersForAnime(mediaId: String): List<PosterCacheEntity>

    @Query("SELECT * FROM posterCacheEntity")
    suspend fun getAllPosters(): List<PosterCacheEntity>

    @Query("DELETE FROM posterCacheEntity WHERE timestamp < :minTimestamp")
    suspend fun deleteExpiredPosters(minTimestamp: Long)

    @Query("SELECT * FROM animeCacheEntity WHERE type = :type ORDER BY timestamp DESC")
    fun pagingSourceByType(type: String): PagingSource<Int, AnimeCacheEntity>

    @Query("SELECT * FROM animeCacheEntity WHERE type = 'search' AND query = :query ORDER BY timestamp DESC")
    fun pagingSourceByQuery(query: String): PagingSource<Int, AnimeCacheEntity>
}
