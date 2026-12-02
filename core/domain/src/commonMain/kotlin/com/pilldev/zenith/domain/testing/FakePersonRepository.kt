package com.pilldev.zenith.domain.testing

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.Person
import com.pilldev.zenith.domain.repository.PersonRepository

public class FakePersonRepository(
    initialPersons: List<Person> = emptyList(),
) : PersonRepository {
    private val persons = initialPersons.associateBy { it.id }.toMutableMap()
    public var shouldFail: Boolean = false
    public var errorMessage: String = "Person not found"

    public fun addPerson(person: Person) {
        persons[person.id] = person
    }

    override suspend fun getPerson(id: Int): Either<DomainError, Person> {
        if (shouldFail) {
            return DomainError.NotFound(errorMessage).left()
        }
        val p = persons[id] ?: Person(id = id, name = "Person $id", russian = "Человек $id")
        return p.right()
    }
}
