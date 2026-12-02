package com.pilldev.zenith.feature.search.store

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import me.tatarka.inject.annotations.Inject

public class SearchStoreFactory
    @Inject
    constructor(
        private val storeFactory: StoreFactory,
        private val repository: AnimeRepository,
        private val playerSettings: PlayerSettingsRepository,
        private val providerRegistry: com.pilldev.zenith.domain.repository.ProviderRegistry,
        private val appDispatchers: AppDispatchers,
    ) {
        public fun create(): SearchStore =
            object :
                SearchStore,
                Store<SearchStore.Intent, SearchStore.State, SearchStore.Label> by storeFactory.create(
                    name = "SearchStore",
                    initialState = SearchStore.State(),
                    bootstrapper = SimpleBootstrapper(Unit),
                    executorFactory = { SearchStoreExecutor(repository, playerSettings, providerRegistry, appDispatchers) },
                    reducer = SearchStoreReducer,
                ) {}
    }
