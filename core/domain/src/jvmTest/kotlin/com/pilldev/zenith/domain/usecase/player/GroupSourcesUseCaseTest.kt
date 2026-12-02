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
class GroupSourcesUseCaseTest {
    private fun createDispatchers(dispatcher: kotlinx.coroutines.test.TestDispatcher): AppDispatchers =
        object : AppDispatchers {
            override val main = dispatcher
            override val io = dispatcher
            override val default = dispatcher
            override val unconfined = dispatcher
        }

    private val settingsRepo = FakePlayerSettingsRepository()

    private fun createSource(
        name: String = "Player1",
        translationName: String = "Studio",
        translationType: TranslationType = TranslationType.VO,
        providerId: ProviderId = ProviderId("provider_a"),
        episodeCount: Int = 12,
    ): VideoSource =
        VideoSource(
            name = name,
            translationName = translationName,
            translationType = translationType,
            providerId = providerId,
            episodes = List(episodeCount) { EpisodeSource(number = it + 1, url = "https://example.com/ep${it + 1}") },
        )

    @Test
    fun invoke_whenFilterGarbagePlayersIsFalse_returnsAllSourcesUnfiltered() =
        runTest {
            val useCase = GroupSourcesUseCase(settingsRepo.apply { setFilterGarbagePlayers(false) }, createDispatchers(UnconfinedTestDispatcher(testScheduler)))
            val groups = useCase(
                sources = listOf(createSource(name = "ProviderA", translationName = "Studio A", episodeCount = 12), createSource(name = "ProviderC", translationName = "Studio B", episodeCount = 2)),
                kind = "tv", status = "released", totalEpisodes = 12, episodesAired = 12,
            )
            assertEquals(2, groups.size)
            assertTrue(groups.map { it.name }.containsAll(listOf("Studio A", "Studio B")))
        }

    @Test
    fun invoke_whenFilterGarbagePlayersIsTrue_filtersIncompleteSourcesForReleasedAnime() =
        runTest {
            val useCase = GroupSourcesUseCase(settingsRepo.apply { setFilterGarbagePlayers(true) }, createDispatchers(UnconfinedTestDispatcher(testScheduler)))
            val groups = useCase(
                sources = listOf(createSource(name = "ProviderA", translationName = "Complete Studio", episodeCount = 12), createSource(name = "ProviderC", translationName = "Incomplete Studio", episodeCount = 5)),
                kind = "tv", status = "released", totalEpisodes = 12, episodesAired = 12,
            )
            assertEquals(1, groups.size)
            assertEquals("Complete Studio", groups.first().name)
        }

    @Test
    fun invoke_whenOngoingAnime_filtersBasedOnEpisodesAired() =
        runTest {
            val useCase = GroupSourcesUseCase(settingsRepo.apply { setFilterGarbagePlayers(true) }, createDispatchers(UnconfinedTestDispatcher(testScheduler)))
            val groups = useCase(
                sources = listOf(createSource(translationName = "Studio A", episodeCount = 6), createSource(translationName = "Studio B", episodeCount = 3)),
                kind = "tv", status = "ongoing", totalEpisodes = 24, episodesAired = 6,
            )
            assertEquals(1, groups.size)
            assertEquals("Studio A", groups.first().name)
        }

    @Test
    fun invoke_whenOngoingAnimeAndEpisodesAiredIsNull_defaultsTargetCountToOneAndDoesNotFilter() =
        runTest {
            val useCase = GroupSourcesUseCase(settingsRepo.apply { setFilterGarbagePlayers(true) }, createDispatchers(UnconfinedTestDispatcher(testScheduler)))
            val groups = useCase(
                sources = listOf(createSource(translationName = "Studio A", episodeCount = 1), createSource(translationName = "Studio B", episodeCount = 1)),
                kind = "tv", status = "ongoing", totalEpisodes = 12, episodesAired = null,
            )
            assertEquals(2, groups.size)
        }

    @Test
    fun invoke_whenMovieOrSpecialWithSingleEpisode_doesNotFilterSources() =
        runTest {
            val useCase = GroupSourcesUseCase(settingsRepo.apply { setFilterGarbagePlayers(true) }, createDispatchers(UnconfinedTestDispatcher(testScheduler)))
            val sources = listOf(createSource(translationName = "Studio A", episodeCount = 1), createSource(translationName = "Studio B", episodeCount = 1))
            for (movieKind in listOf("movie", "special", "ova", "ona")) {
                val groups = useCase(sources = sources, kind = movieKind, status = "released", totalEpisodes = 1, episodesAired = 1)
                assertEquals(2, groups.size, "Failed for kind=$movieKind")
            }
        }

    @Test
    fun invoke_torrentSourcesAreAlwaysPreservedDuringFiltering() =
        runTest {
            val useCase = GroupSourcesUseCase(settingsRepo.apply { setFilterGarbagePlayers(true) }, createDispatchers(UnconfinedTestDispatcher(testScheduler)))
            val torrent = createSource(translationName = "Torrent Studio", providerId = ProviderId("torrent"), episodeCount = 2)
            val regular = createSource(translationName = "Regular Studio", providerId = ProviderId("provider_a"), episodeCount = 2)
            val groups = useCase(sources = listOf(torrent, regular), kind = "tv", status = "released", totalEpisodes = 12, episodesAired = 12)
            assertEquals(1, groups.size)
            assertEquals("Torrent Studio", groups.first().name)
        }

    @Test
    fun invoke_whenAllSourcesFilteredOut_fallsBackToSourceWithMaxEpisodes() =
        runTest {
            val useCase = GroupSourcesUseCase(settingsRepo.apply { setFilterGarbagePlayers(true) }, createDispatchers(UnconfinedTestDispatcher(testScheduler)))
            val groups = useCase(
                sources = listOf(createSource(translationName = "Studio Small", episodeCount = 3), createSource(translationName = "Studio Max", episodeCount = 8)),
                kind = "tv", status = "released", totalEpisodes = 12, episodesAired = 12,
            )
            assertEquals(1, groups.size)
            assertEquals("Studio Max", groups.first().name)
        }

    @Test
    fun invoke_normalizesTranslationNamesAndGroupsMatchingTranslations() =
        runTest {
            val useCase = GroupSourcesUseCase(settingsRepo.apply { setFilterGarbagePlayers(false) }, createDispatchers(UnconfinedTestDispatcher(testScheduler)))
            val groups = useCase(
                sources = listOf(createSource(name = "Alpha", translationName = "ProviderC (DUB)"), createSource(name = "Beta", translationName = "ProviderC dub")),
                kind = "tv", status = "released", totalEpisodes = 12, episodesAired = 12,
            )
            assertEquals(1, groups.size)
            assertEquals(2, groups.first().players.size)
            assertEquals("Alpha", groups.first().players[0].name)
            assertEquals("Beta", groups.first().players[1].name)
        }

    @Test
    fun invoke_groupsSeparatelyByTranslationType() =
        runTest {
            val useCase = GroupSourcesUseCase(settingsRepo.apply { setFilterGarbagePlayers(false) }, createDispatchers(UnconfinedTestDispatcher(testScheduler)))
            val groups = useCase(
                sources = listOf(createSource(translationName = "ProviderC", translationType = TranslationType.VO), createSource(translationName = "ProviderC", translationType = TranslationType.SUB)),
                kind = "tv", status = "released", totalEpisodes = 12, episodesAired = 12,
            )
            assertEquals(2, groups.size)
            assertEquals("ProviderC (SUB)", groups.first { it.type == TranslationType.SUB }.name)
            assertEquals("ProviderC", groups.first { it.type == TranslationType.VO }.name)
        }

    @Test
    fun invoke_subtitlesWithSubInName_doesNotDuplicateSubTag() =
        runTest {
            val useCase = GroupSourcesUseCase(settingsRepo.apply { setFilterGarbagePlayers(false) }, createDispatchers(UnconfinedTestDispatcher(testScheduler)))
            val groups = useCase(
                sources = listOf(createSource(translationName = "English Subtitles", translationType = TranslationType.SUB)),
                kind = "tv", status = "released", totalEpisodes = 12, episodesAired = 12,
            )
            assertEquals(1, groups.size)
            assertEquals("English Subtitles", groups.first().name)
        }

    @Test
    fun invoke_groupsSortedByName() =
        runTest {
            val useCase = GroupSourcesUseCase(settingsRepo.apply { setFilterGarbagePlayers(false) }, createDispatchers(UnconfinedTestDispatcher(testScheduler)))
            val groups = useCase(
                sources = listOf(createSource(translationName = "Z Studio"), createSource(translationName = "A Studio"), createSource(translationName = "M Studio")),
                kind = "tv", status = "released", totalEpisodes = 12, episodesAired = 12,
            )
            assertEquals(listOf("A Studio", "M Studio", "Z Studio"), groups.map { it.name })
        }

    @Test
    fun invoke_whenNormalizedNameBecomesBlank_usesOriginalLowercaseName() =
        runTest {
            val useCase = GroupSourcesUseCase(settingsRepo.apply { setFilterGarbagePlayers(false) }, createDispatchers(UnconfinedTestDispatcher(testScheduler)))
            val groups = useCase(
                sources = listOf(createSource(translationName = "(dub)")),
                kind = "tv", status = "released", totalEpisodes = 12, episodesAired = 12,
            )
            assertEquals(1, groups.size)
            assertEquals("(dub)", groups.first().name)
        }
}
