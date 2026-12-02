package com.pilldev.zenith.data.model

import com.pilldev.zenith.domain.model.AnimeImage
import com.pilldev.zenith.domain.model.Person
import com.pilldev.zenith.domain.model.PersonVoiceRole
import com.pilldev.zenith.domain.model.PersonWork
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class PersonDto(
    val id: Int = 0,
    val name: String = "",
    val russian: String? = null,
    val image: AnimeImage? = null,
    val url: String? = null,
    val japanese: String? = null,
    @SerialName("job_title") val jobTitle: String? = null,
    @SerialName("birth_on") val birthOn: PersonBirthDateDto? = null,
    val roles: List<PersonRoleItemDto> = emptyList(),
    val works: List<PersonWorkItemDto> = emptyList(),
)

@Serializable
public data class PersonBirthDateDto(
    val year: Int? = null,
    val month: Int? = null,
    val day: Int? = null,
)

@Serializable
public data class PersonRoleItemDto(
    val characters: List<CharacterPersonDto> = emptyList(),
    val animes: List<CharacterAnimeDto> = emptyList(),
)

@Serializable
public data class PersonWorkItemDto(
    val anime: CharacterAnimeDto? = null,
    val role: String? = null,
)

public fun PersonDto.toDomain(): Person {
    val img = image?.original ?: image?.preview
    val resolvedImg = img?.takeIf { it.startsWith("http") }

    val formattedBirthDate = birthOn?.let { b ->
        if (b.year != null && b.month != null && b.day != null) {
            "${b.day.toString().padStart(2, '0')}.${b.month.toString().padStart(2, '0')}.${b.year}"
        } else {
            null
        }
    }

    val voiceRoles = roles
        .flatMap { r ->
            val character = r.characters.firstOrNull()
            val anime = r.animes.firstOrNull()
            if (character != null && anime != null) {
                val charImg = character.image?.original ?: character.image?.preview
                val resolvedCharImg = charImg?.takeIf { it.startsWith("http") }
                val animeImg = anime.image?.original ?: anime.image?.preview
                val resolvedAnimeImg = animeImg?.takeIf { it.startsWith("http") }
                listOf(
                    PersonVoiceRole(
                        characterId = character.id,
                        characterName = character.name,
                        characterRussian = character.russian,
                        characterImageUrl = resolvedCharImg,
                        animeId = anime.id,
                        animeName = anime.name,
                        animeRussian = anime.russian,
                        animePosterUrl = resolvedAnimeImg,
                    )
                )
            } else {
                emptyList()
            }
        }.toImmutableList()

    val worksList = works
        .mapNotNull { w ->
            w.anime?.let { a ->
                val aImg = a.image?.original ?: a.image?.preview
                val resolvedAImg = aImg?.takeIf { it.startsWith("http") }
                PersonWork(
                    animeId = a.id,
                    animeName = a.name,
                    animeRussian = a.russian,
                    animePosterUrl = resolvedAImg,
                    role = w.role,
                )
            }
        }.toImmutableList()

    return Person(
        id = id,
        name = name,
        russian = russian,
        imageUrl = resolvedImg,
        japanese = japanese,
        jobTitle = jobTitle,
        birthDate = formattedBirthDate,
        voiceRoles = voiceRoles,
        works = worksList,
    )
}
