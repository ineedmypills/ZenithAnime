package com.pilldev.zenith.data.model

import com.pilldev.zenith.domain.model.AnimeImage
import com.pilldev.zenith.domain.model.Character
import com.pilldev.zenith.domain.model.CharacterAnimeRole
import com.pilldev.zenith.domain.model.CharacterSeiyuu
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.Serializable

@Serializable
public data class CharacterDto(
    val id: Int = 0,
    val name: String = "",
    val russian: String? = null,
    val image: AnimeImage? = null,
    val url: String? = null,
    val altname: String? = null,
    val japanese: String? = null,
    val description: String? = null,
    val animes: List<CharacterAnimeDto> = emptyList(),
    val seyu: List<CharacterPersonDto> = emptyList(),
)

@Serializable
public data class CharacterAnimeDto(
    val id: Int = 0,
    val name: String = "",
    val russian: String? = null,
    val image: AnimeImage? = null,
    val role: String? = null,
    val roles: List<String> = emptyList(),
)

@Serializable
public data class CharacterPersonDto(
    val id: Int = 0,
    val name: String = "",
    val russian: String? = null,
    val image: AnimeImage? = null,
)

public fun CharacterDto.toDomain(): Character {
    val img = image?.original ?: image?.preview
    val resolvedImg = img?.takeIf { it.startsWith("http") }
    return Character(
        id = id,
        name = name,
        russian = russian,
        imageUrl = resolvedImg,
        altName = altname,
        japanese = japanese,
        description = description,
        animes = animes
            .map { a ->
                val aImg = a.image?.original ?: a.image?.preview
                val resolvedAImg = aImg?.takeIf { it.startsWith("http") }
                CharacterAnimeRole(
                    id = a.id,
                    name = a.name,
                    russian = a.russian,
                    posterUrl = resolvedAImg,
                    role = a.role ?: a.roles.firstOrNull(),
                )
            }.toImmutableList(),
        seiyuu = seyu
            .map { s ->
                val sImg = s.image?.original ?: s.image?.preview
                val resolvedSImg = sImg?.takeIf { it.startsWith("http") }
                CharacterSeiyuu(
                    id = s.id,
                    name = s.name,
                    russian = s.russian,
                    imageUrl = resolvedSImg,
                )
            }.toImmutableList(),
    )
}
