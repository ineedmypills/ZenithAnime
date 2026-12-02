package com.pilldev.zenith.feature.details.store

import arrow.core.Either
import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.pilldev.zenith.domain.model.Person
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.PersonRepository
import kotlinx.coroutines.launch
import me.tatarka.inject.annotations.Inject

public class PersonStoreFactory
    @Inject
    constructor(
        private val storeFactory: StoreFactory,
        private val personRepository: PersonRepository,
        private val appDispatchers: AppDispatchers,
    ) {
        public fun create(personId: Int): PersonStore =
            object :
                PersonStore,
                Store<PersonStore.Intent, PersonStore.State, PersonStore.Label> by storeFactory.create(
                    name = "PersonStore_$personId",
                    initialState = PersonStore.State(isLoading = true),
                    bootstrapper = SimpleBootstrapper(Unit),
                    executorFactory = { ExecutorImpl(personId) },
                    reducer = ReducerImpl,
                ) {}

        private sealed interface Message {
            data object Loading : Message

            data class Loaded(
                val person: Person
            ) : Message

            data class Error(
                val error: String
            ) : Message
        }

        private inner class ExecutorImpl(
            private val personId: Int
        ) : CoroutineExecutor<PersonStore.Intent, Unit, PersonStore.State, Message, PersonStore.Label>(
                appDispatchers.main
            ) {
            override fun executeAction(action: Unit) {
                load()
            }

            override fun executeIntent(intent: PersonStore.Intent) {
                when (intent) {
                    PersonStore.Intent.Refresh -> load()
                }
            }

            private fun load() {
                scope.launch {
                    dispatch(Message.Loading)
                    when (val result = personRepository.getPerson(personId)) {
                        is Either.Right -> dispatch(Message.Loaded(result.value))
                        is Either.Left -> dispatch(Message.Error(result.value.message))
                    }
                }
            }
        }

        private object ReducerImpl : Reducer<PersonStore.State, Message> {
            override fun PersonStore.State.reduce(msg: Message): PersonStore.State =
                when (msg) {
                    is Message.Loading -> copy(isLoading = true, error = null)
                    is Message.Loaded -> copy(isLoading = false, person = msg.person, error = null)
                    is Message.Error -> copy(isLoading = false, error = msg.error)
                }
        }
    }
