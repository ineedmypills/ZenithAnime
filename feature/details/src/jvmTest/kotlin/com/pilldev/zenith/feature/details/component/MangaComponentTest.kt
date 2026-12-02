@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.details.component

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.AnimeId
import com.pilldev.zenith.domain.model.CharacterId
import com.pilldev.zenith.domain.model.Manga
import com.pilldev.zenith.domain.model.PersonId
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeMangaRepository
import com.pilldev.zenith.feature.details.store.MangaStoreFactory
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

class MangaComponentTest {
    private val testDispatcher = StandardTestDispatcher()

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private lateinit var mangaRepository: FakeMangaRepository
    private lateinit var storeFactory: MangaStoreFactory

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        mangaRepository = FakeMangaRepository()
        storeFactory =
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
    fun models_reflectsStoreStateAutomatically() =
        runTest(testDispatcher) {
            val testManga = Manga(id = 54856, name = "Horimiya", russian = "Хоримия", score = 8.5)
            mangaRepository.addManga(testManga)

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultMangaComponent(
                    componentContext = context,
                    mangaId = 54856,
                    onOutput = {},
                    storeFactory = storeFactory,
                    appDispatchers = testAppDispatchers,
                )

            testDispatcher.scheduler.advanceUntilIdle()

            val state = component.models.value
            assertFalse(state.isLoading)
            assertNotNull(state.manga)
            assertEquals("Horimiya", state.manga.name)
            assertEquals("Хоримия", state.manga.russian)
            assertEquals(8.5, state.manga.score)

            lifecycle.destroy()
        }

    @Test
    fun navigationCallbacks_areInvokedCorrectly() =
        runTest(testDispatcher) {
            val outputs = mutableListOf<MangaComponent.Output>()

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultMangaComponent(
                    componentContext = context,
                    mangaId = 1,
                    onOutput = { outputs.add(it) },
                    storeFactory = storeFactory,
                    appDispatchers = testAppDispatchers,
                )

            component.onOutput(MangaComponent.Output.NavigateBack)
            assertEquals(listOf<MangaComponent.Output>(MangaComponent.Output.NavigateBack), outputs)

            component.onOutput(MangaComponent.Output.NavigateToAnime(AnimeId(54856)))
            assertEquals(
                listOf(
                    MangaComponent.Output.NavigateBack,
                    MangaComponent.Output.NavigateToAnime(AnimeId(54856)),
                ),
                outputs,
            )

            component.onOutput(MangaComponent.Output.NavigateToCharacter(CharacterId(42)))
            assertEquals(
                listOf(
                    MangaComponent.Output.NavigateBack,
                    MangaComponent.Output.NavigateToAnime(AnimeId(54856)),
                    MangaComponent.Output.NavigateToCharacter(CharacterId(42)),
                ),
                outputs,
            )

            component.onOutput(MangaComponent.Output.NavigateToPerson(PersonId(123)))
            assertEquals(
                listOf(
                    MangaComponent.Output.NavigateBack,
                    MangaComponent.Output.NavigateToAnime(AnimeId(54856)),
                    MangaComponent.Output.NavigateToCharacter(CharacterId(42)),
                    MangaComponent.Output.NavigateToPerson(PersonId(123)),
                ),
                outputs,
            )

            component.onOutput(MangaComponent.Output.OpenExternalUrl("https://example.com/mangas/1"))
            assertEquals(
                listOf(
                    MangaComponent.Output.NavigateBack,
                    MangaComponent.Output.NavigateToAnime(AnimeId(54856)),
                    MangaComponent.Output.NavigateToCharacter(CharacterId(42)),
                    MangaComponent.Output.NavigateToPerson(PersonId(123)),
                    MangaComponent.Output.OpenExternalUrl("https://example.com/mangas/1"),
                ),
                outputs,
            )

            lifecycle.destroy()
        }

    @Test
    fun onRefresh_triggersReloadInStore() =
        runTest(testDispatcher) {
            mangaRepository.shouldFail = true
            mangaRepository.errorMessage = "Failed first time"

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultMangaComponent(
                    componentContext = context,
                    mangaId = 99,
                    onOutput = {},
                    storeFactory = storeFactory,
                    appDispatchers = testAppDispatchers,
                )

            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals("Failed first time", component.models.value.error)

            mangaRepository.shouldFail = false
            mangaRepository.addManga(Manga(id = 99, name = "Bocchi the Rock!"))

            component.onRefresh()
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(
                "Bocchi the Rock!",
                component.models.value.manga
                    ?.name
            )
            assertEquals(null, component.models.value.error)

            lifecycle.destroy()
        }
}
