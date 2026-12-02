@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.bookmarks.store

import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.states
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import com.pilldev.zenith.domain.testing.FakeAuthRepository
import com.pilldev.zenith.domain.testing.FakeBookmarkRepository
import com.pilldev.zenith.domain.testing.FakeDriveSyncRepository
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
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

class BookmarksStoreTest {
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
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadBookmarks_populatesBookmarksWithHorimiya() =
        runTest(testDispatcher) {
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val state = awaitItem()
                assertFalse(state.isLoading)
                assertEquals(1, state.bookmarks.size)
                val first = state.bookmarks.first()
                assertEquals(canonicalHorimiya.id, first.anime.id)
                assertEquals("Horimiya: Piece", first.anime.name)
                assertEquals("Хоримия: Кусочек", first.anime.russian)
                assertEquals("planned", first.status)
            }
        }

    @Test
    fun filterByStatus_updatesSelectedStatusInState() =
        runTest(testDispatcher) {
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.accept(BookmarksStore.Intent.FilterByStatus("watching"))
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val state = awaitItem()
                assertEquals("watching", state.selectedStatus)
            }
        }

    @Test
    fun updateBookmarkStatus_persistsInRepository() =
        runTest(testDispatcher) {
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.accept(BookmarksStore.Intent.UpdateBookmarkStatus(canonicalHorimiya, "watching"))
            testDispatcher.scheduler.advanceUntilIdle()

            val updated = bookmarkRepository.getBookmark(canonicalHorimiya.mediaId)
            assertEquals("watching", updated?.status)
        }

    @Test
    fun toggleBookmark_togglesExistingBookmarkToNull() =
        runTest(testDispatcher) {
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.accept(BookmarksStore.Intent.ToggleBookmark(canonicalHorimiya))
            testDispatcher.scheduler.advanceUntilIdle()

            val removed = bookmarkRepository.getBookmark(canonicalHorimiya.mediaId)
            assertEquals(null, removed)
        }

    @Test
    fun prefetchPosters_whenPosterProviderConfigured_updatesResolvedPostersInState() =
        runTest(testDispatcher) {
            playerSettingsRepository.setActivePosters(setOf("ProviderD"))
            playerSettingsRepository.setPosterFallbackOrder(listOf("ProviderD"))
            animeRepository.providerPosters["ProviderD"] = "https://example.com/poster.jpg"
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val state = awaitItem()
                assertEquals("https://example.com/poster.jpg", state.resolvedPosters[canonicalHorimiya.id])
            }
        }

    @Test
    fun initialState_whenDefaultBookmarkTabIsWatching_setsSelectedStatusToWatching() =
        runTest(testDispatcher) {
            playerSettingsRepository.setDefaultBookmarkTab("watching")
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val state = awaitItem()
                assertEquals("watching", state.selectedStatus)
            }
        }

    @Test
    fun prefetchPosters_withActivePosterAndEmptyFallbackOrder_populatesResolvedPosters() =
        runTest(testDispatcher) {
            playerSettingsRepository.setActivePosters(setOf("ProviderD"))
            playerSettingsRepository.setPosterFallbackOrder(emptyList())
            animeRepository.providerPosters["ProviderD"] = "https://example.com/poster.jpg"

            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("https://example.com/poster.jpg", store.state.resolvedPosters[canonicalHorimiya.id])
        }

    @Test
    fun prefetchPosters_withEmptyPosterProviders_populatesResolvedPostersKey() =
        runTest(testDispatcher) {
            playerSettingsRepository.setActivePosters(emptySet())
            playerSettingsRepository.setPosterFallbackOrder(emptyList())

            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            kotlin.test.assertTrue(store.state.resolvedPosters.containsKey(canonicalHorimiya.id))
            assertEquals(
                canonicalHorimiya.displayPoster ?: "",
                store.state.resolvedPosters[canonicalHorimiya.id],
            )
        }
}
