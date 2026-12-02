package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.AniSkipResult

public interface AnimeSkipManager {
    public suspend fun getSkipTimes(
        malId: Int,
        episodeNumber: Int,
        episodeLength: Double? = null,
        animeId: Int = 0,
        translationName: String? = null,
    ): List<AniSkipResult>
}
