package com.pilldev.zenith.domain.repository

import arrow.core.Either
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.Manga

public interface MangaRepository {
    public suspend fun getManga(id: Int): Either<DomainError, Manga>
}
