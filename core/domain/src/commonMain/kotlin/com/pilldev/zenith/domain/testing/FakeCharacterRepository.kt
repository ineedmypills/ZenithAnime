package com.pilldev.zenith.domain.testing

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.pilldev.zenith.domain.model.Character
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.repository.CharacterRepository

public class FakeCharacterRepository(
    initialCharacters: List<Character> = emptyList(),
) : CharacterRepository {
    private val characters = initialCharacters.associateBy { it.id }.toMutableMap()
    public var shouldFail: Boolean = false
    public var errorMessage: String = "Character not found"

    public fun addCharacter(character: Character) {
        characters[character.id] = character
    }

    override suspend fun getCharacter(id: Int): Either<DomainError, Character> {
        if (shouldFail) {
            return DomainError.NotFound(errorMessage).left()
        }
        val char = characters[id] ?: Character(id = id, name = "Character $id", russian = "Персонаж $id")
        return char.right()
    }
}
