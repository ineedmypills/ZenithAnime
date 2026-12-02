@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.home.component

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import com.pilldev.zenith.domain.testing.FakeCatalogProvider
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.domain.testing.FakeProviderRegistry
import com.pilldev.zenith.feature.home.store.HomeStore
import com.pilldev.zenith.feature.home.store.HomeStoreFactory
import com.pilldev.zenith.ui.di.ComponentDeps
import com.pilldev.zenith.ui.system.SystemStatusManager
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

class HomeComponentTest {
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
    private lateinit var storeFactory: HomeStoreFactory
    private lateinit var componentDeps: ComponentDeps

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        animeRepository = FakeAnimeRepository(listOf(canonicalHorimiya))
        playerSettingsRepository = FakePlayerSettingsRepository()
        providerRegistry = FakeProviderRegistry(listOf(FakeCatalogProvider()))
        paletteCache = PaletteCache()

        storeFactory =
            HomeStoreFactory(
                storeFactory = DefaultStoreFactory(),
                repository = animeRepository,
                playerSettingsManager = playerSettingsRepository,
                providerRegistry = providerRegistry,
                paletteCache = paletteCache,
                appDispatchers = testAppDispatchers,
            )

        componentDeps =
            ComponentDeps(
                playerSettingsRepository = playerSettingsRepository,
                systemStatusManager = SystemStatusManager(),
                appDispatchers = testAppDispatchers,
            )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun models_reactivelyBindsToHomeStore() =
        runTest(testDispatcher) {
            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultHomeComponent(
                    componentContext = context,
                    onOutput = {},
                    storeFactory = storeFactory,
                    deps = componentDeps,
                )

            testDispatcher.scheduler.advanceUntilIdle()

            val state = component.models.value
            assertFalse(state.isLoading)
            assertEquals(canonicalHorimiya, state.heroAnime)
            assertEquals(1, state.trendingAnime.size)

            lifecycle.destroy()
        }

    @Test
    fun navigationOutputs_areEmittedCorrectly() =
        runTest(testDispatcher) {
            val outputs = mutableListOf<HomeComponent.Output>()

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultHomeComponent(
                    componentContext = context,
                    onOutput = { outputs.add(it) },
                    storeFactory = storeFactory,
                    deps = componentDeps,
                )

            component.onSearchClick()
            assertEquals(listOf<HomeComponent.Output>(HomeComponent.Output.NavigateToSearch), outputs)

            component.onOpenSettings()
            assertEquals(
                listOf(HomeComponent.Output.NavigateToSearch, HomeComponent.Output.NavigateToSettings),
                outputs,
            )

            component.onAnimeClick(canonicalHorimiya, "hero_key")
            assertEquals(
                listOf(
                    HomeComponent.Output.NavigateToSearch,
                    HomeComponent.Output.NavigateToSettings,
                    HomeComponent.Output.NavigateToDetails(canonicalHorimiya, "hero_key"),
                ),
                outputs,
            )

            component.onOpenDirectMedia("/tmp/movie.mkv", "movie.mkv")
            assertEquals(
                listOf(
                    HomeComponent.Output.NavigateToSearch,
                    HomeComponent.Output.NavigateToSettings,
                    HomeComponent.Output.NavigateToDetails(canonicalHorimiya, "hero_key"),
                    HomeComponent.Output.OpenDirectMedia("/tmp/movie.mkv", "movie.mkv"),
                ),
                outputs,
            )

            lifecycle.destroy()
        }

    @Test
    fun onIntent_loadMore_updatesPage() =
        runTest(testDispatcher) {
            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultHomeComponent(
                    componentContext = context,
                    onOutput = {},
                    storeFactory = storeFactory,
                    deps = componentDeps,
                )

            testDispatcher.scheduler.advanceUntilIdle()

            component.onIntent(HomeStore.Intent.LoadMore)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(2, component.models.value.currentPage)

            lifecycle.destroy()
        }
}
