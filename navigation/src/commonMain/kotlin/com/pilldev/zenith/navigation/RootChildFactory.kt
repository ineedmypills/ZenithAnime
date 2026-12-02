package com.pilldev.zenith.navigation

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.pushNew
import com.pilldev.zenith.feature.details.component.CharacterComponent
import com.pilldev.zenith.feature.details.component.DefaultDetailsComponent
import com.pilldev.zenith.feature.details.component.MangaComponent
import com.pilldev.zenith.feature.details.component.PersonComponent
import com.pilldev.zenith.feature.onboarding.component.DefaultOnboardingComponent
import com.pilldev.zenith.feature.player.component.DefaultPlayerComponent
import com.pilldev.zenith.feature.search.component.SearchComponent
import com.pilldev.zenith.feature.settings.component.BookmarkImportComponent
import com.pilldev.zenith.feature.settings.component.DefaultProviderSettingsComponent
import com.pilldev.zenith.feature.settings.component.DefaultSettingsComponent
import com.pilldev.zenith.feature.settings.component.MemoryManagementComponent

internal class RootChildFactory(
    private val navigation: StackNavigation<RootComponent.Config>,
    private val rootNavigator: RootComponent,
    private val onboardingFactory: (ComponentContext) -> DefaultOnboardingComponent,
    private val mainFactory: MainFactory,
    private val detailsFactory: (ComponentContext) -> DefaultDetailsComponent,
    private val characterFactory: CharacterFactory,
    private val personFactory: PersonFactory,
    private val mangaFactory: MangaFactory,
    private val playerFactory: (ComponentContext) -> DefaultPlayerComponent,
    private val searchFactory: SearchFactory,
    private val providerSettingsFactory: (ComponentContext, providerId: String) -> DefaultProviderSettingsComponent,
    private val settingsFactory: (ComponentContext) -> DefaultSettingsComponent,
    private val webAuthFactory: WebAuthFactory,
    private val bookmarkImportFactory: BookmarkImportFactory,
    private val memoryManagementFactory: MemoryManagementFactory,
) {
    fun createChild(
        config: RootComponent.Config,
        context: ComponentContext,
    ): RootComponent.Child =
        when (config) {
            is RootComponent.Config.Details -> createDetailsChild(config, context)
            is RootComponent.Config.Character -> createCharacterChild(config, context)
            is RootComponent.Config.Person -> createPersonChild(config, context)
            is RootComponent.Config.Manga -> createMangaChild(config, context)
            is RootComponent.Config.Player -> createPlayerChild(config, context)
            is RootComponent.Config.WebAuth -> createWebAuthChild(config, context)
            is RootComponent.Config.ProviderSettings -> createProviderSettingsChild(config, context)
            is RootComponent.Config.Main -> createMainChild(config, context)
            else -> createStaticChild(config, context)
        }

    private fun createCharacterChild(
        config: RootComponent.Config.Character,
        context: ComponentContext,
    ) = RootComponent.Child.Character(
        characterFactory(
            context,
            config.characterId,
        ) { output ->
            when (output) {
                is CharacterComponent.Output.NavigateBack -> navigation.pop()
                is CharacterComponent.Output.NavigateToAnime ->
                    rootNavigator.navigateToDetails(output.animeId.value, "anime_${output.animeId.value}")
                is CharacterComponent.Output.NavigateToPerson ->
                    rootNavigator.navigateToPerson(output.personId.value)
                is CharacterComponent.Output.NavigateToManga ->
                    rootNavigator.navigateToManga(output.mangaId.value)
                is CharacterComponent.Output.OpenExternalUrl ->
                    rootNavigator.openExternalUrl(output.url)
            }
        },
        characterId = config.characterId,
    )

    private fun createPersonChild(
        config: RootComponent.Config.Person,
        context: ComponentContext,
    ) = RootComponent.Child.Person(
        personFactory(
            context,
            config.personId,
        ) { output ->
            when (output) {
                is PersonComponent.Output.NavigateBack -> navigation.pop()
                is PersonComponent.Output.NavigateToAnime ->
                    rootNavigator.navigateToDetails(output.animeId.value, "anime_${output.animeId.value}")
                is PersonComponent.Output.NavigateToCharacter ->
                    rootNavigator.navigateToCharacter(output.characterId.value)
                is PersonComponent.Output.NavigateToManga ->
                    rootNavigator.navigateToManga(output.mangaId.value)
                is PersonComponent.Output.OpenExternalUrl ->
                    rootNavigator.openExternalUrl(output.url)
            }
        },
        personId = config.personId,
    )

    private fun createMangaChild(
        config: RootComponent.Config.Manga,
        context: ComponentContext,
    ) = RootComponent.Child.Manga(
        mangaFactory(
            context,
            config.mangaId,
        ) { output ->
            when (output) {
                is MangaComponent.Output.NavigateBack -> navigation.pop()
                is MangaComponent.Output.NavigateToAnime ->
                    rootNavigator.navigateToDetails(output.animeId.value, "anime_${output.animeId.value}")
                is MangaComponent.Output.NavigateToCharacter ->
                    rootNavigator.navigateToCharacter(output.characterId.value)
                is MangaComponent.Output.NavigateToPerson ->
                    rootNavigator.navigateToPerson(output.personId.value)
                is MangaComponent.Output.OpenExternalUrl ->
                    rootNavigator.openExternalUrl(output.url)
            }
        },
        mangaId = config.mangaId,
    )

    private fun createDetailsChild(
        config: RootComponent.Config.Details,
        context: ComponentContext,
    ) = RootComponent.Child.Details(
        detailsFactory(context),
        animeId = config.animeId,
        transitionKey = config.transitionKey,
        previewPoster = config.previewPoster,
        previewName = config.previewName,
    )

    private fun createPlayerChild(
        config: RootComponent.Config.Player,
        context: ComponentContext,
    ) = RootComponent.Child.Player(
        playerFactory(context),
        animeId = config.animeId,
        animeName = config.animeName,
        russianName = config.russianName,
        initialEpisode = config.initialEpisode,
        kind = config.kind,
        status = config.status,
        totalEpisodes = config.totalEpisodes,
        episodesAired = config.episodesAired,
        isTestMode = config.isTestMode,
        videoUrl = config.videoUrl,
    )

    private fun createWebAuthChild(
        config: RootComponent.Config.WebAuth,
        context: ComponentContext,
    ) = RootComponent.Child.WebAuth(
        webAuthFactory(context, config.url, config.providerId) { navigation.pop() },
        url = config.url,
        providerId = config.providerId,
    )

    private fun createProviderSettingsChild(
        config: RootComponent.Config.ProviderSettings,
        context: ComponentContext,
    ): RootComponent.Child.ProviderSettings {
        val child =
            RootComponent.Child.ProviderSettings(
                component = providerSettingsFactory(context, config.providerId),
                providerId = config.providerId,
            )
        if (resolveProviderRouteDestination(config.providerId) != ProviderRouteDestination.PROVIDER_SETTINGS) {
            child.settingsComponent = settingsFactory(context)
        }
        return child
    }

    private fun createStaticChild(
        config: RootComponent.Config,
        context: ComponentContext,
    ): RootComponent.Child =
        when (config) {
            RootComponent.Config.Splash -> RootComponent.Child.Splash
            RootComponent.Config.Onboarding -> RootComponent.Child.Onboarding(onboardingFactory(context))
            RootComponent.Config.Search ->
                RootComponent.Child.Search(
                    searchFactory(context) { output ->
                        when (output) {
                            is SearchComponent.Output.NavigateToDetails ->
                                navigation.pushNew(
                                    RootComponent.Config.Details(
                                        output.anime.id,
                                        output.transitionKey,
                                        output.anime.displayPoster ?: output.anime.posterUrl ?: output.anime.poster?.originalUrl,
                                        output.anime.russian ?: output.anime.name,
                                    ),
                                )
                            SearchComponent.Output.NavigateToSettings ->
                                navigation.pushNew(RootComponent.Config.ProviderSettings("community"))
                        }
                    },
                )
            RootComponent.Config.BookmarkImport -> RootComponent.Child.BookmarkImport(
                bookmarkImportFactory(context) { output ->
                    when (output) {
                        BookmarkImportComponent.Output.NavigateBack -> navigation.pop()
                    }
                },
            )
            RootComponent.Config.MemoryManagement ->
                RootComponent.Child.MemoryManagement(
                    memoryManagementFactory(context) { output ->
                        when (output) {
                            MemoryManagementComponent.Output.NavigateBack -> navigation.pop()
                        }
                    },
                )
            else -> error("Not a static config: $config")
        }

    private fun createMainChild(
        config: RootComponent.Config.Main,
        context: ComponentContext,
    ) = RootComponent.Child.Main(
        mainFactory(
            context,
            { navigation.pushNew(RootComponent.Config.Search) },
            { anime, key ->
                navigation.pushNew(
                    RootComponent.Config.Details(
                        anime.id,
                        key,
                        anime.displayPoster ?: anime.posterUrl ?: anime.poster?.originalUrl,
                        anime.russian ?: anime.name,
                    ),
                )
            },
            { providerId -> navigation.pushNew(RootComponent.Config.ProviderSettings(providerId)) },
            { url, providerId -> navigation.pushNew(RootComponent.Config.WebAuth(url, providerId)) },
            { urlOrPath, title ->
                rootNavigator.navigateToPlayer(
                    animeId = 0,
                    animeName = title,
                    videoUrl = urlOrPath,
                )
            },
            config.initialTab,
        ),
    )
}

internal enum class ProviderRouteDestination {
    STORE,
    INSTALLED,
    PROVIDER_SETTINGS,
}

internal fun resolveProviderRouteDestination(providerId: String): ProviderRouteDestination =
    when (providerId) {
        "community", "store" -> ProviderRouteDestination.STORE
        "installed" -> ProviderRouteDestination.INSTALLED
        else -> ProviderRouteDestination.PROVIDER_SETTINGS
    }
