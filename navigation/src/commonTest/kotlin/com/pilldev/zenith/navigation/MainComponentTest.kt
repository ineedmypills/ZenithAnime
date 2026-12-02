@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.navigation

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import com.pilldev.zenith.domain.testing.FakeAuthRepository
import com.pilldev.zenith.domain.testing.FakeBookmarkRepository
import com.pilldev.zenith.domain.testing.FakeDriveSyncRepository
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.domain.testing.FakeProviderRegistry
import com.pilldev.zenith.feature.bookmarks.component.DefaultBookmarksComponent
import com.pilldev.zenith.feature.bookmarks.store.BookmarksStoreFactory
import com.pilldev.zenith.feature.bookmarks.store.BookmarksStoreFactoryDeps
import com.pilldev.zenith.feature.search.component.DefaultSearchComponent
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
import kotlin.test.assertTrue

class MainComponentTest {
    private val testDispatcher = StandardTestDispatcher()

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun bookmarksNavigateToSearch_switchesActiveTabToSearch() =
        runTest(testDispatcher) {
            val lifecycle = LifecycleRegistry()
            lifecycle.resume()
            val context = DefaultComponentContext(lifecycle)

            val settingsRepo = FakePlayerSettingsRepository()
            val animeRepo = FakeAnimeRepository()
            val authRepo = FakeAuthRepository()
            val driveRepo = FakeDriveSyncRepository()
            val bookmarkRepo = FakeBookmarkRepository()
            val providerRegistry = FakeProviderRegistry()
            val componentDeps =
                ComponentDeps(
                    playerSettingsRepository = settingsRepo,
                    systemStatusManager = SystemStatusManager(),
                    appDispatchers = testAppDispatchers,
                )

            val bookmarksStoreFactory =
                BookmarksStoreFactory(
                    storeFactory = DefaultStoreFactory(),
                    deps = BookmarksStoreFactoryDeps(bookmarkRepository = bookmarkRepo),
                    repository = animeRepo,
                    authManager = authRepo,
                    playerSettingsManager = settingsRepo,
                    googleDriveManager = driveRepo,
                    appDispatchers = testAppDispatchers,
                )
            val searchStoreFactory =
                SearchStoreFactory(
                    storeFactory = DefaultStoreFactory(),
                    repository = animeRepo,
                    playerSettings = settingsRepo,
                    providerRegistry = providerRegistry,
                    appDispatchers = testAppDispatchers,
                )

            val mainComponent =
                DefaultMainComponent(
                    componentContext = context,
                    onNavigateToSearch = {},
                    onNavigateToDetails = { _, _ -> },
                    onNavigateToProviderSettings = {},
                    onNavigateToWebAuth = { _, _ -> },
                    onOpenDirectMedia = { _, _ -> },
                    initialTab = MainComponent.Tab.BOOKMARKS,
                    homeFactory = { _, _ -> error("Home tab should not be instantiated") },
                    searchFactory = { childContext, onOutput ->
                        DefaultSearchComponent(
                            componentContext = childContext,
                            onOutput = onOutput,
                            storeFactory = searchStoreFactory,
                            deps = componentDeps,
                        )
                    },
                    bookmarksFactory = { childContext, onOutput ->
                        DefaultBookmarksComponent(
                            componentContext = childContext,
                            onOutput = onOutput,
                            storeFactory = bookmarksStoreFactory,
                            deps = componentDeps,
                        )
                    },
                    settingsFactory = { _ -> error("Settings tab should not be instantiated") },
                    settingsManager = settingsRepo,
                    googleDriveManager = driveRepo,
                    appDispatchers = testAppDispatchers,
                )

            val initialChild = mainComponent.childStack.value.active.instance
            assertTrue(initialChild is MainComponent.Child.Bookmarks)

            initialChild.component.onNavigateToSearch()

            val updatedChild = mainComponent.childStack.value.active.instance
            assertTrue(updatedChild is MainComponent.Child.Search)

            lifecycle.destroy()
        }
}
