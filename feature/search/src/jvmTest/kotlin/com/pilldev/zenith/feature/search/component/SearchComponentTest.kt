@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.search.component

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
import com.pilldev.zenith.feature.search.store.SearchStore
import com.pilldev.zenith.feature.search.store.SearchStoreFactory
import com.pilldev.zenith.ui.di.ComponentDeps
import com.pilldev.zenith.ui.system.SystemStatusManager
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
import kotlin.test.assertTrue

class SearchComponentTest {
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
    private lateinit var storeFactory: SearchStoreFactory
    private lateinit var componentDeps: ComponentDeps

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        animeRepository = FakeAnimeRepository()
        playerSettingsRepository = FakePlayerSettingsRepository()
        providerRegistry = FakeProviderRegistry(listOf(FakeCatalogProvider()))
        storeFactory =
            SearchStoreFactory(
                storeFactory = DefaultStoreFactory(),
                repository = animeRepository,
                playerSettings = playerSettingsRepository,
                providerRegistry = providerRegistry,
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
    fun models_reactivelyBindsToSearchStore() =
        runTest(testDispatcher) {
            animeRepository.searchResults = listOf(CanonicalAnimeFixtures.HORIMIYA)

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultSearchComponent(
                    componentContext = context,
                    onOutput = {},
                    storeFactory = storeFactory,
                    deps = componentDeps,
                )

            component.onIntent(SearchStore.Intent.Search("Horimiya"))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = component.models.value
            assertEquals("Horimiya", state.query)
            assertEquals(1, state.searchResults.size)
            assertEquals(CanonicalAnimeFixtures.HORIMIYA.id, state.searchResults.first().id)
            assertFalse(state.isLoading)

            lifecycle.destroy()
        }

    @Test
    fun onAnimeClick_triggersNavigationCallback() =
        runTest(testDispatcher) {
            val outputs = mutableListOf<SearchComponent.Output>()

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultSearchComponent(
                    componentContext = context,
                    onOutput = { outputs.add(it) },
                    storeFactory = storeFactory,
                    deps = componentDeps,
                )

            component.onAnimeClick(CanonicalAnimeFixtures.HORIMIYA, "poster_transition_key")
            assertEquals(
                listOf<SearchComponent.Output>(SearchComponent.Output.NavigateToDetails(CanonicalAnimeFixtures.HORIMIYA, "poster_transition_key")),
                outputs,
            )

            component.onOpenSettings()
            assertEquals(
                listOf(
                    SearchComponent.Output.NavigateToDetails(CanonicalAnimeFixtures.HORIMIYA, "poster_transition_key"),
                    SearchComponent.Output.NavigateToSettings,
                ),
                outputs,
            )

            lifecycle.destroy()
        }

    @Test
    fun models_reflectPlayerSettings() =
        runTest(testDispatcher) {
            playerSettingsRepository.setMaxRating("pg13")
            playerSettingsRepository.setShowHentai(true)

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultSearchComponent(
                    componentContext = context,
                    onOutput = {},
                    storeFactory = storeFactory,
                    deps = componentDeps,
                )

            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("pg13", component.models.value.maxRating)
            assertTrue(component.models.value.showHentai)

            lifecycle.destroy()
        }

    @Test
    fun filtersSlot_controlsFiltersSheetPresentation() =
        runTest(testDispatcher) {
            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultSearchComponent(
                    componentContext = context,
                    onOutput = {},
                    storeFactory = storeFactory,
                    deps = componentDeps,
                )

            assertEquals(null, component.filtersSlot.value.child)

            component.onOpenFilters()
            val activeChild = component.filtersSlot.value.child
            kotlin.test.assertNotNull(activeChild)
            assertEquals(SearchComponent.FiltersChild.Filters, activeChild.instance)

            component.onDismissFilters()
            assertEquals(null, component.filtersSlot.value.child)

            lifecycle.destroy()
        }
}
