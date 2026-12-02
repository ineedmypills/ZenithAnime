package com.pilldev.zenith.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pilldev.zenith.data.local.BookmarkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ZenithBookmarkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmarks(bookmarks: List<BookmarkEntity>)

    @Query("SELECT * FROM bookmarkEntity WHERE mediaId = :mediaId LIMIT 1")
    suspend fun getBookmarkById(mediaId: String): BookmarkEntity?

    @Query("SELECT * FROM bookmarkEntity ORDER BY timestamp DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("DELETE FROM bookmarkEntity WHERE mediaId = :mediaId")
    suspend fun deleteBookmark(mediaId: String)

    @Query("DELETE FROM bookmarkEntity")
    suspend fun deleteAllBookmarks()
}
