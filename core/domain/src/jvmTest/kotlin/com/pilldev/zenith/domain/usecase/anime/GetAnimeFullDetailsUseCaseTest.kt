package com.pilldev.zenith.domain.usecase.anime

import app.cash.turbine.test
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.model.RelatedAnime
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class GetAnimeFullDetailsUseCaseTest {
    private fun createDispatchers(dispatcher: TestDispatcher): AppDispatchers =
        object : AppDispatchers {
            override val main = dispatcher
            override val io = dispatcher
            override val default = dispatcher
            override val unconfined = dispatcher
        }

    private val repository = FakeAnimeRepository()

    @Test
    fun invoke_success_emitsDetails_mainPoster_related_and_progressiveRelatedPosters() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val appDispatchers = createDispatchers(testDispatcher)
            val useCase = GetAnimeFullDetailsUseCase(repository, appDispatchers)

            val horimiya = CanonicalAnimeFixtures.HORIMIYA
            val neverland = CanonicalAnimeFixtures.NEVERLAND

            repository.providerPosters["${horimiya.id}|Catalog"] = "https://example.com/horimiya.jpg"
            repository.providerPosters["${neverland.id}|Catalog"] = "https://example.com/neverland.jpg"

            repository.relatedAnimes = mapOf(
                horimiya.id to listOf(
                    RelatedAnime(
                        anime = neverland,
                        relation = "Prequel",
                        relationRussian = "Приквел",
                    )
                )
            )

            useCase(horimiya.id, listOf("Catalog")).test {
                val detailsResult = awaitItem()
                assertIs<FullDetailsResult.Details>(detailsResult)
                assertEquals(horimiya.id, detailsResult.anime.id)
                assertEquals(horimiya.name, detailsResult.anime.name)

                val posterResult = awaitItem()
                assertIs<FullDetailsResult.MainPoster>(posterResult)
                assertEquals("https://example.com/horimiya.jpg", posterResult.url)
                assertEquals("Catalog", posterResult.provider)

                val relatedResult = awaitItem()
                assertIs<FullDetailsResult.Related>(relatedResult)
                assertEquals(1, relatedResult.items.size)
                assertEquals(
                    neverland.id,
                    relatedResult.items
                        .first()
                        .anime
                        ?.id
                )

                val relatedPostersResult = awaitItem()
                assertIs<FullDetailsResult.RelatedPosters>(relatedPostersResult)
                assertEquals("https://example.com/neverland.jpg", relatedPostersResult.posters[neverland.id])

                awaitComplete()
            }
        }

    @Test
    fun invoke_whenMainPosterResolutionFails_emitsMainPosterWithNullUrlAndProvider() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val appDispatchers = createDispatchers(testDispatcher)
            val useCase = GetAnimeFullDetailsUseCase(repository, appDispatchers)

            val horimiya = CanonicalAnimeFixtures.HORIMIYA

            useCase(horimiya.id, listOf("NonExistentProvider")).test {
                val detailsResult = awaitItem()
                assertIs<FullDetailsResult.Details>(detailsResult)

                val posterResult = awaitItem()
                assertIs<FullDetailsResult.MainPoster>(posterResult)
                assertNull(posterResult.url)
                assertNull(posterResult.provider)

                val relatedResult = awaitItem()
                assertIs<FullDetailsResult.Related>(relatedResult)

                awaitComplete()
            }
        }

    @Test
    fun invoke_filtersRelatedAnimeWithNullAnimeOrMissingPostersAndAccumulatesProgressively() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val appDispatchers = createDispatchers(testDispatcher)
            val useCase = GetAnimeFullDetailsUseCase(repository, appDispatchers)

            val horimiya = CanonicalAnimeFixtures.HORIMIYA
            val neverland = CanonicalAnimeFixtures.NEVERLAND
            val bocchi = CanonicalAnimeFixtures.BOCCHI
            val noPosterAnime = Anime(id = 8888, name = "No Poster")

            repository.providerPosters["${neverland.id}|Catalog"] = "https://example.com/neverland.jpg"
            repository.providerPosters["${bocchi.id}|Catalog"] = "https://example.com/bocchi.jpg"

            repository.relatedAnimes = mapOf(
                horimiya.id to listOf(
                    RelatedAnime(anime = neverland, relation = "Sequel", relationRussian = "Сиквел"),
                    RelatedAnime(anime = null, relation = "Spin-off", relationRussian = "Спин-офф"),
                    RelatedAnime(anime = noPosterAnime, relation = "Side Story", relationRussian = "Сайд-история"),
                    RelatedAnime(anime = bocchi, relation = "Alternative", relationRussian = "Альтернатива"),
                )
            )

            useCase(horimiya.id, listOf("Catalog")).test {
                val detailsResult = awaitItem()
                assertIs<FullDetailsResult.Details>(detailsResult)

                val posterResult = awaitItem()
                assertIs<FullDetailsResult.MainPoster>(posterResult)

                val relatedResult = awaitItem()
                assertIs<FullDetailsResult.Related>(relatedResult)
                assertEquals(4, relatedResult.items.size)

                // First emission: only neverland poster
                val posterEmit1 = awaitItem()
                assertIs<FullDetailsResult.RelatedPosters>(posterEmit1)
                assertEquals(1, posterEmit1.posters.size)
                assertEquals("https://example.com/neverland.jpg", posterEmit1.posters[neverland.id])

                // Second emission: accumulated neverland + bocchi posters (null anime and noPosterAnime skipped)
                val posterEmit2 = awaitItem()
                assertIs<FullDetailsResult.RelatedPosters>(posterEmit2)
                assertEquals(2, posterEmit2.posters.size)
                assertEquals("https://example.com/neverland.jpg", posterEmit2.posters[neverland.id])
                assertEquals("https://example.com/bocchi.jpg", posterEmit2.posters[bocchi.id])

                awaitComplete()
            }
        }

    @Test
    fun invoke_whenRelatedFails_stillEmitsDetailsAndMainPosterWithoutCrashing() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val appDispatchers = createDispatchers(testDispatcher)

            val failingRepo = object : AnimeRepository by repository {
                override suspend fun getRelatedAnimes(animeId: Int): List<RelatedAnime> = throw IllegalStateException("Network timeout for related animes")
            }
            val failingUseCase = GetAnimeFullDetailsUseCase(failingRepo, appDispatchers)

            failingUseCase(CanonicalAnimeFixtures.HORIMIYA.id, listOf("Catalog")).test {
                val detailsResult = awaitItem()
                assertIs<FullDetailsResult.Details>(detailsResult)

                val posterResult = awaitItem()
                assertIs<FullDetailsResult.MainPoster>(posterResult)

                awaitComplete()
            }
        }

    @Test
    fun invoke_whenDetailsFails_emitsError() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val appDispatchers = createDispatchers(testDispatcher)

            repository.getAnimeDetailsHandler = {
                throw RuntimeException("Catalog 503 Service Unavailable")
            }

            val useCase = GetAnimeFullDetailsUseCase(repository, appDispatchers)

            useCase(99999, listOf("Catalog")).test {
                val errorResult = awaitItem()
                assertIs<FullDetailsResult.Error>(errorResult)
                assertEquals("Catalog 503 Service Unavailable", errorResult.message)
                awaitComplete()
            }
        }

    @Test
    fun invoke_whenDetailsFailsWithNullLocalizedMessage_emitsUnknownError() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val appDispatchers = createDispatchers(testDispatcher)

            repository.getAnimeDetailsHandler = {
                throw object : Exception(null as String?) {}
            }

            val useCase = GetAnimeFullDetailsUseCase(repository, appDispatchers)

            useCase(99999, listOf("Catalog")).test {
                val errorResult = awaitItem()
                assertIs<FullDetailsResult.Error>(errorResult)
                assertEquals("Unknown error", errorResult.message)
                awaitComplete()
            }
        }

    @Test
    fun invoke_singleProviderStringOverload_delegatesToList() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val appDispatchers = createDispatchers(testDispatcher)
            val useCase = GetAnimeFullDetailsUseCase(repository, appDispatchers)

            val bocchi = CanonicalAnimeFixtures.BOCCHI

            useCase(bocchi.id, "Catalog").test {
                val detailsResult = awaitItem()
                assertIs<FullDetailsResult.Details>(detailsResult)
                assertEquals(bocchi.id, detailsResult.anime.id)

                val posterResult = awaitItem()
                assertIs<FullDetailsResult.MainPoster>(posterResult)

                val relatedResult = awaitItem()
                assertIs<FullDetailsResult.Related>(relatedResult)

                awaitComplete()
            }
        }
}
