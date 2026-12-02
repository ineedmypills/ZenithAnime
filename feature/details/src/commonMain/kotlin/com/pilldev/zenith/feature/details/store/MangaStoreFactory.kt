package com.pilldev.zenith.feature.details.store

import arrow.core.Either
import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.pilldev.zenith.domain.model.Manga
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.MangaRepository
import kotlinx.coroutines.launch
import me.tatarka.inject.annotations.Inject

public class MangaStoreFactory
    @Inject
    constructor(
        private val storeFactory: StoreFactory,
        private val mangaRepository: MangaRepository,
        private val appDispatchers: AppDispatchers,
    ) {
        public fun create(mangaId: Int): MangaStore =
            object :
                MangaStore,
                Store<MangaStore.Intent, MangaStore.State, MangaStore.Label> by storeFactory.create(
                    name = "MangaStore_$mangaId",
                    initialState = MangaStore.State(isLoading = true),
                    bootstrapper = SimpleBootstrapper(Unit),
                    executorFactory = { ExecutorImpl(mangaId) },
                    reducer = ReducerImpl,
                ) {}

        private sealed interface Message {
            data object Loading : Message

            data class Loaded(
                val manga: Manga
            ) : Message

            data class Error(
                val error: String
            ) : Message
        }

        private inner class ExecutorImpl(
            private val mangaId: Int
        ) : CoroutineExecutor<MangaStore.Intent, Unit, MangaStore.State, Message, MangaStore.Label>(
                appDispatchers.main
            ) {
            override fun executeAction(action: Unit) {
                load()
            }

            override fun executeIntent(intent: MangaStore.Intent) {
                when (intent) {
                    MangaStore.Intent.Refresh -> load()
                }
            }

            private fun load() {
                scope.launch {
                    dispatch(Message.Loading)
                    when (val result = mangaRepository.getManga(mangaId)) {
                        is Either.Right -> dispatch(Message.Loaded(result.value))
                        is Either.Left -> dispatch(Message.Error(result.value.message))
                    }
                }
            }
        }

        private object ReducerImpl : Reducer<MangaStore.State, Message> {
            override fun MangaStore.State.reduce(msg: Message): MangaStore.State =
                when (msg) {
                    is Message.Loading -> copy(isLoading = true, error = null)
                    is Message.Loaded -> copy(isLoading = false, manga = msg.manga, error = null)
                    is Message.Error -> copy(isLoading = false, error = msg.error)
                }
        }
    }
