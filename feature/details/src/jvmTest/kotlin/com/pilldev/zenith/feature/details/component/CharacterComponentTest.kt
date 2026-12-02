@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.details.component

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.AnimeId
import com.pilldev.zenith.domain.model.Character
import com.pilldev.zenith.domain.model.MangaId
import com.pilldev.zenith.domain.model.PersonId
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeCharacterRepository
import com.pilldev.zenith.feature.details.store.CharacterStoreFactory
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

class CharacterComponentTest {
    private val testDispatcher = StandardTestDispatcher()

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private lateinit var characterRepository: FakeCharacterRepository
    private lateinit var storeFactory: CharacterStoreFactory

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        characterRepository = FakeCharacterRepository()
        storeFactory =
            CharacterStoreFactory(
                storeFactory = DefaultStoreFactory(),
                characterRepository = characterRepository,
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
            val testChar = Character(id = 42, name = "Hori Kyouko", russian = "Кёко Хори")
            characterRepository.addCharacter(testChar)

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultCharacterComponent(
                    componentContext = context,
                    characterId = 42,
                    onOutput = {},
                    storeFactory = storeFactory,
                    appDispatchers = testAppDispatchers,
                )

            testDispatcher.scheduler.advanceUntilIdle()

            val state = component.models.value
            assertFalse(state.isLoading)
            assertNotNull(state.character)
            assertEquals("Hori Kyouko", state.character.name)
            assertEquals("Кёко Хори", state.character.russian)

            lifecycle.destroy()
        }

    @Test
    fun navigationCallbacks_areInvokedCorrectly() =
        runTest(testDispatcher) {
            val outputs = mutableListOf<CharacterComponent.Output>()

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultCharacterComponent(
                    componentContext = context,
                    characterId = 1,
                    onOutput = { outputs.add(it) },
                    storeFactory = storeFactory,
                    appDispatchers = testAppDispatchers,
                )

            component.onOutput(CharacterComponent.Output.NavigateBack)
            assertEquals(listOf<CharacterComponent.Output>(CharacterComponent.Output.NavigateBack), outputs)

            component.onOutput(CharacterComponent.Output.NavigateToAnime(AnimeId(54856)))
            assertEquals(
                listOf(
                    CharacterComponent.Output.NavigateBack,
                    CharacterComponent.Output.NavigateToAnime(AnimeId(54856)),
                ),
                outputs,
            )

            component.onOutput(CharacterComponent.Output.NavigateToPerson(PersonId(123)))
            assertEquals(
                listOf(
                    CharacterComponent.Output.NavigateBack,
                    CharacterComponent.Output.NavigateToAnime(AnimeId(54856)),
                    CharacterComponent.Output.NavigateToPerson(PersonId(123)),
                ),
                outputs,
            )

            component.onOutput(CharacterComponent.Output.NavigateToManga(MangaId(777)))
            assertEquals(
                listOf(
                    CharacterComponent.Output.NavigateBack,
                    CharacterComponent.Output.NavigateToAnime(AnimeId(54856)),
                    CharacterComponent.Output.NavigateToPerson(PersonId(123)),
                    CharacterComponent.Output.NavigateToManga(MangaId(777)),
                ),
                outputs,
            )

            component.onOutput(CharacterComponent.Output.OpenExternalUrl("https://example.com/characters/1"))
            assertEquals(
                listOf(
                    CharacterComponent.Output.NavigateBack,
                    CharacterComponent.Output.NavigateToAnime(AnimeId(54856)),
                    CharacterComponent.Output.NavigateToPerson(PersonId(123)),
                    CharacterComponent.Output.NavigateToManga(MangaId(777)),
                    CharacterComponent.Output.OpenExternalUrl("https://example.com/characters/1"),
                ),
                outputs,
            )

            lifecycle.destroy()
        }

    @Test
    fun onRefresh_triggersReloadInStore() =
        runTest(testDispatcher) {
            characterRepository.shouldFail = true
            characterRepository.errorMessage = "Failed first time"

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultCharacterComponent(
                    componentContext = context,
                    characterId = 99,
                    onOutput = {},
                    storeFactory = storeFactory,
                    appDispatchers = testAppDispatchers,
                )

            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals("Failed first time", component.models.value.error)

            characterRepository.shouldFail = false
            characterRepository.addCharacter(Character(id = 99, name = "Izumi Miyamura"))

            component.onRefresh()
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(
                "Izumi Miyamura",
                component.models.value.character
                    ?.name
            )
            assertEquals(null, component.models.value.error)

            lifecycle.destroy()
        }
}
