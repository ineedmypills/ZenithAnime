package com.pilldev.zenith.navigation

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackHandler
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProviderStoreRoutingTest {
    @Test
    fun resolveProviderRouteDestination_mapsStoreAndInstalledAndProviders() {
        assertEquals(ProviderRouteDestination.STORE, resolveProviderRouteDestination("community"))
        assertEquals(ProviderRouteDestination.STORE, resolveProviderRouteDestination("store"))
        assertEquals(ProviderRouteDestination.INSTALLED, resolveProviderRouteDestination("installed"))
        assertEquals(ProviderRouteDestination.PROVIDER_SETTINGS, resolveProviderRouteDestination("provider_a"))
        assertEquals(ProviderRouteDestination.PROVIDER_SETTINGS, resolveProviderRouteDestination("provider_b"))
    }

    @Test
    fun deepLinkRepoAdd_routesToCommunityStoreAndInvokesCallback() {
        val router = DefaultDeepLinkRouter()
        val recorder = RecordingRootComponent()
        val addedRepos = mutableListOf<String>()

        val handled =
            router.route(
                uriString = "zenith://repo/add?url=https%3A%2F%2Fexample.com%2Frepo.json",
                rootComponent = recorder,
                onAddRepository = { addedRepos += it },
            )

        assertTrue(handled)
        assertEquals(listOf("https://example.com/repo.json"), addedRepos)
        assertEquals(listOf("community"), recorder.providerSettingsNavigations)
        assertTrue(recorder.mainTabNavigations.isEmpty())
    }

    private class RecordingRootComponent : RootComponent {
        val providerSettingsNavigations = mutableListOf<String>()
        val mainTabNavigations = mutableListOf<MainComponent.Tab?>()

        private val stubChildStack =
            MutableValue(
                ChildStack<Any, RootComponent.Child>(
                    configuration = RootComponent.Config.Onboarding,
                    instance = RootComponent.Child.Splash,
                ),
            )
        private val stubOverlaySlot =
            MutableValue(ChildSlot<OverlayConfig, OverlayChild>(child = null))

        override val childStack: Value<ChildStack<*, RootComponent.Child>> = stubChildStack
        override val overlaySlot: Value<ChildSlot<OverlayConfig, OverlayChild>> = stubOverlaySlot
        override val isReady: Value<Boolean> = MutableValue(true)
        override val backHandler: BackHandler = DefaultComponentContext(LifecycleRegistry()).backHandler

        override fun onBack(): Boolean = false

        override fun openCommandPalette() = Unit

        override fun openShortcutsDialog() = Unit

        override fun dismissOverlay() = Unit

        override fun navigateToMain(tab: MainComponent.Tab?) {
            mainTabNavigations += tab
        }

        override fun navigateToDetails(
            animeId: Int,
            transitionKey: String?,
            previewPoster: String?,
            previewName: String?,
        ) = Unit

        override fun navigateToCharacter(characterId: Int) = Unit

        override fun navigateToPerson(personId: Int) = Unit

        override fun navigateToManga(mangaId: Int) = Unit

        override fun openExternalUrl(url: String) = Unit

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
        ) = Unit

        override fun navigateToProviderSettings(providerId: String) {
            providerSettingsNavigations += providerId
        }

        override fun navigateToWebAuth(
            url: String,
            providerId: String,
        ) = Unit

        override fun navigateToBookmarkImport() = Unit

        override fun navigateToMemoryManagement() = Unit

        override fun navigateToBookmarks() = Unit

        override fun navigateToOnboarding() = Unit

        override fun handleOAuthResponse(responseUrl: String) = Unit

        override fun handleNotification(
            action: String?,
            animeId: Int?,
            episodeNumber: Int?,
            title: String?,
        ) = Unit

        override fun handleDeepLink(uri: String): Boolean = false
    }
}
