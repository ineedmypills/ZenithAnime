package com.pilldev.zenith.data.usecase.anime

import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.local.BookmarkEntity
import com.pilldev.zenith.data.local.dao.ZenithBookmarkDao
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.data.notification.AppNotificationManager
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.AnimeUpdateEvent
import com.pilldev.zenith.domain.model.BookmarkStatus
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.AuthRepository
import com.pilldev.zenith.domain.repository.NotificationSettingsRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.usecase.anime.CheckAnimeUpdatesUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import me.tatarka.inject.annotations.Inject
import kotlin.time.Duration.Companion.milliseconds

@AppScope
public class DefaultCheckAnimeUpdatesUseCase
    @Inject
    constructor(
        private val bookmarkDao: ZenithBookmarkDao,
        private val settingsDao: ZenithSettingsDao,
        private val authRepository: AuthRepository,
        private val playerSettingsRepository: PlayerSettingsRepository,
        private val animeRepository: AnimeRepository,
        private val notificationSettingsRepository: NotificationSettingsRepository,
        private val updateNotificationManager: AppNotificationManager,
        private val appDispatchers: AppDispatchers,
        private val json: Json,
    ) : CheckAnimeUpdatesUseCase {
        private val logger = Logger.withTag("CheckAnimeUpdates")

        override suspend operator fun invoke(): List<AnimeUpdateEvent> =
            withContext(appDispatchers.io) {
                if (!notificationSettingsRepository.notificationsEnabled.value) {
                    logger.d { "Notifications are globally disabled in settings. Skipping check." }
                    return@withContext emptyList()
                }

                val bookmarkEntities = runCatching { bookmarkDao.getAllBookmarks().first() }.getOrElse { emptyList() }
                if (bookmarkEntities.isEmpty()) {
                    logger.d { "No bookmarks found to check." }
                    return@withContext emptyList()
                }

                val events = mutableListOf<AnimeUpdateEvent>()

                if (notificationSettingsRepository.notifyNewEpisodes.value) {
                    val episodeEvents = checkNewEpisodes(bookmarkEntities)
                    events.addAll(episodeEvents)
                }

                if (notificationSettingsRepository.notifyNewSeasons.value) {
                    val seasonEvents = checkNewSeasons(bookmarkEntities)
                    events.addAll(seasonEvents)
                }

                logger.i { "Update check completed. Generated ${events.size} events." }
                events
            }

        private suspend fun checkNewEpisodes(
            bookmarkEntities: List<BookmarkEntity>,
        ): List<AnimeUpdateEvent.NewEpisode> {
            val events = mutableListOf<AnimeUpdateEvent.NewEpisode>()
            val candidates =
                bookmarkEntities.filter {
                    val s = it.status.lowercase()
                    s == BookmarkStatus.WATCHING.key || s == BookmarkStatus.PLANNED.key
                }

            for (entity in candidates) {
                val animeId = entity.mediaId.toIntOrNull() ?: continue
                val cachedAnime = runCatching { json.decodeFromString<Anime>(entity.animeJson) }.getOrNull() ?: continue
                delay(200.milliseconds)

                val details = runCatching { animeRepository.getAnimeDetails(animeId) }.getOrNull() ?: cachedAnime
                if (!details.status.equals("ongoing", ignoreCase = true)) continue

                val currentAired = details.episodesAired ?: details.episodes
                if (currentAired <= 0) continue

                val lastNotified = settingsDao.getInt(KEY_NOTIF_EPISODE_PREFIX + animeId, 0)
                if (currentAired <= lastNotified) continue

                val preferredVo = authRepository.getLastVoiceover(animeId)
                val sourcesResult =
                    runCatching {
                        animeRepository.getSources(animeId, details.name, details.russian)
                    }.getOrNull()

                val sources = sourcesResult?.sources ?: emptyList()
                val matchingPlayer =
                    if (!preferredVo.isNullOrBlank()) {
                        sources.firstOrNull { src ->
                            val matchesVo =
                                src.translationName.contains(preferredVo, ignoreCase = true) ||
                                    src.name.contains(preferredVo, ignoreCase = true)
                            matchesVo && src.episodes.any { it.number == currentAired }
                        }
                    } else {
                        sources.firstOrNull { src -> src.episodes.any { it.number == currentAired } }
                    }

                if (matchingPlayer != null || sources.isEmpty()) {
                    val resolvedVoiceover =
                        preferredVo?.ifBlank { null }
                            ?: matchingPlayer?.translationName?.ifBlank { null }
                            ?: matchingPlayer?.name?.ifBlank { null }
                            ?: "Оригинал / Озвучка"

                    val lastWatched = playerSettingsRepository.getLastWatchedEpisode(animeId) ?: 0
                    val resumeEp = if (lastWatched > 0) lastWatched + 1 else 1

                    val event =
                        AnimeUpdateEvent.NewEpisode(
                            anime = details,
                            episodeNumber = currentAired,
                            voiceover = resolvedVoiceover,
                            resumeEpisode = resumeEp,
                        )
                    events.add(event)
                    updateNotificationManager.showNewEpisodeNotification(event)
                    settingsDao.putInt(KEY_NOTIF_EPISODE_PREFIX + animeId, currentAired)
                }
            }

            return events
        }

        private suspend fun checkNewSeasons(
            bookmarkEntities: List<BookmarkEntity>,
        ): List<AnimeUpdateEvent.NewSeason> {
            val events = mutableListOf<AnimeUpdateEvent.NewSeason>()
            val candidates =
                bookmarkEntities.filter {
                    !it.status.equals(BookmarkStatus.DROPPED.key, ignoreCase = true)
                }
            val existingIds = bookmarkEntities.mapNotNull { it.mediaId.toIntOrNull() }.toSet()

            for (entity in candidates) {
                val animeId = entity.mediaId.toIntOrNull() ?: continue
                val parentAnime = runCatching { json.decodeFromString<Anime>(entity.animeJson) }.getOrNull() ?: continue
                delay(200.milliseconds)

                val relatedList = runCatching { animeRepository.getRelatedAnimes(animeId) }.getOrElse { emptyList() }
                val sequels =
                    relatedList.filter { rel ->
                        rel.relation.equals("sequel", ignoreCase = true) ||
                            rel.relationRussian.contains("Продолжение", ignoreCase = true)
                    }

                for (rel in sequels) {
                    val sequel = rel.anime ?: continue
                    if (sequel.id <= 0 || existingIds.contains(sequel.id)) continue

                    val isAiring =
                        sequel.status.equals("ongoing", ignoreCase = true) ||
                            sequel.status.equals("released", ignoreCase = true)

                    val keyAiring = "${KEY_NOTIF_SEASON_PREFIX}${sequel.id}_airing"
                    val keyAnons = "${KEY_NOTIF_SEASON_PREFIX}${sequel.id}_anons"

                    if (isAiring) {
                        val alreadyNotifiedAiring = settingsDao.getBoolean(keyAiring, false)
                        if (!alreadyNotifiedAiring) {
                            val event = AnimeUpdateEvent.NewSeason(parentAnime, sequel, isAiring = true)
                            events.add(event)
                            updateNotificationManager.showNewSeasonNotification(event)
                            settingsDao.putBoolean(keyAiring, true)
                        }
                    } else {
                        val alreadyNotifiedAnons = settingsDao.getBoolean(keyAnons, false)
                        if (!alreadyNotifiedAnons) {
                            val event = AnimeUpdateEvent.NewSeason(parentAnime, sequel, isAiring = false)
                            events.add(event)
                            updateNotificationManager.showNewSeasonNotification(event)
                            settingsDao.putBoolean(keyAnons, true)
                        }
                    }
                }
            }

            return events
        }

        public companion object {
            public const val KEY_NOTIF_EPISODE_PREFIX: String = "notif_last_ep_"
            public const val KEY_NOTIF_SEASON_PREFIX: String = "notif_seq_"
        }
    }
