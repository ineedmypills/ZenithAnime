package com.pilldev.zenith.domain.model

import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Anime(
    val id: Int = 0,
    @SerialName("mal_id") val malId: Int? = null,
    val name: String = "",
    val russian: String? = null,
    val image: AnimeImage? = null,
    val poster: GraphQLPoster? = null,
    val kind: String? = null,
    val status: String? = null,
    @Serializable(with = FlexibleStringSerializer::class) val score: String? = null,
    val episodes: Int = 0,
    @SerialName("episodes_aired") val episodesAired: Int? = null,
    val rating: String? = null,
    val description: String? = null,
    val genres: List<Genre>? = null,
    val studios: List<Studio>? = null,
    val mediaRef: MediaRef =
        MediaRef(
            id = MediaId(id.toString()),
            title = name,
            alternateTitles = listOfNotNull(russian),
        ),
    val posterUrl: String? = null,
    val bannerUrl: String? = null,
) {
    val mediaId: MediaId get() = mediaRef.id

    val displayPoster: String? get() =
        posterUrl ?: (poster?.originalUrl ?: image?.original)?.takeIf { it.startsWith("http") }

    val displayPreview: String? get() =
        posterUrl ?: (poster?.previewUrl ?: image?.preview)?.takeIf { it.startsWith("http") }

    val russianTitle: String? get() = russian ?: name
    val englishTitle: String? get() = name
}

@Serializable
public data class GraphQLPoster(
    val originalUrl: String? = null,
    val previewUrl: String? = null,
)

@Serializable
public data class AnimeImage(
    val original: String? = null,
    val preview: String? = null,
    val x160: String? = null,
    val x148: String? = null,
    val x80: String? = null,
    val x48: String? = null,
)

@Serializable
public data class Genre(
    val id: Int = 0,
    val name: String = "",
    val russian: String? = null,
    val kind: String? = null,
)

@Serializable
public data class Studio(
    val id: Int = 0,
    val name: String = "",
    val filteredName: String? = null,
    val image: String? = null,
)

@Serializable
public data class ExternalLink(
    val id: Int? = null,
    val kind: String = "",
    val url: String = "",
)
