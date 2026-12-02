@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.bookmarks.component

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import com.pilldev.zenith.domain.testing.FakeAuthRepository
import com.pilldev.zenith.domain.testing.FakeBookmarkRepository
import com.pilldev.zenith.domain.testing.FakeDriveSyncRepository
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.feature.bookmarks.store.BookmarksStore
import com.pilldev.zenith.feature.bookmarks.store.BookmarksStoreFactory
import com.pilldev.zenith.feature.bookmarks.store.BookmarksStoreFactoryDeps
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

class BookmarksComponentTest {
    private val testDispatcher = StandardTestDispatcher()

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private val canonicalHorimiya = CanonicalAnimeFixtures.HORIMIYA

    private lateinit var bookmarkRepository: FakeBookmarkRepository
    private lateinit var animeRepository: FakeAnimeRepository
    private lateinit var playerSettingsRepository: FakePlayerSettingsRepository
    private lateinit var authRepository: FakeAuthRepository
    private lateinit var driveSyncRepository: FakeDriveSyncRepository
    private lateinit var factory: BookmarksStoreFactory
    private lateinit var componentDeps: ComponentDeps

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        bookmarkRepository = FakeBookmarkRepository(
            listOf(BookmarkItem(anime = canonicalHorimiya, status = "planned")),
        )
        animeRepository = FakeAnimeRepository(listOf(canonicalHorimiya))
        playerSettingsRepository = FakePlayerSettingsRepository()
        authRepository = FakeAuthRepository()
        driveSyncRepository = FakeDriveSyncRepository()

        val deps =
            BookmarksStoreFactoryDeps(
                bookmarkRepository = bookmarkRepository,
            )

        factory =
            BookmarksStoreFactory(
                storeFactory = DefaultStoreFactory(),
                deps = deps,
                repository = animeRepository,
                authManager = authRepository,
                playerSettingsManager = playerSettingsRepository,
                googleDriveManager = driveSyncRepository,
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
    fun models_reactivelyBindsToBookmarksStore() =
        runTest(testDispatcher) {
            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultBookmarksComponent(
                    componentContext = context,
                    onOutput = {},
                    storeFactory = factory,
                    deps = componentDeps,
                )

            testDispatcher.scheduler.advanceUntilIdle()

            val state = component.models.value
            assertFalse(state.isLoading)
            assertEquals(1, state.bookmarks.size)
            assertEquals(
                canonicalHorimiya.id,
                state.bookmarks
                    .first()
                    .anime.id
            )

            lifecycle.destroy()
        }

    @Test
    fun navigationOutputs_operateCorrectly() =
        runTest(testDispatcher) {
            val outputs = mutableListOf<BookmarksComponent.Output>()

            playerSettingsRepository.setPosterProvider("ProviderA")

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultBookmarksComponent(
                    componentContext = context,
                    onOutput = { outputs.add(it) },
                    storeFactory = factory,
                    deps = componentDeps,
                )

            component.onNavigateToSettings()
            assertEquals(listOf<BookmarksComponent.Output>(BookmarksComponent.Output.NavigateToSettings), outputs)

            component.onNavigateToSearch()
            assertEquals(
                listOf(
                    BookmarksComponent.Output.NavigateToSettings,
                    BookmarksComponent.Output.NavigateToSearch,
                ),
                outputs,
            )

            component.onAnimeClick(canonicalHorimiya, "hero_key")
            assertEquals(
                listOf(
                    BookmarksComponent.Output.NavigateToSettings,
                    BookmarksComponent.Output.NavigateToSearch,
                    BookmarksComponent.Output.NavigateToDetails(canonicalHorimiya, "hero_key"),
                ),
                outputs,
            )

            lifecycle.destroy()
        }

    @Test
    fun onIntent_dispatchesToBookmarksStore() =
        runTest(testDispatcher) {
            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultBookmarksComponent(
                    componentContext = context,
                    onOutput = {},
                    storeFactory = factory,
                    deps = componentDeps,
                )

            testDispatcher.scheduler.advanceUntilIdle()

            component.onIntent(BookmarksStore.Intent.FilterByStatus("watching"))
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("watching", component.models.value.selectedStatus)

            lifecycle.destroy()
        }
}
