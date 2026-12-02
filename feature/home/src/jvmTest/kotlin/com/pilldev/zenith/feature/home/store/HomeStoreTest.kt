@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.home.store

import androidx.compose.ui.graphics.Color
import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.states
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import com.pilldev.zenith.domain.testing.FakeCatalogProvider
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.domain.testing.FakeProviderRegistry
import com.pilldev.zenith.ui.theme.PaletteCache
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeStoreTest {
    private val testDispatcher = StandardTestDispatcher()

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private val canonicalHorimiya = CanonicalAnimeFixtures.HORIMIYA

    private lateinit var animeRepository: FakeAnimeRepository
    private lateinit var playerSettingsRepository: FakePlayerSettingsRepository
    private lateinit var providerRegistry: FakeProviderRegistry
    private lateinit var paletteCache: PaletteCache
    private lateinit var factory: HomeStoreFactory

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        animeRepository = FakeAnimeRepository(listOf(canonicalHorimiya))
        playerSettingsRepository = FakePlayerSettingsRepository()
        providerRegistry = FakeProviderRegistry(listOf(FakeCatalogProvider()))
        paletteCache = PaletteCache()

        factory =
            HomeStoreFactory(
                storeFactory = DefaultStoreFactory(),
                repository = animeRepository,
                playerSettingsManager = playerSettingsRepository,
                providerRegistry = providerRegistry,
                paletteCache = paletteCache,
                appDispatchers = testAppDispatchers,
            )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_beforeAdvancing_hasDefaultSettings() {
        val store = factory.create()
        val state = store.state
        assertNull(state.heroAnime)
        assertNull(state.error)
        assertEquals(1, state.currentPage)
    }

    @Test
    fun loadInitialData_loadsHomeDataResultWithHorimiya() =
        runTest(testDispatcher) {
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val state = awaitItem()
                assertFalse(state.isLoading)
                assertEquals(canonicalHorimiya, state.heroAnime)
                assertEquals(1, state.trendingAnime.size)
                assertEquals(canonicalHorimiya.id, state.trendingAnime.first().id)
                assertEquals("Horimiya: Piece", state.trendingAnime.first().name)
                assertEquals("Хоримия: Кусочек", state.trendingAnime.first().russian)
            }
        }

    @Test
    fun loadMore_loadsPopularAnimePage() =
        runTest(testDispatcher) {
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.accept(HomeStore.Intent.LoadMore)
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val state = awaitItem()
                assertFalse(state.isLoadingMore)
                assertEquals(2, state.currentPage)
                assertEquals(1, state.seasonalAnime.size)
                assertEquals(canonicalHorimiya.id, state.seasonalAnime.first().id)
            }
        }

    @Test
    fun updateHeroColor_updatesStateHeroColor() =
        runTest(testDispatcher) {
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            val expectedColorArgb = Color.Red.value.toLong()
            store.accept(HomeStore.Intent.UpdateHeroColor("poster_url", expectedColorArgb))
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(expectedColorArgb, store.state.heroColor)
        }

    @Test
    fun catalogMissing_whenNoCatalogProviders_setsIsCatalogMissingTrue() =
        runTest(testDispatcher) {
            val emptyRegistry = FakeProviderRegistry(emptyList())
            val emptyFactory =
                HomeStoreFactory(
                    storeFactory = DefaultStoreFactory(),
                    repository = animeRepository,
                    playerSettingsManager = playerSettingsRepository,
                    providerRegistry = emptyRegistry,
                    paletteCache = paletteCache,
                    appDispatchers = testAppDispatchers,
                )
            val store = emptyFactory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            assertTrue(store.state.isCatalogMissing)
            assertFalse(store.state.isLoading)
        }

    @Test
    fun metadataProviderChange_forcesFreshHomeDataAndClearsResolvedPosters() =
        runTest(testDispatcher) {
            val forceRefreshCalls = mutableListOf<Boolean>()
            val trackingRepo = object : com.pilldev.zenith.domain.repository.AnimeRepository by animeRepository {
                override suspend fun getHomeData(
                    maxRating: String?,
                    showHentai: Boolean,
                    forceRefresh: Boolean,
                ): com.pilldev.zenith.domain.model.HomeDataResult {
                    forceRefreshCalls.add(forceRefresh)
                    val provider = playerSettingsRepository.metadataProvider.value
                    val anime = if (provider == "catalog") {
                        CanonicalAnimeFixtures.NEVERLAND
                    } else {
                        canonicalHorimiya
                    }
                    return com.pilldev.zenith.domain.model.HomeDataResult(
                        trending = listOf(anime),
                        seasonal = listOf(anime),
                    )
                }
            }
            val catalogA = FakeCatalogProvider(id = "provider_c")
            val catalogB = FakeCatalogProvider(id = "catalog")
            val multiRegistry = FakeProviderRegistry(listOf(catalogA, catalogB))
            playerSettingsRepository.setMetadataProvider("provider_c")
            playerSettingsRepository.setActivePosters(setOf("Catalog"))

            val multiFactory = HomeStoreFactory(
                storeFactory = DefaultStoreFactory(),
                repository = trackingRepo,
                playerSettingsManager = playerSettingsRepository,
                providerRegistry = multiRegistry,
                paletteCache = paletteCache,
                appDispatchers = testAppDispatchers,
            )
            val store = multiFactory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(
                canonicalHorimiya.id,
                store.state.trendingAnime
                    .firstOrNull()
                    ?.id
            )
            assertEquals(listOf(false), forceRefreshCalls)

            playerSettingsRepository.setMetadataProvider("catalog")
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(
                CanonicalAnimeFixtures.NEVERLAND.id,
                store.state.trendingAnime
                    .firstOrNull()
                    ?.id
            )
            assertEquals(listOf(false, true), forceRefreshCalls)
        }

    @Test
    fun loadInitialDataIntent_forcesRefresh() =
        runTest(testDispatcher) {
            val forceRefreshCalls = mutableListOf<Boolean>()
            val trackingRepo = object : com.pilldev.zenith.domain.repository.AnimeRepository by animeRepository {
                override suspend fun getHomeData(
                    maxRating: String?,
                    showHentai: Boolean,
                    forceRefresh: Boolean,
                ): com.pilldev.zenith.domain.model.HomeDataResult {
                    forceRefreshCalls.add(forceRefresh)
                    return animeRepository.getHomeData(maxRating, showHentai, forceRefresh)
                }
            }
            val customFactory = HomeStoreFactory(
                storeFactory = DefaultStoreFactory(),
                repository = trackingRepo,
                playerSettingsManager = playerSettingsRepository,
                providerRegistry = providerRegistry,
                paletteCache = paletteCache,
                appDispatchers = testAppDispatchers,
            )
            val store = customFactory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.accept(HomeStore.Intent.LoadInitialData)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(listOf(false, true), forceRefreshCalls)
        }
}
