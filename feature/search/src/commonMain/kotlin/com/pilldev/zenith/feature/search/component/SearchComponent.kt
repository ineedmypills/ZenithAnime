package com.pilldev.zenith.feature.search.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.router.slot.SlotNavigation
import com.arkivanov.decompose.router.slot.activate
import com.arkivanov.decompose.router.slot.childSlot
import com.arkivanov.decompose.router.slot.dismiss
import com.arkivanov.decompose.value.Value
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.feature.search.store.SearchStore
import com.pilldev.zenith.feature.search.store.SearchStoreFactory
import com.pilldev.zenith.ui.decompose.asValue
import com.pilldev.zenith.ui.di.ComponentDeps
import kotlinx.serialization.Serializable
import me.tatarka.inject.annotations.Assisted
import me.tatarka.inject.annotations.Inject

/**
 * Interface representing the search tab component.
 */
public interface SearchComponent {
    /** The state model value. */
    public val models: Value<SearchStore.State>

    /** Decompose slot for filter sheet. */
    public val filtersSlot: Value<ChildSlot<*, FiltersChild>>

    /** Accepts user intent to store. */
    public fun onIntent(intent: SearchStore.Intent)

    /** Open filters bottom sheet. */
    public fun onOpenFilters()

    /** Dismiss filters bottom sheet. */
    public fun onDismissFilters()

    /** Navigate to settings action. */
    public fun onOpenSettings()

    /** Navigate to details action. */
    public fun onAnimeClick(
        anime: Anime,
        transitionKey: String,
    )

    public sealed interface FiltersChild {
        public data object Filters : FiltersChild
    }

    public sealed interface Output {
        public data object NavigateToSettings : Output

        public data class NavigateToDetails(
            val anime: Anime,
            val transitionKey: String,
        ) : Output
    }
}

@Serializable
private data object FiltersConfig

/**
 * Default implementation of [SearchComponent].
 */
public class DefaultSearchComponent
    @Inject
    constructor(
        @Assisted componentContext: ComponentContext,
        @Assisted private val onOutput: (SearchComponent.Output) -> Unit,
        storeFactory: SearchStoreFactory,
        private val deps: ComponentDeps,
    ) : SearchComponent,
        ComponentContext by componentContext {
        private val store = instanceKeeper.getStore { storeFactory.create() }
        private val filtersNavigation = SlotNavigation<FiltersConfig>()

        override val models: Value<SearchStore.State> = asValue(store, deps.appDispatchers.main)

        override val filtersSlot: Value<ChildSlot<*, SearchComponent.FiltersChild>> =
            childSlot(
                source = filtersNavigation,
                serializer = FiltersConfig.serializer(),
                handleBackButton = true,
                key = "FiltersSlot",
            ) { _, _ -> SearchComponent.FiltersChild.Filters }

        override fun onOpenFilters() {
            filtersNavigation.activate(FiltersConfig)
        }

        override fun onDismissFilters() {
            filtersNavigation.dismiss()
        }

        public override fun onOpenSettings() {
            onOutput(SearchComponent.Output.NavigateToSettings)
        }

        public override fun onIntent(intent: SearchStore.Intent) {
            store.accept(intent)
        }

        public override fun onAnimeClick(
            anime: Anime,
            transitionKey: String,
        ) {
            onOutput(SearchComponent.Output.NavigateToDetails(anime, transitionKey))
        }
    }
