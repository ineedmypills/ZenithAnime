package com.pilldev.zenith.domain.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DomainModelsTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun anime_displayPoster_prefersGraphQLPosterOriginalUrl() {
        val anime =
            Anime(
                id = 54856,
                name = "Horimiya: Piece",
                poster = GraphQLPoster(originalUrl = "https://example.com/original.jpg"),
                image = AnimeImage(original = "/system/animes/original/54856.jpg"),
            )

        assertEquals("https://example.com/original.jpg", anime.displayPoster)
    }

    @Test
    fun anime_displayPoster_ignoresRelativeAnimeImageWithoutHttpScheme() {
        val anime =
            Anime(
                id = 54856,
                name = "Horimiya: Piece",
                poster = null,
                image = AnimeImage(original = "/system/animes/original/54856.jpg"),
            )

        assertEquals(null, anime.displayPoster)
    }

    @Test
    fun anime_displayPoster_keepsAbsoluteHttpUrlForAnimeImage() {
        val anime =
            Anime(
                id = 54856,
                name = "Horimiya: Piece",
                poster = null,
                image = AnimeImage(original = "https://custom.host/image.jpg"),
            )

        assertEquals("https://custom.host/image.jpg", anime.displayPoster)
    }

    @Test
    fun anime_displayPoster_returnsNullWhenNoPosterOrImage() {
        val anime = Anime(id = 1, name = "Test")

        assertNull(anime.displayPoster)
        assertNull(anime.displayPreview)
    }

    @Test
    fun anime_displayPreview_prefersGraphQLPosterPreviewUrl() {
        val anime =
            Anime(
                id = 54856,
                name = "Horimiya: Piece",
                poster = GraphQLPoster(previewUrl = "https://example.com/preview.jpg"),
                image = AnimeImage(preview = "/system/animes/preview/54856.jpg"),
            )

        assertEquals("https://example.com/preview.jpg", anime.displayPreview)
    }

    @Test
    fun anime_displayPreview_ignoresRelativeAnimeImagePreviewWithoutHttpScheme() {
        val anime =
            Anime(
                id = 54856,
                name = "Horimiya: Piece",
                poster = null,
                image = AnimeImage(preview = "/system/animes/preview/54856.jpg"),
            )

        assertEquals(null, anime.displayPreview)
    }

    @Test
    fun anime_serialization_deserialization_roundTrip() {
        val anime =
            Anime(
                id = 54856,
                malId = 54856,
                name = "Horimiya: Piece",
                russian = "Хоримия: Кусочек",
                score = "8.24",
                episodes = 13,
                episodesAired = 13,
                genres = listOf(Genre(id = 1, name = "Comedy", russian = "Комедия")),
                studios = listOf(Studio(id = 1, name = "CloverWorks")),
            )

        val jsonString = json.encodeToString(Anime.serializer(), anime)
        val decodedAnime = json.decodeFromString(Anime.serializer(), jsonString)

        assertEquals(anime, decodedAnime)
        assertEquals(13, decodedAnime.episodes)
        assertEquals("Хоримия: Кусочек", decodedAnime.russian)
    }

    @Test
    fun bookmarkItem_serialization_deserialization_roundTrip() {
        val anime = Anime(id = 54856, name = "Horimiya: Piece", russian = "Хоримия: Кусочек")
        val bookmark = BookmarkItem(anime = anime, status = "watching", updatedAt = 1700000000000L)

        val jsonString = json.encodeToString(BookmarkItem.serializer(), bookmark)
        val decodedBookmark = json.decodeFromString(BookmarkItem.serializer(), jsonString)

        assertEquals(bookmark, decodedBookmark)
        assertEquals("watching", decodedBookmark.status)
        assertEquals(1700000000000L, decodedBookmark.updatedAt)
    }

    @Test
    fun homeDataResult_serialization_deserialization_roundTrip() {
        val anime = Anime(id = 54856, name = "Horimiya: Piece")
        val result = HomeDataResult(trending = listOf(anime), seasonal = listOf(anime))

        val jsonString = json.encodeToString(HomeDataResult.serializer(), result)
        val decodedResult = json.decodeFromString(HomeDataResult.serializer(), jsonString)

        assertEquals(1, decodedResult.trending.size)
        assertEquals(54856, decodedResult.trending.first().id)
        assertEquals(1, decodedResult.seasonal.size)
    }

    @Test
    fun domainIdentifiers_valueClasses_preserveValuesAndSerialization() {
        val animeId = AnimeId(54856)
        val episodeNum = EpisodeNumber(12)

        assertEquals(54856, animeId.value)
        assertEquals("54856", animeId.toString())
        assertEquals(12, episodeNum.value)
        assertEquals("12", episodeNum.toString())

        val encodedId = json.encodeToString(AnimeId.serializer(), animeId)
        val decodedId = json.decodeFromString(AnimeId.serializer(), encodedId)
        assertEquals(animeId, decodedId)
    }

    @Test
    fun lceState_transitionsAndHelpers_behaveExhaustively() {
        val loading: LceState<String> = LceState.Loading
        org.junit.Assert.assertTrue(loading.isLoading)
        org.junit.Assert.assertFalse(loading.isError)
        assertNull(loading.contentOrNull)

        val content: LceState<String> = LceState.Content("Bocchi the Rock!")
        org.junit.Assert.assertFalse(content.isLoading)
        org.junit.Assert.assertFalse(content.isError)
        assertEquals("Bocchi the Rock!", content.contentOrNull)

        val error: LceState<String> = LceState.Error(DomainError.NotFound("Anime not found"))
        org.junit.Assert.assertFalse(error.isLoading)
        org.junit.Assert.assertTrue(error.isError)
        assertNull(error.contentOrNull)
        assertEquals("Anime not found", (error as LceState.Error).error.message)
    }
}
