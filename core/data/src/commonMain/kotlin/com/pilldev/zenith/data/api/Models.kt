package com.pilldev.zenith.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class TokenResponse(
    @SerialName("access_token") val accessToken: String = "",
    @SerialName("token_type") val tokenType: String = "",
    @SerialName("expires_in") val expiresIn: Long = 0,
    @SerialName("refresh_token") val refreshToken: String? = null,
    val scope: String = "",
)

@Serializable
data class User(
    val id: Int = 0,
    val nickname: String = "",
    val image: UserImage? = null,
)

@Serializable
data class UserImage(
    val x160: String? = null,
)

@Serializable
data class AnimeRate(
    val id: Int = 0,
    val score: Int = 0,
    val status: String = "planned",
    val episodes: Int? = null,
    val anime: com.pilldev.zenith.domain.model.Anime? = null,
)

@Serializable
data class RelatedAnime(
    val relation: String = "",
    @SerialName("relation_russian") val relationRussian: String = "",
    val anime: com.pilldev.zenith.domain.model.Anime? = null,
    val manga: JsonElement? = null,
)
