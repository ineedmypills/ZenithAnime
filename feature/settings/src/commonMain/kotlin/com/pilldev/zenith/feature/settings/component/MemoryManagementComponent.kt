package com.pilldev.zenith.feature.settings.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.bind
import com.arkivanov.mvikotlin.extensions.coroutines.states
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.feature.settings.store.MemoryManagementStore
import com.pilldev.zenith.feature.settings.store.MemoryManagementStoreFactory
import me.tatarka.inject.annotations.Assisted
import me.tatarka.inject.annotations.Inject

public interface MemoryManagementComponent {
    val models: Value<MemoryManagementStore.State>

    fun onIntent(intent: MemoryManagementStore.Intent)

    fun onBack()

    public sealed interface Output {
        public data object NavigateBack : Output
    }
}

public class DefaultMemoryManagementComponent
    @Inject
    constructor(
        @Assisted componentContext: ComponentContext,
        @Assisted private val onOutput: (MemoryManagementComponent.Output) -> Unit,
        private val appDispatchers: AppDispatchers,
        storeFactory: MemoryManagementStoreFactory,
    ) : MemoryManagementComponent,
        ComponentContext by componentContext {
        private val store = instanceKeeper.getStore { storeFactory.create() }
        private val _models = MutableValue(store.state)
        override val models: Value<MemoryManagementStore.State> = _models

        init {
            val binder =
                bind(appDispatchers.main) {
                    store.states bindTo { state ->
                        _models.value = state
                    }
                }
            binder.start()
            lifecycle.doOnDestroy {
                binder.stop()
            }
        }

        override fun onIntent(intent: MemoryManagementStore.Intent) {
            store.accept(intent)
        }

        override fun onBack() {
            onOutput(MemoryManagementComponent.Output.NavigateBack)
        }
    }
