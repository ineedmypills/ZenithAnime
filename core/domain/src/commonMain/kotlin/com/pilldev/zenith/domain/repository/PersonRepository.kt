package com.pilldev.zenith.domain.repository

import arrow.core.Either
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.Person

public interface PersonRepository {
    public suspend fun getPerson(id: Int): Either<DomainError, Person>
}
