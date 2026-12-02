@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.details.store

import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.states
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.Character
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeCharacterRepository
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

class CharacterStoreTest {
    private val testDispatcher = StandardTestDispatcher()

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private lateinit var characterRepository: FakeCharacterRepository
    private lateinit var factory: CharacterStoreFactory

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        characterRepository = FakeCharacterRepository()
        factory =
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
    fun initialState_loadsCharacterAutomaticallyViaBootstrapper() =
        runTest(testDispatcher) {
            val testChar = Character(
                id = 42,
                name = "Hori Kyouko",
                russian = "Кёко Хори",
                description = "Main heroine of Horimiya",
            )
            characterRepository.addCharacter(testChar)

            val store = factory.create(characterId = 42)
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val loaded = awaitItem()
                assertFalse(loaded.isLoading)
                assertNotNull(loaded.character)
                assertEquals(42, loaded.character.id)
                assertEquals("Hori Kyouko", loaded.character.name)
                assertEquals("Кёко Хори", loaded.character.russian)
                assertNull(loaded.error)
            }
        }

    @Test
    fun load_whenRepositoryFails_emitsErrorState() =
        runTest(testDispatcher) {
            characterRepository.shouldFail = true
            characterRepository.errorMessage = "Failed to fetch character from Catalog"

            val store = factory.create(characterId = 999)
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val errorState = awaitItem()
                assertFalse(errorState.isLoading)
                assertNull(errorState.character)
                assertEquals("Failed to fetch character from Catalog", errorState.error)
            }
        }

    @Test
    fun intentRefresh_reloadsCharacterSuccessfully() =
        runTest(testDispatcher) {
            characterRepository.shouldFail = true
            characterRepository.errorMessage = "Temporary 500 error"

            val store = factory.create(characterId = 100)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("Temporary 500 error", store.state.error)

            characterRepository.shouldFail = false
            characterRepository.addCharacter(Character(id = 100, name = "Miyamura Izumi"))

            store.accept(CharacterStore.Intent.Refresh)
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val reloaded = awaitItem()
                assertFalse(reloaded.isLoading)
                assertEquals("Miyamura Izumi", reloaded.character?.name)
                assertNull(reloaded.error)
            }
        }
}
