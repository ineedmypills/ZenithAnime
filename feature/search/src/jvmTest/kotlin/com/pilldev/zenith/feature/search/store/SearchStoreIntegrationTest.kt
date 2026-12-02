package com.pilldev.zenith.feature.search.store

import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.states
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import com.pilldev.zenith.domain.testing.FakeCatalogProvider
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.domain.testing.FakeProviderRegistry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SearchStoreIntegrationTest {
    private val testDispatcher = StandardTestDispatcher()

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private lateinit var animeRepository: FakeAnimeRepository
    private lateinit var playerSettingsRepository: FakePlayerSettingsRepository
    private lateinit var providerRegistry: FakeProviderRegistry
    private lateinit var store: SearchStore

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        animeRepository = FakeAnimeRepository()
        playerSettingsRepository = FakePlayerSettingsRepository()
        providerRegistry = FakeProviderRegistry(listOf(FakeCatalogProvider()))

        val factory =
            SearchStoreFactory(
                storeFactory = DefaultStoreFactory(),
                repository = animeRepository,
                playerSettings = playerSettingsRepository,
                providerRegistry = providerRegistry,
                appDispatchers = testAppDispatchers,
            )
        store = factory.create()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_hasDefaultValues() {
        val state = store.state
        assertEquals("", state.query)
        assertTrue(state.searchResults.isEmpty())
        assertFalse(state.isLoading)
    }

    @Test
    fun searchIntent_withCanonicalHorimiya_emitsUpdatedStateFlowViaTurbine() =
        runTest(testDispatcher) {
            animeRepository.searchResults = listOf(CanonicalAnimeFixtures.HORIMIYA)

            store.states.test {
                // Initial State
                val initial = awaitItem()
                assertEquals("", initial.query)

                // Dispatch Search
                store.accept(SearchStore.Intent.Search("Horimiya"))

                // Fast-forward debounce and coroutines
                testDispatcher.scheduler.advanceUntilIdle()

                val updated = expectMostRecentItem()
                assertEquals("Horimiya", updated.query)
                assertEquals(1, updated.searchResults.size)
                assertEquals(54856, updated.searchResults.first().id)
                assertEquals("Horimiya: Piece", updated.searchResults.first().name)
                assertEquals("Хоримия: Кусочек", updated.searchResults.first().russian)
                assertFalse(updated.isLoading)
            }
        }

    @Test
    fun searchIntent_layoutSwap_findsAnimeWhenTypedInWrongLayout() =
        runTest(testDispatcher) {
            // Typing "Horimiya" in Cyrillic layout produces "Рщкшьшнф"
            animeRepository.searchResults = listOf(CanonicalAnimeFixtures.HORIMIYA)

            store.states.test {
                awaitItem()

                store.accept(SearchStore.Intent.Search("Рщкшьшнф"))
                testDispatcher.scheduler.advanceUntilIdle()

                val state = expectMostRecentItem()
                assertEquals("Рщкшьшнф", state.query)
                assertEquals(1, state.searchResults.size)
                assertEquals(CanonicalAnimeFixtures.HORIMIYA.id, state.searchResults.first().id)
            }
        }

    @Test
    fun filterIntents_updateStateCorrectly() =
        runTest(testDispatcher) {
            store.states.test {
                awaitItem()

                // Toggle genre
                store.accept(SearchStore.Intent.ToggleGenre(10))
                testDispatcher.scheduler.advanceUntilIdle()

                var current = expectMostRecentItem()
                assertTrue(current.filters.selectedGenres.contains(10))

                // Set kind and status
                store.accept(SearchStore.Intent.SetKind("tv"))
                store.accept(SearchStore.Intent.SetStatus("released"))
                testDispatcher.scheduler.advanceUntilIdle()

                current = expectMostRecentItem()
                assertEquals("tv", current.filters.kind)
                assertEquals("released", current.filters.status)

                // Reset filters
                store.accept(SearchStore.Intent.ResetFilters)
                testDispatcher.scheduler.advanceUntilIdle()

                current = expectMostRecentItem()
                assertTrue(current.filters.selectedGenres.isEmpty())
                assertEquals(null, current.filters.kind)
                assertEquals(null, current.filters.status)
            }
        }

    @Test
    fun searchIntent_whenCatalogMissing_setsIsCatalogMissingTrue() =
        runTest(testDispatcher) {
            val emptyRegistry = FakeProviderRegistry(emptyList())
            val emptyFactory =
                SearchStoreFactory(
                    storeFactory = DefaultStoreFactory(),
                    repository = animeRepository,
                    playerSettings = playerSettingsRepository,
                    providerRegistry = emptyRegistry,
                    appDispatchers = testAppDispatchers,
                )
            val emptyStore = emptyFactory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            assertTrue(emptyStore.state.isCatalogMissing)
            assertFalse(emptyStore.state.isLoading)
        }

    @Test
    fun searchIntent_withActivePostersAndEmptyFallbackOrder_populatesResolvedPosters() =
        runTest(testDispatcher) {
            playerSettingsRepository.setActivePosters(setOf("ProviderD"))
            playerSettingsRepository.setPosterFallbackOrder(emptyList())
            animeRepository.providerPosters["ProviderD"] = "https://example.com/horimiya.jpg"
            animeRepository.searchResults = listOf(CanonicalAnimeFixtures.HORIMIYA)

            store.accept(SearchStore.Intent.Search("Horimiya"))
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("https://example.com/horimiya.jpg", store.state.resolvedPosters[CanonicalAnimeFixtures.HORIMIYA.id])
        }

    @Test
    fun searchIntent_withNoPosterProviders_stillPopulatesResolvedPostersWithCatalogPoster() =
        runTest(testDispatcher) {
            playerSettingsRepository.setActivePosters(emptySet())
            playerSettingsRepository.setPosterFallbackOrder(emptyList())
            animeRepository.searchResults = listOf(CanonicalAnimeFixtures.HORIMIYA)

            store.accept(SearchStore.Intent.Search("Horimiya"))
            testDispatcher.scheduler.advanceUntilIdle()

            assertTrue(store.state.resolvedPosters.containsKey(CanonicalAnimeFixtures.HORIMIYA.id))
            assertEquals(
                CanonicalAnimeFixtures.HORIMIYA.displayPoster ?: "",
                store.state.resolvedPosters[CanonicalAnimeFixtures.HORIMIYA.id],
            )
        }

    @Test
    fun initialIdle_withEmptyPopularResults_staysInitialAndNotError() =
        runTest(testDispatcher) {
            animeRepository.searchResults = emptyList()
            testDispatcher.scheduler.advanceUntilIdle()

            assertTrue(store.state.searchResults.isEmpty())
            assertFalse(store.state.hasSearched)
            assertTrue(store.state.isInitial)
            assertEquals(null, store.state.error)
        }

    @Test
    fun explicitSearch_withNoResults_setsHasSearchedTrueAndIsInitialFalse() =
        runTest(testDispatcher) {
            animeRepository.searchResults = emptyList()
            testDispatcher.scheduler.advanceUntilIdle()

            store.accept(SearchStore.Intent.Search("nonexistent_title_xyz"))
            testDispatcher.scheduler.advanceUntilIdle()

            assertTrue(store.state.searchResults.isEmpty())
            assertTrue(store.state.hasSearched)
            assertFalse(store.state.isInitial)
            assertEquals(null, store.state.error)
        }

    @Test
    fun searchIntent_whenRepositoryThrows_setsErrorStateAndNotInitial() =
        runTest(testDispatcher) {
            animeRepository.searchAnimesHandler = { _, _ -> throw IllegalStateException("Network timeout") }

            store.accept(SearchStore.Intent.Search("Naruto"))
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("Network timeout", store.state.error)
            assertFalse(store.state.isInitial)
            assertFalse(store.state.isLoading)
        }
}
