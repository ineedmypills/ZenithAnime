package com.pilldev.zenith.feature.settings.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.bind
import com.arkivanov.mvikotlin.extensions.coroutines.states
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.feature.settings.store.BookmarkImportStore
import com.pilldev.zenith.feature.settings.store.BookmarkImportStoreFactory
import me.tatarka.inject.annotations.Assisted
import me.tatarka.inject.annotations.Inject

public interface BookmarkImportComponent {
    public val models: Value<BookmarkImportStore.State>

    public fun onIntent(intent: BookmarkImportStore.Intent)

    public fun onBack()

    public sealed interface Output {
        public data object NavigateBack : Output
    }
}

public class DefaultBookmarkImportComponent
    @Inject
    constructor(
        @Assisted componentContext: ComponentContext,
        @Assisted private val onOutput: (BookmarkImportComponent.Output) -> Unit,
        private val appDispatchers: AppDispatchers,
        storeFactory: BookmarkImportStoreFactory,
    ) : BookmarkImportComponent,
        ComponentContext by componentContext {
        private val store = instanceKeeper.getStore { storeFactory.create() }
        private val _models = MutableValue(store.state)
        override val models: Value<BookmarkImportStore.State> = _models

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

        override fun onIntent(intent: BookmarkImportStore.Intent) {
            store.accept(intent)
        }

        override fun onBack() {
            onOutput(BookmarkImportComponent.Output.NavigateBack)
        }
    }
