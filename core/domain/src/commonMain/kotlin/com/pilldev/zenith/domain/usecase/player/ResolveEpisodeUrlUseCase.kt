package com.pilldev.zenith.domain.usecase.player

import com.pilldev.zenith.domain.model.ResolutionResult
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.ProviderId

public interface ResolveEpisodeUrlUseCase {
    public suspend operator fun invoke(
        mediaId: MediaId,
        url: String,
        episodeNumber: Int,
        providerId: ProviderId,
    ): ResolutionResult
}
