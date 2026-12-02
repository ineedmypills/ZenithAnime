package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.BookmarkEntity
import com.pilldev.zenith.data.torrent.TorrentResult
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.domain.model.Genre
import com.pilldev.zenith.domain.model.RelatedAnime
import com.pilldev.zenith.domain.model.Studio
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.provider.CatalogMediaDetails
import com.pilldev.zenith.provider.CatalogMediaItem
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.serialization.json.Json
import kotlin.math.absoluteValue

internal const val SOURCE_CATALOG_PROVIDER_KEY: String = "zenith:source"

internal fun Anime.sourceCatalogProviderId(): String? = mediaRef.externalIds[ProviderId(SOURCE_CATALOG_PROVIDER_KEY)]?.takeIf { it.isNotBlank() }

private fun MediaRef.withSourceProvider(providerId: ProviderId?): MediaRef =
    if (providerId == null) {
        this
    } else {
        copy(externalIds = externalIds + (ProviderId(SOURCE_CATALOG_PROVIDER_KEY) to providerId.value))
    }

internal fun BookmarkEntity.toBookmarkItem(json: Json): Pair<Int, BookmarkItem>? =
    try {
        val anime = json.decodeFromString<Anime>(animeJson)
        anime.id to BookmarkItem(anime = anime, status = status, updatedAt = timestamp)
    } catch (_: Exception) {
        null
    }

internal fun List<RelatedAnime>.filterValidRelated(): List<RelatedAnime> =
    filter { it.anime != null }.map {
        RelatedAnime(
            relation = it.relation,
            relationRussian = it.relationRussian,
            anime = it.anime,
        )
    }

internal fun TorrentResult.toVideoSource(totalAnimeEpisodes: Int = 0): VideoSource {
    val parsed = com.pilldev.zenith.domain.model.TorrentTitleParser
        .parse(title)
    val epStart = parsed.episode ?: 1
    val epEnd = parsed.episodeEnd ?: if (parsed.isBatch && totalAnimeEpisodes > 0) totalAnimeEpisodes else epStart
    val eps = if (epEnd >= epStart) {
        (epStart..epEnd).map { epNum ->
            EpisodeSource(number = epNum, url = magnetUri ?: "")
        }
    } else {
        listOf(EpisodeSource(number = epStart, url = magnetUri ?: ""))
    }

    return VideoSource(
        name = title,
        translationName = translationName.ifBlank { parsed.releaseGroup.orEmpty() },
        translationType = translationType,
        providerId = ProviderId("torrent"),
        episodes = eps,
        tracker = trackerName,
        infoHash = infoHash,
        size = size,
        seeders = seeders,
        tags = tags,
        quality = quality.ifBlank { parsed.normalizedQuality },
    )
}

internal fun CatalogMediaItem.toAnime(sourceProviderId: ProviderId? = null): Anime {
    val numericId = mediaRef.id.value
        .filter { it.isDigit() }
        .toIntOrNull()
        ?: mediaRef.id.value
            .hashCode()
            .absoluteValue
    val malId = mediaRef.externalIds[ProviderId("mal")]?.toIntOrNull()
    return Anime(
        id = numericId,
        malId = malId,
        name = originalTitle ?: title,
        russian = title,
        score = score?.toString(),
        episodes = totalEpisodes ?: 0,
        mediaRef = mediaRef.withSourceProvider(sourceProviderId),
        posterUrl = posterUrl,
    )
}

internal fun CatalogMediaDetails.toAnime(sourceProviderId: ProviderId? = null): Anime {
    val numericId = mediaRef.id.value
        .filter { it.isDigit() }
        .toIntOrNull()
        ?: mediaRef.id.value
            .hashCode()
            .absoluteValue
    val malId = mediaRef.externalIds[ProviderId("mal")]?.toIntOrNull()
    return Anime(
        id = numericId,
        malId = malId,
        name = originalTitle ?: title,
        russian = title,
        score = score?.toString(),
        episodes = episodesCount ?: 0,
        status = status,
        description = description,
        genres = genres.mapIndexed { index, name -> Genre(id = index + 1, name = name, russian = name) },
        studios = studios.mapIndexed { index, name -> Studio(id = index + 1, name = name) },
        mediaRef = mediaRef.withSourceProvider(sourceProviderId),
        posterUrl = posterUrl,
        bannerUrl = bannerUrl,
    )
}
