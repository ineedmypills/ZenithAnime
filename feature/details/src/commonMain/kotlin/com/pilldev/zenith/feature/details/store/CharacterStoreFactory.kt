package com.pilldev.zenith.feature.details.store

import arrow.core.Either
import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.pilldev.zenith.domain.model.Character
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.CharacterRepository
import kotlinx.coroutines.launch
import me.tatarka.inject.annotations.Inject

public class CharacterStoreFactory
    @Inject
    constructor(
        private val storeFactory: StoreFactory,
        private val characterRepository: CharacterRepository,
        private val appDispatchers: AppDispatchers,
    ) {
        public fun create(characterId: Int): CharacterStore =
            object :
                CharacterStore,
                Store<CharacterStore.Intent, CharacterStore.State, CharacterStore.Label> by storeFactory.create(
                    name = "CharacterStore_$characterId",
                    initialState = CharacterStore.State(isLoading = true),
                    bootstrapper = SimpleBootstrapper(Unit),
                    executorFactory = { ExecutorImpl(characterId) },
                    reducer = ReducerImpl,
                ) {}

        private sealed interface Message {
            data object Loading : Message

            data class Loaded(
                val character: Character
            ) : Message

            data class Error(
                val error: String
            ) : Message
        }

        private inner class ExecutorImpl(
            private val characterId: Int
        ) : CoroutineExecutor<CharacterStore.Intent, Unit, CharacterStore.State, Message, CharacterStore.Label>(
                appDispatchers.main
            ) {
            override fun executeAction(action: Unit) {
                load()
            }

            override fun executeIntent(intent: CharacterStore.Intent) {
                when (intent) {
                    CharacterStore.Intent.Refresh -> load()
                }
            }

            private fun load() {
                scope.launch {
                    dispatch(Message.Loading)
                    when (val result = characterRepository.getCharacter(characterId)) {
                        is Either.Right -> dispatch(Message.Loaded(result.value))
                        is Either.Left -> dispatch(Message.Error(result.value.message))
                    }
                }
            }
        }

        private object ReducerImpl : Reducer<CharacterStore.State, Message> {
            override fun CharacterStore.State.reduce(msg: Message): CharacterStore.State =
                when (msg) {
                    is Message.Loading -> copy(isLoading = true, error = null)
                    is Message.Loaded -> copy(isLoading = false, character = msg.character, error = null)
                    is Message.Error -> copy(isLoading = false, error = msg.error)
                }
        }
    }
