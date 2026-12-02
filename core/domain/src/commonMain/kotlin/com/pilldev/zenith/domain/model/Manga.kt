package com.pilldev.zenith.domain.model

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable

@Serializable
public data class Manga(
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
    val relatedAnime: ImmutableList<RelatedAnime> = persistentListOf(),
)
