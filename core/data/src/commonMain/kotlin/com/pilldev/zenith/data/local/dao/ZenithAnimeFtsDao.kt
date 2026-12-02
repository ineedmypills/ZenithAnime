package com.pilldev.zenith.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pilldev.zenith.data.local.AnimeFtsEntity

@Dao
interface ZenithAnimeFtsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AnimeFtsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<AnimeFtsEntity>)

    @Query("SELECT rowid, * FROM anime_fts WHERE anime_fts MATCH :query")
    suspend fun search(query: String): List<AnimeFtsEntity>

    @Query("SELECT mediaId FROM anime_fts WHERE anime_fts MATCH :query")
    suspend fun searchMediaIds(query: String): List<String>

    @Query("DELETE FROM anime_fts WHERE mediaId = :mediaId")
    suspend fun deleteByMediaId(mediaId: String)

    @Query("DELETE FROM anime_fts")
    suspend fun clear()
}

private val FTS_WORD_REGEX = Regex("[\\p{L}\\p{N}]+")
private val FTS_BOOLEAN_KEYWORDS = setOf("AND", "OR", "NOT")

/**
 * Sanitizes an arbitrary user query string into a safe SQLite FTS prefix match expression.
 * Extracts unicode word tokens and wraps each in quotes with a trailing wildcard (e.g. "token"*).
 * Filters dangling boolean operator tokens (AND, OR, NOT) and prevents SQLite query parser syntax
 * errors from unescaped quotes, colons, hyphens, or parentheses.
 */
public fun sanitizeFtsQuery(query: String): String? {
    if (query.isBlank()) return null
    val allTokens = FTS_WORD_REGEX
        .findAll(query)
        .map { it.value.trim() }
        .filter { it.isNotEmpty() }
        .toList()
    if (allTokens.isEmpty()) return null

    val contentTokens = allTokens.filter { it.uppercase() !in FTS_BOOLEAN_KEYWORDS }
    val tokens = contentTokens.ifEmpty { allTokens }

    return tokens.joinToString(" ") { "\"$it\"*" }
}

/**
 * Safely executes FTS prefix search for matching mediaIds, guaranteeing zero uncaught SQLiteExceptions
 * for hostile or malformed user query inputs.
 */
public suspend fun ZenithAnimeFtsDao.safeSearchMediaIds(query: String): List<String> {
    val sanitized = sanitizeFtsQuery(query) ?: return emptyList()
    return try {
        searchMediaIds(sanitized)
    } catch (_: Exception) {
        emptyList()
    }
}

/**
 * Safely executes FTS prefix search for full entities, guaranteeing zero uncaught SQLiteExceptions.
 */
public suspend fun ZenithAnimeFtsDao.safeSearch(query: String): List<AnimeFtsEntity> {
    val sanitized = sanitizeFtsQuery(query) ?: return emptyList()
    return try {
        search(sanitized)
    } catch (_: Exception) {
        emptyList()
    }
}
