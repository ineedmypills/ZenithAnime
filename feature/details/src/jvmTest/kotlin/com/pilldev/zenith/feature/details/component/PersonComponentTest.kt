@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.details.component

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.AnimeId
import com.pilldev.zenith.domain.model.CharacterId
import com.pilldev.zenith.domain.model.MangaId
import com.pilldev.zenith.domain.model.Person
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakePersonRepository
import com.pilldev.zenith.feature.details.store.PersonStoreFactory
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

class PersonComponentTest {
    private val testDispatcher = StandardTestDispatcher()

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private lateinit var personRepository: FakePersonRepository
    private lateinit var storeFactory: PersonStoreFactory

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        personRepository = FakePersonRepository()
        storeFactory =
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
    fun models_reflectsStoreStateAutomatically() =
        runTest(testDispatcher) {
            val testPerson = Person(id = 123, name = "Haruka Tomatsu", russian = "Харука Томацу")
            personRepository.addPerson(testPerson)

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultPersonComponent(
                    componentContext = context,
                    personId = 123,
                    onOutput = {},
                    storeFactory = storeFactory,
                    appDispatchers = testAppDispatchers,
                )

            testDispatcher.scheduler.advanceUntilIdle()

            val state = component.models.value
            assertFalse(state.isLoading)
            assertNotNull(state.person)
            assertEquals("Haruka Tomatsu", state.person.name)
            assertEquals("Харука Томацу", state.person.russian)

            lifecycle.destroy()
        }

    @Test
    fun navigationCallbacks_areInvokedCorrectly() =
        runTest(testDispatcher) {
            val outputs = mutableListOf<PersonComponent.Output>()

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultPersonComponent(
                    componentContext = context,
                    personId = 1,
                    onOutput = { outputs.add(it) },
                    storeFactory = storeFactory,
                    appDispatchers = testAppDispatchers,
                )

            component.onOutput(PersonComponent.Output.NavigateBack)
            assertEquals(listOf<PersonComponent.Output>(PersonComponent.Output.NavigateBack), outputs)

            component.onOutput(PersonComponent.Output.NavigateToAnime(AnimeId(54856)))
            assertEquals(
                listOf(
                    PersonComponent.Output.NavigateBack,
                    PersonComponent.Output.NavigateToAnime(AnimeId(54856)),
                ),
                outputs,
            )

            component.onOutput(PersonComponent.Output.NavigateToCharacter(CharacterId(42)))
            assertEquals(
                listOf(
                    PersonComponent.Output.NavigateBack,
                    PersonComponent.Output.NavigateToAnime(AnimeId(54856)),
                    PersonComponent.Output.NavigateToCharacter(CharacterId(42)),
                ),
                outputs,
            )

            component.onOutput(PersonComponent.Output.NavigateToManga(MangaId(777)))
            assertEquals(
                listOf(
                    PersonComponent.Output.NavigateBack,
                    PersonComponent.Output.NavigateToAnime(AnimeId(54856)),
                    PersonComponent.Output.NavigateToCharacter(CharacterId(42)),
                    PersonComponent.Output.NavigateToManga(MangaId(777)),
                ),
                outputs,
            )

            component.onOutput(PersonComponent.Output.OpenExternalUrl("https://example.com/people/1"))
            assertEquals(
                listOf(
                    PersonComponent.Output.NavigateBack,
                    PersonComponent.Output.NavigateToAnime(AnimeId(54856)),
                    PersonComponent.Output.NavigateToCharacter(CharacterId(42)),
                    PersonComponent.Output.NavigateToManga(MangaId(777)),
                    PersonComponent.Output.OpenExternalUrl("https://example.com/people/1"),
                ),
                outputs,
            )

            lifecycle.destroy()
        }

    @Test
    fun onRefresh_triggersReloadInStore() =
        runTest(testDispatcher) {
            personRepository.shouldFail = true
            personRepository.errorMessage = "Failed first time"

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultPersonComponent(
                    componentContext = context,
                    personId = 99,
                    onOutput = {},
                    storeFactory = storeFactory,
                    appDispatchers = testAppDispatchers,
                )

            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals("Failed first time", component.models.value.error)

            personRepository.shouldFail = false
            personRepository.addPerson(Person(id = 99, name = "Koki Uchiyama", russian = "Коки Утияма"))

            component.onRefresh()
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(
                "Koki Uchiyama",
                component.models.value.person
                    ?.name
            )
            assertEquals(null, component.models.value.error)

            lifecycle.destroy()
        }
}
