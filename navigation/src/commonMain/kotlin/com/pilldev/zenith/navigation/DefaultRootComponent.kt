package com.pilldev.zenith.navigation

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.router.slot.SlotNavigation
import com.arkivanov.decompose.router.slot.activate
import com.arkivanov.decompose.router.slot.childSlot
import com.arkivanov.decompose.router.slot.dismiss
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.navigate
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.pushNew
import com.arkivanov.decompose.router.stack.replaceAll
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.NotificationActions.ACTION_OPEN_BOOKMARKS
import com.pilldev.zenith.domain.model.NotificationActions.ACTION_OPEN_DETAILS
import com.pilldev.zenith.domain.model.NotificationActions.ACTION_PLAY_EPISODE
import com.pilldev.zenith.domain.model.PlatformInfoProvider
import com.pilldev.zenith.domain.model.ThemeSettingsDelegate
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.DriveSyncRepository
import com.pilldev.zenith.domain.repository.ExtensionRepoRepository
import com.pilldev.zenith.domain.service.ExternalUrlLauncher
import com.pilldev.zenith.feature.details.component.DefaultDetailsComponent
import com.pilldev.zenith.feature.onboarding.component.DefaultOnboardingComponent
import com.pilldev.zenith.feature.player.component.DefaultPlayerComponent
import com.pilldev.zenith.feature.settings.component.DefaultProviderSettingsComponent
import com.pilldev.zenith.feature.settings.component.DefaultSettingsComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.tatarka.inject.annotations.Assisted
import me.tatarka.inject.annotations.Inject

public class DefaultRootComponent
    @Inject
    constructor(
        @Assisted componentContext: ComponentContext,
        @Assisted private val onBackCallback: () -> Unit,
        private val themeManager: ThemeSettingsDelegate,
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
        private val googleDriveManager: DriveSyncRepository,
        private val extensionRepoRepository: ExtensionRepoRepository,
        private val externalUrlLauncher: ExternalUrlLauncher,
        private val platformInfoProvider: PlatformInfoProvider,
        private val appDispatchers: AppDispatchers,
        private val deepLinkRouter: DeepLinkRouter = DefaultDeepLinkRouter(),
    ) : RootComponent,
        ComponentContext by componentContext {
        private val scope = CoroutineScope(appDispatchers.main + SupervisorJob())
        private val navigation = StackNavigation<RootComponent.Config>()
        private val overlayNavigation = SlotNavigation<OverlayConfig>()

        private val isInitiallyReady =
            platformInfoProvider.platform == AppPlatform.Desktop || themeManager.isReady.value

        private val _isReady = MutableValue(isInitiallyReady)
        override val isReady: Value<Boolean> = _isReady

        private val rootChildFactory =
            RootChildFactory(
                navigation = navigation,
                rootNavigator = this,
                onboardingFactory = onboardingFactory,
                mainFactory = mainFactory,
                detailsFactory = detailsFactory,
                characterFactory = characterFactory,
                personFactory = personFactory,
                mangaFactory = mangaFactory,
                playerFactory = playerFactory,
                searchFactory = searchFactory,
                providerSettingsFactory = providerSettingsFactory,
                settingsFactory = settingsFactory,
                webAuthFactory = webAuthFactory,
                bookmarkImportFactory = bookmarkImportFactory,
                memoryManagementFactory = memoryManagementFactory,
            )

        override val childStack: Value<ChildStack<RootComponent.Config, RootComponent.Child>> =
            childStack(
                source = navigation,
                serializer = RootComponent.Config.serializer(),
                initialConfiguration =
                    if (isInitiallyReady) {
                        resolveStartConfig()
                    } else {
                        RootComponent.Config.Splash
                    },
                handleBackButton = true,
                childFactory = rootChildFactory::createChild,
            )

        override val overlaySlot: Value<ChildSlot<OverlayConfig, OverlayChild>> =
            childSlot(
                source = overlayNavigation,
                serializer = OverlayConfig.serializer(),
                handleBackButton = true,
                key = "RootOverlaySlot",
            ) { config, _ ->
                when (config) {
                    OverlayConfig.CommandPalette -> OverlayChild.CommandPalette
                    OverlayConfig.ShortcutsCheatsheet -> OverlayChild.ShortcutsCheatsheet
                }
            }

        init {
            lifecycle.doOnDestroy {
                scope.cancel()
            }
            if (platformInfoProvider.platform == AppPlatform.Desktop || themeManager.isReady.value) {
                replaceSplashIfPresent()
                _isReady.value = true
            } else {
                scope.launch {
                    themeManager.isReady.first { it }
                    replaceSplashIfPresent()
                    _isReady.value = true
                }
            }
        }

        private fun resolveStartConfig(): RootComponent.Config =
            if (platformInfoProvider.platform == AppPlatform.Desktop || themeManager.isOnboarded.value) {
                RootComponent.Config.Main()
            } else {
                RootComponent.Config.Onboarding
            }

        private fun replaceSplashIfPresent() {
            val hasSplash = childStack.value.items.any { it.configuration is RootComponent.Config.Splash }
            if (!hasSplash) return
            val targetConfig = resolveStartConfig()
            navigation.navigate { stack ->
                resolveSplashReplacementStack(stack, targetConfig)
            }
        }

        override fun openCommandPalette() {
            overlayNavigation.activate(OverlayConfig.CommandPalette)
        }

        override fun openShortcutsDialog() {
            overlayNavigation.activate(OverlayConfig.ShortcutsCheatsheet)
        }

        override fun dismissOverlay() {
            overlayNavigation.dismiss()
        }

        override fun onBack(): Boolean {
            if (overlaySlot.value.child != null) {
                overlayNavigation.dismiss()
                return true
            }
            if (childStack.value.backStack.isNotEmpty()) {
                navigation.pop()
                return true
            }
            onBackCallback()
            return false
        }

        override fun navigateToMain(tab: MainComponent.Tab?) {
            dismissOverlay()
            val active = childStack.value.active.instance
            if (active is RootComponent.Child.Main) {
                if (tab != null) {
                    active.component.selectTab(tab)
                }
                return
            }
            navigation.replaceAll(RootComponent.Config.Main(tab ?: MainComponent.Tab.HOME))
        }

        override fun navigateToDetails(
            animeId: Int,
            transitionKey: String?,
            previewPoster: String?,
            previewName: String?,
        ) {
            dismissOverlay()
            navigation.pushNew(RootComponent.Config.Details(animeId, transitionKey, previewPoster, previewName))
        }

        override fun navigateToCharacter(characterId: Int) {
            dismissOverlay()
            navigation.pushNew(RootComponent.Config.Character(characterId))
        }

        override fun navigateToPerson(personId: Int) {
            dismissOverlay()
            navigation.pushNew(RootComponent.Config.Person(personId))
        }

        override fun navigateToManga(mangaId: Int) {
            dismissOverlay()
            navigation.pushNew(RootComponent.Config.Manga(mangaId))
        }

        override fun openExternalUrl(url: String) {
            externalUrlLauncher.openUrl(url)
        }

        override fun navigateToPlayer(
            animeId: Int,
            animeName: String,
            russianName: String?,
            initialEpisode: Int,
            kind: String?,
            status: String?,
            totalEpisodes: Int,
            episodesAired: Int?,
            isTestMode: Boolean,
            videoUrl: String?,
        ) {
            dismissOverlay()
            val newConfig =
                RootComponent.Config.Player(
                    animeId = animeId,
                    animeName = animeName,
                    russianName = russianName,
                    initialEpisode = initialEpisode,
                    kind = kind,
                    status = status,
                    totalEpisodes = totalEpisodes,
                    episodesAired = episodesAired,
                    isTestMode = isTestMode,
                    videoUrl = videoUrl,
                )
            navigation.navigate { stack ->
                stack.filter { it !is RootComponent.Config.Player } + newConfig
            }
        }

        override fun navigateToProviderSettings(providerId: String) {
            dismissOverlay()
            navigation.pushNew(RootComponent.Config.ProviderSettings(providerId))
        }

        override fun navigateToWebAuth(
            url: String,
            providerId: String
        ) {
            dismissOverlay()
            navigation.pushNew(RootComponent.Config.WebAuth(url, providerId))
        }

        override fun navigateToBookmarkImport() {
            dismissOverlay()
            navigation.pushNew(RootComponent.Config.BookmarkImport)
        }

        override fun navigateToMemoryManagement() {
            dismissOverlay()
            navigation.pushNew(RootComponent.Config.MemoryManagement)
        }

        override fun navigateToBookmarks() {
            dismissOverlay()
            val active = childStack.value.active.instance
            if (active is RootComponent.Child.Main) {
                active.component.selectTab(MainComponent.Tab.BOOKMARKS)
                return
            }
            navigation.replaceAll(RootComponent.Config.Main(MainComponent.Tab.BOOKMARKS))
        }

        override fun navigateToOnboarding() {
            dismissOverlay()
            navigation.pushNew(RootComponent.Config.Onboarding)
        }

        override fun handleOAuthResponse(responseUrl: String) {
            when (val activeChild = childStack.value.active.instance) {
                is RootComponent.Child.Onboarding -> {
                    activeChild.component.onIntent(
                        com.pilldev.zenith.feature.onboarding.store.OnboardingStore.Intent
                            .HandleGoogleAuth(responseUrl),
                    )
                }
                is RootComponent.Child.Main -> {
                    activeChild.component.handleOAuthResponse(responseUrl)
                }
                else -> {
                    scope.launch {
                        googleDriveManager.handleAuthorizationResponse(responseUrl)
                    }
                }
            }
        }

        override fun handleNotification(
            action: String?,
            animeId: Int?,
            episodeNumber: Int?,
            title: String?,
        ) {
            scope.launch {
                if (platformInfoProvider.platform != AppPlatform.Desktop && !themeManager.isReady.value) {
                    themeManager.isReady.first { it }
                }
                when {
                    action == ACTION_OPEN_BOOKMARKS -> {
                        navigateToBookmarks()
                    }
                    action == ACTION_PLAY_EPISODE && animeId != null -> {
                        val nonNullTitle = title ?: ""
                        navigateToPlayer(
                            animeId = animeId,
                            animeName = nonNullTitle,
                            russianName = nonNullTitle.ifBlank { null },
                            initialEpisode = episodeNumber ?: 1,
                            kind = null,
                            status = null,
                            totalEpisodes = episodeNumber ?: 1,
                            episodesAired = episodeNumber,
                            isTestMode = false,
                        )
                    }
                    (action == ACTION_OPEN_DETAILS || (action == null && animeId != null)) && animeId != null -> {
                        val nonNullTitle = title ?: ""
                        navigateToDetails(
                            animeId = animeId,
                            transitionKey = null,
                            previewPoster = null,
                            previewName = nonNullTitle.ifBlank { null },
                        )
                    }
                }
            }
        }

        override fun handleDeepLink(uri: String): Boolean =
            deepLinkRouter.route(
                uriString = uri,
                rootComponent = this,
                onAddRepository = { repoUrl ->
                    scope.launch {
                        extensionRepoRepository.addRepository(repoUrl)
                    }
                },
            )
    }

internal fun resolveSplashReplacementStack(
    stack: List<RootComponent.Config>,
    targetConfig: RootComponent.Config,
): List<RootComponent.Config> {
    if (stack.none { it is RootComponent.Config.Splash }) {
        return stack
    }
    val withoutSplash = stack.filterNot { it is RootComponent.Config.Splash }
    return when {
        withoutSplash.isEmpty() -> listOf(targetConfig)
        withoutSplash.any { it == targetConfig } -> withoutSplash
        else -> listOf(targetConfig) + withoutSplash
    }
}
