package com.pilldev.zenith.provider

import com.pilldev.zenith.provider.model.CatalogContentPolicy
import com.pilldev.zenith.provider.model.FilterGroup
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.ProviderResult
import kotlinx.serialization.Serializable

public interface CatalogProvider : ZenithProvider {
    public suspend fun search(
        query: String,
        page: Int = 1,
        pageSize: Int = 20,
        filters: Map<String, String> = emptyMap(),
    ): ProviderResult<CatalogSearchResult>

    public suspend fun getDetails(
        mediaRef: MediaRef,
    ): ProviderResult<CatalogMediaDetails>

    public suspend fun getHomeSections(): ProviderResult<List<CatalogSection>>

    public suspend fun getRelated(
        mediaRef: MediaRef,
    ): ProviderResult<List<CatalogMediaItem>> = ProviderResult.Success(emptyList())

    public suspend fun getFilters(): ProviderResult<List<FilterGroup>> = ProviderResult.Success(emptyList())

    public suspend fun getContentPolicy(): ProviderResult<CatalogContentPolicy> = ProviderResult.Success(CatalogContentPolicy())

    public suspend fun getCharacter(id: Int): ProviderResult<CatalogCharacterDetails> = ProviderResult.Failure("Character details not supported by this catalog provider")

    public suspend fun getPerson(id: Int): ProviderResult<CatalogPersonDetails> = ProviderResult.Failure("Person details not supported by this catalog provider")

    public suspend fun getManga(id: Int): ProviderResult<CatalogMangaDetails> = ProviderResult.Failure("Manga details not supported by this catalog provider")
}

@Serializable
public data class CatalogSearchResult(
    val items: List<CatalogMediaItem> = emptyList(),
    val hasNextPage: Boolean = false,
)

@Serializable
public data class CatalogMediaItem(
    val mediaRef: MediaRef,
    val title: String,
    val originalTitle: String? = null,
    val posterUrl: String? = null,
    val score: Double? = null,
    val year: Int? = null,
    val totalEpisodes: Int? = null,
)

@Serializable
public data class CatalogMediaDetails(
    val mediaRef: MediaRef,
    val title: String,
    val originalTitle: String? = null,
    val description: String? = null,
    val posterUrl: String? = null,
    val bannerUrl: String? = null,
    val score: Double? = null,
    val year: Int? = null,
    val episodesCount: Int? = null,
    val genres: List<String> = emptyList(),
    val studios: List<String> = emptyList(),
    val status: String? = null,
)

@Serializable
public data class CatalogSection(
    val title: String,
    val items: List<CatalogMediaItem> = emptyList(),
)

@Serializable
public data class CatalogCharacterAnimeRole(
    val id: Int,
    val name: String,
    val russian: String? = null,
    val posterUrl: String? = null,
    val role: String? = null,
)

@Serializable
public data class CatalogCharacterSeiyuu(
    val id: Int,
    val name: String,
    val russian: String? = null,
    val imageUrl: String? = null,
)

@Serializable
public data class CatalogCharacterDetails(
    val id: Int,
    val name: String,
    val russian: String? = null,
    val imageUrl: String? = null,
    val altName: String? = null,
    val japanese: String? = null,
    val description: String? = null,
    val animes: List<CatalogCharacterAnimeRole> = emptyList(),
    val seiyuu: List<CatalogCharacterSeiyuu> = emptyList(),
)

@Serializable
public data class CatalogPersonVoiceRole(
    val characterId: Int,
    val characterName: String,
    val characterRussian: String? = null,
    val characterImageUrl: String? = null,
    val animeId: Int,
    val animeName: String,
    val animeRussian: String? = null,
    val animePosterUrl: String? = null,
)

@Serializable
public data class CatalogPersonWork(
    val animeId: Int,
    val animeName: String,
    val animeRussian: String? = null,
    val animePosterUrl: String? = null,
    val role: String? = null,
)

@Serializable
public data class CatalogPersonDetails(
    val id: Int,
    val name: String,
    val russian: String? = null,
    val imageUrl: String? = null,
    val japanese: String? = null,
    val jobTitle: String? = null,
    val birthDate: String? = null,
    val voiceRoles: List<CatalogPersonVoiceRole> = emptyList(),
    val works: List<CatalogPersonWork> = emptyList(),
)

@Serializable
public data class CatalogMangaRelatedAnime(
    val relation: String? = null,
    val anime: CatalogMediaItem? = null,
)

@Serializable
public data class CatalogMangaDetails(
    val id: Int,
    val name: String,
    val russian: String? = null,
    val imageUrl: String? = null,
    val kind: String? = null,
    val status: String? = null,
    val volumes: Int? = null,
    val chapters: Int? = null,
    val score: Double? = null,
    val description: String? = null,
    val externalUrl: String = "",
    val relatedAnime: List<CatalogMangaRelatedAnime> = emptyList(),
)
