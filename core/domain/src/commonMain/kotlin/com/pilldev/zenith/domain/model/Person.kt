package com.pilldev.zenith.domain.model

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable

@Serializable
public data class Person(
    val id: Int,
    val name: String,
    val russian: String? = null,
    val imageUrl: String? = null,
    val japanese: String? = null,
    val jobTitle: String? = null,
    val birthDate: String? = null,
    val voiceRoles: ImmutableList<PersonVoiceRole> = persistentListOf(),
    val works: ImmutableList<PersonWork> = persistentListOf(),
)

@Serializable
public data class PersonVoiceRole(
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
public data class PersonWork(
    val animeId: Int,
    val animeName: String,
    val animeRussian: String? = null,
    val animePosterUrl: String? = null,
    val role: String? = null,
)
