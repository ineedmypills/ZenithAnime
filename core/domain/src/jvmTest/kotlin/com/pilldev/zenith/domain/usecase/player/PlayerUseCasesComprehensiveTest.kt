package com.pilldev.zenith.domain.usecase.player

import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.domain.model.TranslationType
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerUseCasesComprehensiveTest {
    private fun createDispatchers(dispatcher: kotlinx.coroutines.test.TestDispatcher): AppDispatchers =
        object : AppDispatchers {
            override val main = dispatcher
            override val io = dispatcher
            override val default = dispatcher
            override val unconfined = dispatcher
        }

    private val playerSettingsRepository = FakePlayerSettingsRepository()
    private val canonicalDubbing = "Crunchyroll"

    @Test
    fun groupSources_filterGarbagePlayersFalse_groupsAllSources() =
        runTest {
            val appDispatchers = createDispatchers(UnconfinedTestDispatcher(testScheduler))
            playerSettingsRepository.setFilterGarbagePlayers(false)

            val useCase = GroupSourcesUseCase(playerSettingsRepository, appDispatchers)

            val sources =
                listOf(
                    VideoSource(
                        name = "ProviderA",
                        translationName = canonicalDubbing,
                        translationType = TranslationType.VO,
                        providerId = ProviderId("provider_a"),
                        episodes = listOf(EpisodeSource(number = 1, url = "https://example.com/ep1")),
                    ),
                )

            val groups =
                useCase(
                    sources = sources,
                    kind = "tv",
                    status = "released",
                    totalEpisodes = 13,
                    episodesAired = 13,
                )

            assertEquals(1, groups.size)
            assertEquals(canonicalDubbing, groups.first().name)
            assertEquals(TranslationType.VO, groups.first().type)
            assertEquals(1, groups.first().players.size)
        }

    @Test
    fun groupSources_filterGarbagePlayersTrue_filtersIncompletePlayers() =
        runTest {
            val appDispatchers = createDispatchers(UnconfinedTestDispatcher(testScheduler))
            playerSettingsRepository.setFilterGarbagePlayers(true)

            val useCase = GroupSourcesUseCase(playerSettingsRepository, appDispatchers)

            val completeSource =
                VideoSource(
                    name = "ProviderA",
                    translationName = canonicalDubbing,
                    translationType = TranslationType.VO,
                    providerId = ProviderId("provider_a"),
                    episodes = List(13) { EpisodeSource(number = it + 1, url = "https://example.com/ep${it + 1}") },
                )
            val incompleteSource =
                VideoSource(
                    name = "Incomplete",
                    translationName = "Incomplete Voice",
                    translationType = TranslationType.VO,
                    providerId = ProviderId("provider_a"),
                    episodes = listOf(EpisodeSource(number = 1, url = "https://example.com/ep1")),
                )

            val groups =
                useCase(
                    sources = listOf(completeSource, incompleteSource),
                    kind = "tv",
                    status = "released",
                    totalEpisodes = 13,
                    episodesAired = 13,
                )

            assertEquals(1, groups.size)
            assertEquals(canonicalDubbing, groups.first().name)
        }

    @Test
    fun groupSources_subtitlesTranslationType_appendsSubTagIfNeeded() =
        runTest {
            val appDispatchers = createDispatchers(UnconfinedTestDispatcher(testScheduler))
            playerSettingsRepository.setFilterGarbagePlayers(false)

            val useCase = GroupSourcesUseCase(playerSettingsRepository, appDispatchers)

            val subSource =
                VideoSource(
                    name = "ProviderA",
                    translationName = "Japanese",
                    translationType = TranslationType.SUB,
                    providerId = ProviderId("provider_a"),
                    episodes = listOf(EpisodeSource(number = 1, url = "https://example.com/ep1")),
                )

            val groups =
                useCase(
                    sources = listOf(subSource),
                    kind = "tv",
                    status = "released",
                    totalEpisodes = 1,
                    episodesAired = 1,
                )

            assertEquals(1, groups.size)
            assertEquals("Japanese (SUB)", groups.first().name)
            assertEquals(TranslationType.SUB, groups.first().type)
        }

    @Test
    fun groupSources_movieType_doesNotFilterByEpisodeCount() =
        runTest {
            val appDispatchers = createDispatchers(UnconfinedTestDispatcher(testScheduler))
            playerSettingsRepository.setFilterGarbagePlayers(true)

            val useCase = GroupSourcesUseCase(playerSettingsRepository, appDispatchers)

            val movieSource =
                VideoSource(
                    name = "ProviderA (Yummy)",
                    translationName = "Movie Dubbing",
                    translationType = TranslationType.VO,
                    providerId = ProviderId("provider_a"),
                    episodes = listOf(EpisodeSource(number = 1, url = "https://example.com/movie")),
                )

            val groups =
                useCase(
                    sources = listOf(movieSource),
                    kind = "movie",
                    status = "released",
                    totalEpisodes = 1,
                    episodesAired = 1,
                )

            assertEquals(1, groups.size)
            assertEquals("Movie Dubbing", groups.first().name)
        }

    @Test
    fun groupSources_preservesDubInStudioNames() =
        runTest {
            val appDispatchers = createDispatchers(UnconfinedTestDispatcher(testScheduler))
            playerSettingsRepository.setFilterGarbagePlayers(false)
            val useCase = GroupSourcesUseCase(playerSettingsRepository, appDispatchers)

            val sources =
                listOf(
                    VideoSource(
                        name = "ProviderA",
                        translationName = "VoiceGroup & VOX-S",
                        translationType = TranslationType.VO,
                        providerId = ProviderId("provider_a"),
                        episodes = listOf(EpisodeSource(number = 1, url = "https://example.com/ep1")),
                    ),
                    VideoSource(
                        name = "ProviderA",
                        translationName = "AniDUB",
                        translationType = TranslationType.VO,
                        providerId = ProviderId("provider_a"),
                        episodes = listOf(EpisodeSource(number = 1, url = "https://example.com/ep1_anidub")),
                    ),
                )

            val groups = useCase(sources = sources, kind = "tv", status = "released", totalEpisodes = 12, episodesAired = 12)
            val names = groups.map { it.name }
            assertTrue(names.contains("VoiceGroup & VOX-S"), "Expected 'VoiceGroup & VOX-S' to be preserved, got $names")
            assertTrue(names.contains("AniDUB"), "Expected 'AniDUB' to be preserved, got $names")
        }
}
