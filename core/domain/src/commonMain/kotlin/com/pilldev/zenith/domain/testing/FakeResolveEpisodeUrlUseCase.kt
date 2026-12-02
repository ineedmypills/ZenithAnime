package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.model.ResolutionResult
import com.pilldev.zenith.domain.usecase.player.ResolveEpisodeUrlUseCase
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.ProviderId

public class FakeResolveEpisodeUrlUseCase(
    public var result: ResolutionResult =
        ResolutionResult.Success(
            url = "https://resolved.com/video.mp4",
            qualities = mapOf("1080p" to "https://resolved.com/video.mp4"),
            resolution = "1080p",
        ),
) : ResolveEpisodeUrlUseCase {
    public var lastMediaId: MediaId? = null
    public var lastUrl: String? = null
    public var lastEpisodeNumber: Int? = null
    public var lastProviderId: ProviderId? = null

    override suspend fun invoke(
        mediaId: MediaId,
        url: String,
        episodeNumber: Int,
        providerId: ProviderId,
    ): ResolutionResult {
        lastMediaId = mediaId
        lastUrl = url
        lastEpisodeNumber = episodeNumber
        lastProviderId = providerId
        return result
    }
}
