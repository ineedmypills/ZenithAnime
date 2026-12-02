package com.pilldev.zenith.navigation

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.bringToFront
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.DriveSyncRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.feature.bookmarks.component.BookmarksComponent
import com.pilldev.zenith.feature.bookmarks.component.DefaultBookmarksComponent
import com.pilldev.zenith.feature.home.component.DefaultHomeComponent
import com.pilldev.zenith.feature.home.component.HomeComponent
import com.pilldev.zenith.feature.search.component.DefaultSearchComponent
import com.pilldev.zenith.feature.search.component.SearchComponent
import com.pilldev.zenith.feature.settings.component.DefaultSettingsComponent
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import me.tatarka.inject.annotations.Assisted
import me.tatarka.inject.annotations.Inject

public interface MainComponent {
    public val childStack: Value<ChildStack<*, Child>>

    public val onNavigateToSearch: () -> Unit
    public val onNavigateToDetails: (Anime, String) -> Unit
    public val onNavigateToProviderSettings: (String) -> Unit
    public val onNavigateToWebAuth: (String, String) -> Unit
    public val onOpenDirectMedia: (String, String) -> Unit

    public fun selectTab(tab: Tab)

    public fun handleOAuthResponse(responseUrl: String)

    public sealed interface Child {
        public class Home(
            public val component: HomeComponent,
        ) : Child

        public class Search(
            public val component: SearchComponent,
        ) : Child

        public class Bookmarks(
            public val component: BookmarksComponent,
        ) : Child

        public class Settings(
            public val component: SettingsComponent,
        ) : Child
    }

    public enum class Tab {
        HOME,
        SEARCH,
        BOOKMARKS,
        SETTINGS,
    }
}

public class DefaultMainComponent
    @Inject
    constructor(
        @Assisted componentContext: ComponentContext,
        @Assisted override val onNavigateToSearch: () -> Unit,
        @Assisted override val onNavigateToDetails: (Anime, String) -> Unit,
        @Assisted override val onNavigateToProviderSettings: (String) -> Unit,
        @Assisted override val onNavigateToWebAuth: (String, String) -> Unit,
        @Assisted override val onOpenDirectMedia: (String, String) -> Unit,
        @Assisted private val initialTab: MainComponent.Tab = MainComponent.Tab.HOME,
        private val homeFactory: (
            ComponentContext,
            onOutput: (HomeComponent.Output) -> Unit,
        ) -> DefaultHomeComponent,
        private val searchFactory: (
            ComponentContext,
            onOutput: (SearchComponent.Output) -> Unit,
        ) -> DefaultSearchComponent,
        private val bookmarksFactory: (
            ComponentContext,
            onOutput: (BookmarksComponent.Output) -> Unit,
        ) -> DefaultBookmarksComponent,
        private val settingsFactory: (ComponentContext) -> DefaultSettingsComponent,
        private val settingsManager: PlayerSettingsRepository,
        private val googleDriveManager: DriveSyncRepository,
        private val appDispatchers: AppDispatchers,
    ) : MainComponent,
        ComponentContext by componentContext {
        private val scope = CoroutineScope(appDispatchers.main + SupervisorJob())
        private val navigation = StackNavigation<TabConfig>()

        override val childStack: Value<ChildStack<TabConfig, MainComponent.Child>> =
            childStack(
                source = navigation,
                serializer = TabConfig.serializer(),
                initialConfiguration =
                    if (settingsManager.isOfflineMode.value) {
                        TabConfig.Bookmarks
                    } else {
                        initialTab.toConfig()
                    },
                handleBackButton = false,
                childFactory = ::createTabChild,
            )

        private val backCallback =
            BackCallback(isEnabled = childStack.value.active.configuration != TabConfig.Home) {
                selectTab(MainComponent.Tab.HOME)
            }

        init {
            backHandler.register(backCallback)
            childStack.subscribe { stack ->
                backCallback.isEnabled = stack.active.configuration != TabConfig.Home
            }
            lifecycle.doOnDestroy {
                scope.cancel()
            }
        }

        private fun createTabChild(
            config: TabConfig,
            context: ComponentContext,
        ): MainComponent.Child =
            when (config) {
                TabConfig.Home ->
                    MainComponent.Child.Home(
                        homeFactory(context) { output ->
                            when (output) {
                                HomeComponent.Output.NavigateToSearch -> onNavigateToSearch()
                                is HomeComponent.Output.NavigateToDetails -> onNavigateToDetails(output.anime, output.transitionKey)
                                HomeComponent.Output.NavigateToSettings -> onNavigateToProviderSettings("community")
                                is HomeComponent.Output.OpenDirectMedia -> onOpenDirectMedia(output.urlOrPath, output.title)
                            }
                        },
                    )
                TabConfig.Search ->
                    MainComponent.Child.Search(
                        searchFactory(context) { output ->
                            when (output) {
                                is SearchComponent.Output.NavigateToDetails -> onNavigateToDetails(output.anime, output.transitionKey)
                                SearchComponent.Output.NavigateToSettings -> onNavigateToProviderSettings("community")
                            }
                        },
                    )
                TabConfig.Bookmarks ->
                    MainComponent.Child.Bookmarks(
                        bookmarksFactory(context) { output ->
                            when (output) {
                                is BookmarksComponent.Output.NavigateToDetails -> onNavigateToDetails(output.anime, output.transitionKey)
                                BookmarksComponent.Output.NavigateToSettings -> selectTab(MainComponent.Tab.SETTINGS)
                                BookmarksComponent.Output.NavigateToSearch -> selectTab(MainComponent.Tab.SEARCH)
                            }
                        },
                    )
                TabConfig.Settings ->
                    MainComponent.Child.Settings(
                        settingsFactory(context),
                    )
            }

        override fun selectTab(tab: MainComponent.Tab) {
            navigation.bringToFront(tab.toConfig())
        }

        override fun handleOAuthResponse(responseUrl: String) {
            val activeChild = childStack.value.active.instance
            if (activeChild is MainComponent.Child.Settings) {
                activeChild.component.onIntent(
                    com.pilldev.zenith.feature.settings.store.SettingsStore.Intent
                        .HandleGoogleAuth(responseUrl),
                )
            } else {
                scope.launch {
                    googleDriveManager.handleAuthorizationResponse(responseUrl)
                }
            }
        }

        private fun MainComponent.Tab.toConfig(): TabConfig =
            when (this) {
                MainComponent.Tab.HOME -> TabConfig.Home
                MainComponent.Tab.SEARCH -> TabConfig.Search
                MainComponent.Tab.BOOKMARKS -> TabConfig.Bookmarks
                MainComponent.Tab.SETTINGS -> TabConfig.Settings
            }

        @Serializable
        public sealed interface TabConfig {
            @Serializable
            public data object Home : TabConfig

            @Serializable
            public data object Search : TabConfig

            @Serializable
            public data object Bookmarks : TabConfig

            @Serializable
            public data object Settings : TabConfig
        }
    }
