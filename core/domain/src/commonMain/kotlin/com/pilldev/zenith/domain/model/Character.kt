package com.pilldev.zenith.domain.model

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable

@Serializable
public data class Character(
    val id: Int,
    val name: String,
    val russian: String? = null,
    val imageUrl: String? = null,
    val altName: String? = null,
    val japanese: String? = null,
    val description: String? = null,
    val animes: ImmutableList<CharacterAnimeRole> = persistentListOf(),
    val seiyuu: ImmutableList<CharacterSeiyuu> = persistentListOf(),
)

@Serializable
public data class CharacterAnimeRole(
    val id: Int,
    val name: String,
    val russian: String? = null,
    val posterUrl: String? = null,
    val role: String? = null,
)

@Serializable
public data class CharacterSeiyuu(
    val id: Int,
    val name: String,
    val russian: String? = null,
    val imageUrl: String? = null,
)
