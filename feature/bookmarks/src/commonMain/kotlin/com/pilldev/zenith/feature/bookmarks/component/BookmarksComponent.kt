package com.pilldev.zenith.feature.bookmarks.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.feature.bookmarks.store.BookmarksStore
import com.pilldev.zenith.feature.bookmarks.store.BookmarksStoreFactory
import com.pilldev.zenith.ui.decompose.asValue
import com.pilldev.zenith.ui.di.ComponentDeps
import kotlinx.coroutines.flow.Flow
import me.tatarka.inject.annotations.Assisted
import me.tatarka.inject.annotations.Inject

public interface BookmarksComponent {
    public val models: Value<BookmarksStore.State>
    public val labels: Flow<BookmarksStore.Label>

    public fun onIntent(intent: BookmarksStore.Intent)

    public fun onNavigateToSettings()

    public fun onNavigateToSearch()

    public fun onAnimeClick(
        anime: Anime,
        transitionKey: String,
    )

    public sealed interface Output {
        public data object NavigateToSettings : Output

        public data object NavigateToSearch : Output

        public data class NavigateToDetails(
            val anime: Anime,
            val transitionKey: String,
        ) : Output
    }
}

public class DefaultBookmarksComponent
    @Inject
    constructor(
        @Assisted componentContext: ComponentContext,
        @Assisted private val onOutput: (BookmarksComponent.Output) -> Unit,
        storeFactory: BookmarksStoreFactory,
        private val deps: ComponentDeps,
    ) : BookmarksComponent,
        ComponentContext by componentContext {
        private val store = instanceKeeper.getStore { storeFactory.create() }

        override val models: Value<BookmarksStore.State> = asValue(store, deps.appDispatchers.main)

        override val labels: Flow<BookmarksStore.Label> = store.labels

        public override fun onIntent(intent: BookmarksStore.Intent) {
            store.accept(intent)
        }

        public override fun onNavigateToSettings() {
            onOutput(BookmarksComponent.Output.NavigateToSettings)
        }

        public override fun onNavigateToSearch() {
            onOutput(BookmarksComponent.Output.NavigateToSearch)
        }

        public override fun onAnimeClick(
            anime: Anime,
            transitionKey: String,
        ) {
            onOutput(BookmarksComponent.Output.NavigateToDetails(anime, transitionKey))
        }
    }
