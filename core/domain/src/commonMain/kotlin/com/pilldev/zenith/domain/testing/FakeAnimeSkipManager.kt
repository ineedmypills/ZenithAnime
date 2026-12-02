package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.model.AniSkipResult
import com.pilldev.zenith.domain.repository.AnimeSkipManager

public class FakeAnimeSkipManager(
    public var skipTimes: List<AniSkipResult> = emptyList(),
) : AnimeSkipManager {
    override suspend fun getSkipTimes(
        malId: Int,
        episodeNumber: Int,
        episodeLength: Double?,
        animeId: Int,
        translationName: String?,
    ): List<AniSkipResult> = skipTimes
}
