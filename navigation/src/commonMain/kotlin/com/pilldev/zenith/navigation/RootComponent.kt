package com.pilldev.zenith.navigation

import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackHandlerOwner
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.feature.details.component.CharacterComponent
import com.pilldev.zenith.feature.details.component.DetailsComponent
import com.pilldev.zenith.feature.details.component.MangaComponent
import com.pilldev.zenith.feature.details.component.PersonComponent
import com.pilldev.zenith.feature.onboarding.component.OnboardingComponent
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.search.component.SearchComponent
import com.pilldev.zenith.feature.settings.component.BookmarkImportComponent
import com.pilldev.zenith.feature.settings.component.MemoryManagementComponent
import com.pilldev.zenith.feature.settings.component.ProviderSettingsComponent
import kotlinx.serialization.Serializable

public interface RootComponent : BackHandlerOwner {
    public val childStack: Value<ChildStack<*, Child>>
    public val overlaySlot: Value<ChildSlot<OverlayConfig, OverlayChild>>
    public val isReady: Value<Boolean>

    public fun onBack(): Boolean

    public fun openCommandPalette()

    public fun openShortcutsDialog()

    public fun dismissOverlay()

    public fun navigateToMain(tab: MainComponent.Tab? = null)

    public fun navigateToDetails(
        animeId: Int,
        transitionKey: String? = null,
        previewPoster: String? = null,
        previewName: String? = null,
    )

    public fun navigateToDetails(anime: Anime) {
        navigateToDetails(
            animeId = anime.id,
            transitionKey = "anime_${anime.id}",
            previewPoster = anime.displayPoster ?: anime.posterUrl ?: anime.poster?.originalUrl,
            previewName = anime.russian ?: anime.name,
        )
    }

    public fun navigateToCharacter(characterId: Int)

    public fun navigateToPerson(personId: Int)

    public fun navigateToManga(mangaId: Int)

    public fun openExternalUrl(url: String)

    public fun navigateToPlayer(
        animeId: Int,
        animeName: String = "",
        russianName: String? = null,
        initialEpisode: Int = 1,
        kind: String? = null,
        status: String? = null,
        totalEpisodes: Int = 0,
        episodesAired: Int? = null,
        isTestMode: Boolean = false,
        videoUrl: String? = null,
    )

    public fun navigateToPlayer(
        anime: Anime,
        episodeNumber: Int = 1,
        isTestMode: Boolean = false,
        videoUrl: String? = null,
    ) {
        navigateToPlayer(
            animeId = anime.id,
            animeName = anime.name,
            russianName = anime.russian,
            initialEpisode = episodeNumber,
            kind = anime.kind,
            status = anime.status,
            totalEpisodes = anime.episodes,
            episodesAired = anime.episodesAired,
            isTestMode = isTestMode,
            videoUrl = videoUrl,
        )
    }

    public fun navigateToProviderSettings(providerId: String)

    public fun navigateToWebAuth(
        url: String,
        providerId: String,
    )

    public fun navigateToBookmarkImport()

    public fun navigateToMemoryManagement()

    public fun navigateToBookmarks()

    public fun navigateToOnboarding()

    public fun handleOAuthResponse(responseUrl: String)

    public fun handleNotification(
        action: String?,
        animeId: Int? = null,
        episodeNumber: Int? = null,
        title: String? = null,
    )

    public fun handleDeepLink(uri: String): Boolean

    public sealed interface Child {
        public data object Splash : Child

        public class Onboarding(
            public val component: OnboardingComponent,
        ) : Child

        public class Main(
            public val component: MainComponent,
        ) : Child

        public class Details(
            public val component: DetailsComponent,
            public val animeId: Int,
            public val transitionKey: String?,
            public val previewPoster: String? = null,
            public val previewName: String? = null,
        ) : Child {
            public val anime: Anime
                get() =
                    Anime(
                        id = animeId,
                        name = previewName ?: "",
                        russian = previewName,
                    )
        }

        public class Player(
            public val component: PlayerComponent,
            public val animeId: Int,
            public val animeName: String,
            public val russianName: String?,
            public val initialEpisode: Int,
            public val kind: String?,
            public val status: String?,
            public val totalEpisodes: Int,
            public val episodesAired: Int?,
            public val isTestMode: Boolean = false,
            public val videoUrl: String? = null,
        ) : Child {
            public val episodeNumber: Int get() = initialEpisode
            public val anime: Anime
                get() =
                    Anime(
                        id = animeId,
                        name = animeName,
                        russian = russianName,
                        kind = kind,
                        status = status,
                        episodes = totalEpisodes,
                        episodesAired = episodesAired,
                    )
        }

        public class WebAuth(
            public val component: WebAuthComponent,
            public val url: String,
            public val providerId: String,
        ) : Child

        public class ProviderSettings(
            public val component: ProviderSettingsComponent,
            public val providerId: String,
        ) : Child {
            internal var settingsComponent: com.pilldev.zenith.feature.settings.component.SettingsComponent? = null
        }

        public class Search(
            public val component: SearchComponent,
        ) : Child

        public class BookmarkImport(
            public val component: BookmarkImportComponent,
        ) : Child

        public class MemoryManagement(
            public val component: MemoryManagementComponent,
        ) : Child

        public class Character(
            public val component: CharacterComponent,
            public val characterId: Int,
        ) : Child

        public class Person(
            public val component: PersonComponent,
            public val personId: Int,
        ) : Child

        public class Manga(
            public val component: MangaComponent,
            public val mangaId: Int,
        ) : Child
    }

    @Serializable
    public sealed interface Config {
        @Serializable
        public data object Splash : Config

        @Serializable
        public data object Onboarding : Config

        @Serializable
        public data class Main(
            val initialTab: MainComponent.Tab = MainComponent.Tab.HOME,
        ) : Config

        @Serializable
        public data class Details(
            val animeId: Int,
            val transitionKey: String? = null,
            val previewPoster: String? = null,
            val previewName: String? = null,
        ) : Config

        @Serializable
        public data class Character(
            val characterId: Int,
        ) : Config

        @Serializable
        public data class Person(
            val personId: Int,
        ) : Config

        @Serializable
        public data class Manga(
            val mangaId: Int,
        ) : Config

        @Serializable
        public data class Player(
            val animeId: Int,
            val animeName: String = "",
            val russianName: String? = null,
            val initialEpisode: Int = 1,
            val kind: String? = null,
            val status: String? = null,
            val totalEpisodes: Int = 0,
            val episodesAired: Int? = null,
            val isTestMode: Boolean = false,
            val videoUrl: String? = null,
        ) : Config

        @Serializable
        public data class WebAuth(
            val url: String,
            val providerId: String,
        ) : Config

        @Serializable
        public data class ProviderSettings(
            val providerId: String,
        ) : Config

        @Serializable
        public data object Search : Config

        @Serializable
        public data object BookmarkImport : Config

        @Serializable
        public data object MemoryManagement : Config
    }
}

@Serializable
public sealed interface OverlayConfig {
    @Serializable
    public data object CommandPalette : OverlayConfig

    @Serializable
    public data object ShortcutsCheatsheet : OverlayConfig
}

public sealed interface OverlayChild {
    public data object CommandPalette : OverlayChild

    public data object ShortcutsCheatsheet : OverlayChild
}
