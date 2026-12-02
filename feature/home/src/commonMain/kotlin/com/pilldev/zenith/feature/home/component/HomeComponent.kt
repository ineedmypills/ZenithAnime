package com.pilldev.zenith.feature.home.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.feature.home.store.HomeStore
import com.pilldev.zenith.feature.home.store.HomeStoreFactory
import com.pilldev.zenith.ui.decompose.asValue
import com.pilldev.zenith.ui.di.ComponentDeps
import kotlinx.coroutines.flow.Flow
import me.tatarka.inject.annotations.Assisted
import me.tatarka.inject.annotations.Inject

/**
 * Interface representing the home tab component.
 */
public interface HomeComponent {
    /** The state model value. */
    public val models: Value<HomeStore.State>

    /** Store labels flow. */
    public val labels: Flow<HomeStore.Label>

    /** Accepts user intent to store. */
    public fun onIntent(intent: HomeStore.Intent)

    /** Navigate to search action. */
    public fun onSearchClick()

    /** Navigate to settings action. */
    public fun onOpenSettings()

    /** Open direct local or network media in player. */
    public fun onOpenDirectMedia(
        urlOrPath: String,
        title: String,
    )

    /** Navigate to details action. */
    public fun onAnimeClick(
        anime: Anime,
        transitionKey: String,
    )

    public sealed interface Output {
        public data object NavigateToSearch : Output

        public data object NavigateToSettings : Output

        public data class OpenDirectMedia(
            val urlOrPath: String,
            val title: String,
        ) : Output

        public data class NavigateToDetails(
            val anime: Anime,
            val transitionKey: String,
        ) : Output
    }
}

/**
 * Default implementation of [HomeComponent].
 */
public class DefaultHomeComponent
    @Inject
    constructor(
        @Assisted componentContext: ComponentContext,
        @Assisted private val onOutput: (HomeComponent.Output) -> Unit,
        storeFactory: HomeStoreFactory,
        private val deps: ComponentDeps,
    ) : HomeComponent,
        ComponentContext by componentContext {
        private val store = instanceKeeper.getStore { storeFactory.create() }

        override val models: Value<HomeStore.State> = asValue(store, deps.appDispatchers.main)

        override val labels: Flow<HomeStore.Label> = store.labels

        public override fun onIntent(intent: HomeStore.Intent) {
            store.accept(intent)
        }

        public override fun onSearchClick() {
            onOutput(HomeComponent.Output.NavigateToSearch)
        }

        public override fun onOpenSettings() {
            onOutput(HomeComponent.Output.NavigateToSettings)
        }

        public override fun onOpenDirectMedia(
            urlOrPath: String,
            title: String,
        ) {
            onOutput(HomeComponent.Output.OpenDirectMedia(urlOrPath, title))
        }

        public override fun onAnimeClick(
            anime: Anime,
            transitionKey: String,
        ) {
            onOutput(HomeComponent.Output.NavigateToDetails(anime, transitionKey))
        }
    }
