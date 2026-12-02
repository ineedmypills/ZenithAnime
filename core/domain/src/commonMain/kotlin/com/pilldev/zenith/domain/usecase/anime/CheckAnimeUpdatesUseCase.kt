package com.pilldev.zenith.domain.usecase.anime

import com.pilldev.zenith.domain.model.AnimeUpdateEvent

public interface CheckAnimeUpdatesUseCase {
    public suspend operator fun invoke(): List<AnimeUpdateEvent>
}
