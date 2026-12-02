package com.pilldev.zenith.data.model

import com.pilldev.zenith.domain.model.AnimeImage
import com.pilldev.zenith.domain.model.Manga
import com.pilldev.zenith.domain.model.RelatedAnime
import kotlinx.collections.immutable.ImmutableList
import kotlinx.serialization.Serializable

@Serializable
public data class MangaDto(
    val id: Int = 0,
    val name: String = "",
    val russian: String? = null,
    val image: AnimeImage? = null,
    val url: String? = null,
    val kind: String? = null,
    val status: String? = null,
    val volumes: Int? = null,
    val chapters: Int? = null,
    val score: String? = null,
    val description: String? = null,
)

public fun MangaDto.toDomain(relatedAnime: ImmutableList<RelatedAnime>): Manga {
    val img = image?.original ?: image?.preview
    val resolvedImg = img?.takeIf { it.startsWith("http") }
    val fullUrl = url?.takeIf { it.startsWith("http") } ?: ""
    return Manga(
        id = id,
        name = name,
        russian = russian,
        imageUrl = resolvedImg,
        kind = kind,
        status = status,
        volumes = volumes,
        chapters = chapters,
        score = score?.toDoubleOrNull(),
        description = description,
        externalUrl = fullUrl,
        relatedAnime = relatedAnime,
    )
}
