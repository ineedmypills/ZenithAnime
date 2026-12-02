package com.pilldev.zenith.feature.details.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.pilldev.zenith.domain.model.AnimeId
import com.pilldev.zenith.domain.model.MangaId
import com.pilldev.zenith.domain.model.PersonId
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.feature.details.store.CharacterStore
import com.pilldev.zenith.feature.details.store.CharacterStoreFactory
import com.pilldev.zenith.ui.decompose.asValue
import me.tatarka.inject.annotations.Assisted
import me.tatarka.inject.annotations.Inject

public interface CharacterComponent {
    public val models: Value<CharacterStore.State>

    public fun onOutput(output: Output)

    public fun onRefresh()

    public sealed interface Output {
        public data object NavigateBack : Output

        public data class NavigateToAnime(
            val animeId: AnimeId
        ) : Output

        public data class NavigateToPerson(
            val personId: PersonId
        ) : Output

        public data class NavigateToManga(
            val mangaId: MangaId
        ) : Output

        public data class OpenExternalUrl(
            val url: String
        ) : Output
    }
}

public class DefaultCharacterComponent
    @Inject
    constructor(
        @Assisted componentContext: ComponentContext,
        @Assisted private val characterId: Int,
        @Assisted private val onOutput: (CharacterComponent.Output) -> Unit,
        storeFactory: CharacterStoreFactory,
        private val appDispatchers: AppDispatchers,
    ) : CharacterComponent,
        ComponentContext by componentContext {
        private val store = instanceKeeper.getStore { storeFactory.create(characterId) }
        override val models: Value<CharacterStore.State> = asValue(store, appDispatchers.main)

        override fun onOutput(output: CharacterComponent.Output): Unit = onOutput.invoke(output)

        override fun onRefresh(): Unit = store.accept(CharacterStore.Intent.Refresh)
    }
