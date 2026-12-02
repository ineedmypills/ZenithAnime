package com.pilldev.zenith.domain.model

import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline

/**
 * Strongly-typed domain identifier for Anime.
 * Prevents accidental cross-assignment with other numeric identifiers at compile time.
 */
@JvmInline
@Serializable
public value class AnimeId(
    public val value: Int
) {
    override fun toString(): String = value.toString()
}

/**
 * Strongly-typed domain identifier for Episode numbers.
 */
@JvmInline
@Serializable
public value class EpisodeNumber(
    public val value: Int
) {
    override fun toString(): String = value.toString()
}

/**
 * Strongly-typed domain identifier for Characters.
 */
@JvmInline
@Serializable
public value class CharacterId(
    public val value: Int
) {
    override fun toString(): String = value.toString()
}

/**
 * Strongly-typed domain identifier for Persons / Authors / Voice Actors.
 */
@JvmInline
@Serializable
public value class PersonId(
    public val value: Int
) {
    override fun toString(): String = value.toString()
}

/**
 * Strongly-typed domain identifier for Manga.
 */
@JvmInline
@Serializable
public value class MangaId(
    public val value: Int
) {
    override fun toString(): String = value.toString()
}
