@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.details.store

import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.states
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.Person
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakePersonRepository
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

class PersonStoreTest {
    private val testDispatcher = StandardTestDispatcher()

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private lateinit var personRepository: FakePersonRepository
    private lateinit var factory: PersonStoreFactory

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        personRepository = FakePersonRepository()
        factory =
            PersonStoreFactory(
                storeFactory = DefaultStoreFactory(),
                personRepository = personRepository,
                appDispatchers = testAppDispatchers,
            )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_loadsPersonAutomaticallyViaBootstrapper() =
        runTest(testDispatcher) {
            val testPerson = Person(
                id = 123,
                name = "Haruka Tomatsu",
                russian = "Харука Томацу",
            )
            personRepository.addPerson(testPerson)

            val store = factory.create(personId = 123)
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val loaded = awaitItem()
                assertFalse(loaded.isLoading)
                assertNotNull(loaded.person)
                assertEquals(123, loaded.person.id)
                assertEquals("Haruka Tomatsu", loaded.person.name)
                assertEquals("Харука Томацу", loaded.person.russian)
                assertNull(loaded.error)
            }
        }

    @Test
    fun load_whenRepositoryFails_emitsErrorState() =
        runTest(testDispatcher) {
            personRepository.shouldFail = true
            personRepository.errorMessage = "Failed to fetch person from Catalog"

            val store = factory.create(personId = 999)
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val errorState = awaitItem()
                assertFalse(errorState.isLoading)
                assertNull(errorState.person)
                assertEquals("Failed to fetch person from Catalog", errorState.error)
            }
        }

    @Test
    fun intentRefresh_reloadsPersonSuccessfully() =
        runTest(testDispatcher) {
            personRepository.shouldFail = true
            personRepository.errorMessage = "Temporary network error"

            val store = factory.create(personId = 456)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("Temporary network error", store.state.error)

            personRepository.shouldFail = false
            personRepository.addPerson(Person(id = 456, name = "Koki Uchiyama", russian = "Коки Утияма"))

            store.accept(PersonStore.Intent.Refresh)
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val reloaded = awaitItem()
                assertFalse(reloaded.isLoading)
                assertEquals("Koki Uchiyama", reloaded.person?.name)
                assertEquals("Коки Утияма", reloaded.person?.russian)
                assertNull(reloaded.error)
            }
        }
}
