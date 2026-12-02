@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.details.store

import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.states
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.Manga
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeMangaRepository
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class MangaStoreTest {
    private val testDispatcher = StandardTestDispatcher()

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private lateinit var mangaRepository: FakeMangaRepository
    private lateinit var factory: MangaStoreFactory

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        mangaRepository = FakeMangaRepository()
        factory =
            MangaStoreFactory(
                storeFactory = DefaultStoreFactory(),
                mangaRepository = mangaRepository,
                appDispatchers = testAppDispatchers,
            )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_loadsMangaAutomaticallyViaBootstrapper() =
        runTest(testDispatcher) {
            val testManga = Manga(
                id = 54856,
                name = "Horimiya",
                russian = "Хоримия",
                score = 8.5,
                chapters = 125,
                volumes = 16,
                status = "released",
            )
            mangaRepository.addManga(testManga)

            val store = factory.create(mangaId = 54856)
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val loaded = awaitItem()
                assertFalse(loaded.isLoading)
                assertNotNull(loaded.manga)
                assertEquals(54856, loaded.manga.id)
                assertEquals("Horimiya", loaded.manga.name)
                assertEquals("Хоримия", loaded.manga.russian)
                assertEquals(125, loaded.manga.chapters)
                assertEquals(16, loaded.manga.volumes)
                assertEquals(8.5, loaded.manga.score)
                assertNull(loaded.error)
            }
        }

    @Test
    fun load_whenRepositoryFails_emitsErrorState() =
        runTest(testDispatcher) {
            mangaRepository.shouldFail = true
            mangaRepository.errorMessage = "Manga not found on Catalog"

            val store = factory.create(mangaId = 404)
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val errorState = awaitItem()
                assertFalse(errorState.isLoading)
                assertNull(errorState.manga)
                assertEquals("Manga not found on Catalog", errorState.error)
            }
        }

    @Test
    fun intentRefresh_reloadsMangaSuccessfully() =
        runTest(testDispatcher) {
            mangaRepository.shouldFail = true
            mangaRepository.errorMessage = "Timeout error"

            val store = factory.create(mangaId = 777)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("Timeout error", store.state.error)

            mangaRepository.shouldFail = false
            mangaRepository.addManga(Manga(id = 777, name = "Bocchi the Rock!"))

            store.accept(MangaStore.Intent.Refresh)
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val reloaded = awaitItem()
                assertFalse(reloaded.isLoading)
                assertEquals("Bocchi the Rock!", reloaded.manga?.name)
                assertNull(reloaded.error)
            }
        }
}
