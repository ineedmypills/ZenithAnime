package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.SettingsDto
import kotlinx.coroutines.flow.Flow

public interface PlayerSettingsRepository :
    PlaybackSettingsRepository,
    VideoQualitySettingsRepository,
    AudioSettingsRepository,
    SubtitleSettingsRepository,
    NetworkSettingsRepository,
    AppearanceSettingsRepository,
    SourceSettingsRepository,
    FeedbackSettingsRepository {
    public fun triggerSync()

    public suspend fun savePosition(
        animeId: Int,
        episodeNumber: Int,
        position: Long,
    )

    public suspend fun getPosition(
        animeId: Int,
        episodeNumber: Int,
    ): Long

    public suspend fun saveDuration(
        animeId: Int,
        episodeNumber: Int,
        duration: Long,
    )

    public suspend fun getDuration(
        animeId: Int,
        episodeNumber: Int,
    ): Long

    public fun savePositionAsync(
        animeId: Int,
        episodeNumber: Int,
        position: Long,
    )

    public fun savePositionAsync(
        animeId: Int,
        episodeNumber: Int,
        position: Long,
        duration: Long,
    )

    public suspend fun getLastWatchedEpisode(animeId: Int): Int?

    public fun getAllWatchedPositions(animeId: Int): Flow<Map<Int, Long>>

    public fun getAllEpisodeDurations(animeId: Int): Flow<Map<Int, Long>>

    public suspend fun getSettingsAsDto(): SettingsDto

    public suspend fun updateFromDto(dto: SettingsDto)
}
