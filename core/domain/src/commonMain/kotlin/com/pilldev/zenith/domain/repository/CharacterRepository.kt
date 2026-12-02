package com.pilldev.zenith.domain.repository

import arrow.core.Either
import com.pilldev.zenith.domain.model.Character
import com.pilldev.zenith.domain.model.DomainError

public interface CharacterRepository {
    public suspend fun getCharacter(id: Int): Either<DomainError, Character>
}
