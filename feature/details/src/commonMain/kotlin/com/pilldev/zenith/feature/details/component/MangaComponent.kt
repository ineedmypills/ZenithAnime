package com.pilldev.zenith.feature.details.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.pilldev.zenith.domain.model.AnimeId
import com.pilldev.zenith.domain.model.CharacterId
import com.pilldev.zenith.domain.model.PersonId
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.feature.details.store.MangaStore
import com.pilldev.zenith.feature.details.store.MangaStoreFactory
import com.pilldev.zenith.ui.decompose.asValue
import me.tatarka.inject.annotations.Assisted
import me.tatarka.inject.annotations.Inject

public interface MangaComponent {
    public val models: Value<MangaStore.State>

    public fun onOutput(output: Output)

    public fun onRefresh()

    public sealed interface Output {
        public data object NavigateBack : Output

        public data class NavigateToAnime(
            val animeId: AnimeId
        ) : Output

        public data class NavigateToCharacter(
            val characterId: CharacterId
        ) : Output

        public data class NavigateToPerson(
            val personId: PersonId
        ) : Output

        public data class OpenExternalUrl(
            val url: String
        ) : Output
    }
}

public class DefaultMangaComponent
    @Inject
    constructor(
        @Assisted componentContext: ComponentContext,
        @Assisted private val mangaId: Int,
        @Assisted private val onOutput: (MangaComponent.Output) -> Unit,
        storeFactory: MangaStoreFactory,
        private val appDispatchers: AppDispatchers,
    ) : MangaComponent,
        ComponentContext by componentContext {
        private val store = instanceKeeper.getStore { storeFactory.create(mangaId) }
        override val models: Value<MangaStore.State> = asValue(store, appDispatchers.main)

        override fun onOutput(output: MangaComponent.Output): Unit = onOutput.invoke(output)

        override fun onRefresh(): Unit = store.accept(MangaStore.Intent.Refresh)
    }
