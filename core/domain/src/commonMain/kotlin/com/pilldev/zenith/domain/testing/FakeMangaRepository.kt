package com.pilldev.zenith.domain.testing

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.Manga
import com.pilldev.zenith.domain.repository.MangaRepository

public class FakeMangaRepository(
    initialMangas: List<Manga> = emptyList(),
) : MangaRepository {
    private val mangas = initialMangas.associateBy { it.id }.toMutableMap()
    public var shouldFail: Boolean = false
    public var errorMessage: String = "Manga not found"

    public fun addManga(manga: Manga) {
        mangas[manga.id] = manga
    }

    override suspend fun getManga(id: Int): Either<DomainError, Manga> {
        if (shouldFail) {
            return DomainError.NotFound(errorMessage).left()
        }
        val item = mangas[id] ?: Manga(id = id, name = "Manga $id", russian = "Манга $id")
        return item.right()
    }
}
