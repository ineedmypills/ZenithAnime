package com.pilldev.zenith.data.repository

import com.pilldev.zenith.domain.model.Character
import com.pilldev.zenith.domain.model.CharacterAnimeRole
import com.pilldev.zenith.domain.model.CharacterSeiyuu
import com.pilldev.zenith.domain.model.Manga
import com.pilldev.zenith.domain.model.Person
import com.pilldev.zenith.domain.model.PersonVoiceRole
import com.pilldev.zenith.domain.model.PersonWork
import com.pilldev.zenith.domain.model.RelatedAnime
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.provider.CatalogCharacterDetails
import com.pilldev.zenith.provider.CatalogMangaDetails
import com.pilldev.zenith.provider.CatalogPersonDetails
import com.pilldev.zenith.provider.CatalogProvider
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import kotlinx.collections.immutable.toImmutableList

internal fun resolveOrderedCatalogProviders(
    providerRegistry: ProviderRegistry?,
    playerSettingsManager: PlayerSettingsRepository?,
): List<CatalogProvider> {
    if (providerRegistry == null) return emptyList()
    val selectedId = playerSettingsManager?.metadataProvider?.value.orEmpty()
    val selected = selectedId.takeIf(String::isNotBlank)?.let {
        providerRegistry.getCatalogProvider(ProviderId(it))
    }
    if (selected != null) return listOf(selected)
    return providerRegistry.catalogProviders()
}

internal suspend fun <T> queryCatalogProviders(
    providerRegistry: ProviderRegistry?,
    playerSettingsManager: PlayerSettingsRepository?,
    fetch: suspend (CatalogProvider) -> ProviderResult<T>,
): T? {
    for (provider in resolveOrderedCatalogProviders(providerRegistry, playerSettingsManager)) {
        when (val result = fetch(provider)) {
            is ProviderResult.Success -> return result.data
            else -> continue
        }
    }
    return null
}

internal fun CatalogCharacterDetails.toDomain(): Character =
    Character(
        id = id,
        name = name,
        russian = russian,
        imageUrl = imageUrl,
        altName = altName,
        japanese = japanese,
        description = description,
        animes = animes
            .map { role ->
                CharacterAnimeRole(
                    id = role.id,
                    name = role.name,
                    russian = role.russian,
                    posterUrl = role.posterUrl,
                    role = role.role,
                )
            }.toImmutableList(),
        seiyuu = seiyuu
            .map { actor ->
                CharacterSeiyuu(
                    id = actor.id,
                    name = actor.name,
                    russian = actor.russian,
                    imageUrl = actor.imageUrl,
                )
            }.toImmutableList(),
    )

internal fun CatalogPersonDetails.toDomain(): Person =
    Person(
        id = id,
        name = name,
        russian = russian,
        imageUrl = imageUrl,
        japanese = japanese,
        jobTitle = jobTitle,
        birthDate = birthDate,
        voiceRoles = voiceRoles
            .map { role ->
                PersonVoiceRole(
                    characterId = role.characterId,
                    characterName = role.characterName,
                    characterRussian = role.characterRussian,
                    characterImageUrl = role.characterImageUrl,
                    animeId = role.animeId,
                    animeName = role.animeName,
                    animeRussian = role.animeRussian,
                    animePosterUrl = role.animePosterUrl,
                )
            }.toImmutableList(),
        works = works
            .map { work ->
                PersonWork(
                    animeId = work.animeId,
                    animeName = work.animeName,
                    animeRussian = work.animeRussian,
                    animePosterUrl = work.animePosterUrl,
                    role = work.role,
                )
            }.toImmutableList(),
    )

internal fun CatalogMangaDetails.toDomain(sourceProviderId: ProviderId? = null): Manga =
    Manga(
        id = id,
        name = name,
        russian = russian,
        imageUrl = imageUrl,
        kind = kind,
        status = status,
        volumes = volumes,
        chapters = chapters,
        score = score,
        description = description,
        externalUrl = externalUrl,
        relatedAnime = relatedAnime
            .mapNotNull { rel ->
                val anime = rel.anime?.toAnime(sourceProviderId) ?: return@mapNotNull null
                RelatedAnime(
                    relation = rel.relation.orEmpty(),
                    relationRussian = rel.relation.orEmpty(),
                    anime = anime,
                )
            }.toImmutableList(),
    )
