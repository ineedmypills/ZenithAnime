package com.pilldev.zenith.desktop.navigation

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.pilldev.zenith.desktop.di.DesktopApplicationComponent
import com.pilldev.zenith.desktop.di.create
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.navigation.OverlayChild
import com.pilldev.zenith.navigation.RootComponent
import org.junit.AfterClass
import org.junit.BeforeClass
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopRootComponentTest {
    companion object {
        private var tempDir: File? = null

        @BeforeClass
        @JvmStatic
        fun setUpClass() {
            val dir = Files.createTempDirectory("zenith-desktop-test").toFile()
            tempDir = dir
            System.setProperty("zenith.data.dir", dir.absolutePath)
        }

        @AfterClass
        @JvmStatic
        fun tearDownClass() {
            System.clearProperty("zenith.data.dir")
            tempDir?.deleteRecursively()
        }
    }

    private fun createRoot(): Pair<RootComponent, LifecycleRegistry> {
        val lifecycle = LifecycleRegistry()
        val context = DefaultComponentContext(lifecycle)
        lifecycle.resume()
        val di = DesktopApplicationComponent::class.create()
        val root = di.rootComponentFactory(context) {}
        return root to lifecycle
    }

    @Test
    fun initialStack_containsMainChild() {
        val (root, _) = createRoot()
        val active = root.childStack.value.active.instance
        assertIs<RootComponent.Child.Main>(active)
    }

    @Test
    fun navigateToDetails_pushesDetailsChild_andPopsOnBack() {
        val (root, _) = createRoot()
        val anime = Anime(id = 54856, name = "Horimiya", russian = "Хоримия")

        root.navigateToDetails(anime)
        val activeDetails = root.childStack.value.active.instance
        assertIs<RootComponent.Child.Details>(activeDetails)
        assertEquals(54856, activeDetails.anime.id)

        val handled = root.onBack()
        assertTrue(handled)
        assertIs<RootComponent.Child.Main>(root.childStack.value.active.instance)

        val handledAtRoot = root.onBack()
        assertFalse(handledAtRoot)
    }

    @Test
    fun nestedNavigation_chainNavigatesAndPopsCorrectly() {
        val (root, _) = createRoot()
        val anime = Anime(id = 100, name = "Test", russian = null)

        root.navigateToDetails(anime)
        assertIs<RootComponent.Child.Details>(root.childStack.value.active.instance)

        root.navigateToCharacter(200)
        val charChild = root.childStack.value.active.instance
        assertIs<RootComponent.Child.Character>(charChild)
        assertEquals(200, charChild.characterId)

        root.navigateToPerson(300)
        val personChild = root.childStack.value.active.instance
        assertIs<RootComponent.Child.Person>(personChild)
        assertEquals(300, personChild.personId)

        root.navigateToManga(400)
        val mangaChild = root.childStack.value.active.instance
        assertIs<RootComponent.Child.Manga>(mangaChild)
        assertEquals(400, mangaChild.mangaId)

        // Pop back in reverse order
        assertTrue(root.onBack())
        assertIs<RootComponent.Child.Person>(root.childStack.value.active.instance)

        assertTrue(root.onBack())
        assertIs<RootComponent.Child.Character>(root.childStack.value.active.instance)

        assertTrue(root.onBack())
        assertIs<RootComponent.Child.Details>(root.childStack.value.active.instance)

        assertTrue(root.onBack())
        assertIs<RootComponent.Child.Main>(root.childStack.value.active.instance)

        assertFalse(root.onBack())
    }

    @Test
    fun navigateToPlayer_pushesPlayerChild() {
        val (root, _) = createRoot()
        val anime = Anime(id = 54856, name = "Horimiya", russian = null)

        root.navigateToPlayer(anime, episodeNumber = 2, isTestMode = true)
        val active = root.childStack.value.active.instance
        assertIs<RootComponent.Child.Player>(active)
        assertEquals(54856, active.anime.id)
        assertEquals(2, active.episodeNumber)
        assertTrue(active.isTestMode)
    }

    @Test
    fun navigateToSettingsScreens_pushesCorrectChildren() {
        val (root, _) = createRoot()

        root.navigateToProviderSettings("provider_a")
        val providerChild = root.childStack.value.active.instance
        assertIs<RootComponent.Child.ProviderSettings>(providerChild)
        assertEquals("provider_a", providerChild.providerId)
        assertTrue(root.onBack())

        root.navigateToBookmarkImport()
        val importChild = root.childStack.value.active.instance
        assertIs<RootComponent.Child.BookmarkImport>(importChild)
        assertTrue(root.onBack())

        root.navigateToOnboarding()
        assertIs<RootComponent.Child.Onboarding>(root.childStack.value.active.instance)
        assertTrue(root.onBack())
    }

    @Test
    fun handleDeepLink_addRepository_addsRepoAndNavigatesToCommunitySettings() {
        val (root, _) = createRoot()
        val handled = root.handleDeepLink("zenith://repo/add?url=https%3A%2F%2Fexample.com%2Ftest-repo%2Findex.json")
        assertTrue(handled)
        val active = root.childStack.value.active.instance
        assertIs<RootComponent.Child.ProviderSettings>(active)
        assertEquals("community", active.providerId)
    }

    @Test
    fun handleDeepLink_openAnime_navigatesToDetails() {
        val (root, _) = createRoot()
        val handled = root.handleDeepLink("zenith://anime/12345")
        assertTrue(handled)
        val active = root.childStack.value.active.instance
        assertIs<RootComponent.Child.Details>(active)
        assertEquals(12345, active.animeId)
    }

    @Test
    fun handleDeepLink_openAnimeWithEpisode_navigatesToPlayer() {
        val (root, _) = createRoot()
        val handled = root.handleDeepLink("zenith://anime/12345?episode=3")
        assertTrue(handled)
        val active = root.childStack.value.active.instance
        assertIs<RootComponent.Child.Player>(active)
        assertEquals(12345, active.animeId)
        assertEquals(3, active.initialEpisode)
    }

    @Test
    fun handleDeepLink_search_navigatesToSearchTab() {
        val (root, _) = createRoot()
        val handled = root.handleDeepLink("zenith://search?q=demon+slayer")
        assertTrue(handled)
        val active = root.childStack.value.active.instance
        assertIs<RootComponent.Child.Main>(active)
        val activeTab = active.component.childStack.value.active.instance
        assertIs<com.pilldev.zenith.navigation.MainComponent.Child.Search>(activeTab)
    }

    @Test
    fun handleDeepLink_multiplePlayerDeepLinks_replacesExistingPlayerInStack() {
        val (root, _) = createRoot()
        assertTrue(root.handleDeepLink("zenith://anime/100?episode=1"))
        assertIs<RootComponent.Child.Player>(root.childStack.value.active.instance)
        assertEquals(
            1,
            root.childStack.value.items
                .count { it.instance is RootComponent.Child.Player }
        )

        // Second player link for different anime
        assertTrue(root.handleDeepLink("zenith://anime/200?episode=2"))
        val active = root.childStack.value.active.instance
        assertIs<RootComponent.Child.Player>(active)
        assertEquals(200, active.animeId)
        // Ensure only ONE Player exists in the entire stack (no duplicate MPV instances)
        assertEquals(
            1,
            root.childStack.value.items
                .count { it.instance is RootComponent.Child.Player }
        )
    }

    @Test
    fun handleDeepLink_unknownUri_returnsFalse() {
        val (root, _) = createRoot()
        val handled = root.handleDeepLink("zenith://unknown/path")
        assertFalse(handled)
        assertIs<RootComponent.Child.Main>(root.childStack.value.active.instance)
    }

    @Test
    fun overlaySlot_initialState_isNull() {
        val (root, _) = createRoot()
        assertNull(root.overlaySlot.value.child)
    }

    @Test
    fun openCommandPalette_activatesPalette_andDismissesOnBack() {
        val (root, _) = createRoot()
        root.openCommandPalette()

        val activeOverlay = root.overlaySlot.value.child
            ?.instance
        assertIs<OverlayChild.CommandPalette>(activeOverlay)

        val handled = root.onBack()
        assertTrue(handled)
        assertNull(root.overlaySlot.value.child)
    }

    @Test
    fun openShortcutsDialog_activatesCheatsheet_andDismissOverlay() {
        val (root, _) = createRoot()
        root.openShortcutsDialog()

        val activeOverlay = root.overlaySlot.value.child
            ?.instance
        assertIs<OverlayChild.ShortcutsCheatsheet>(activeOverlay)

        root.dismissOverlay()
        assertNull(root.overlaySlot.value.child)
    }

    @Test
    fun onBack_prioritizesOverlayDismissal_beforePoppingBackStack() {
        val (root, _) = createRoot()
        val anime = Anime(id = 1234, name = "Test Anime", russian = "Тест")
        root.navigateToDetails(anime)
        assertIs<RootComponent.Child.Details>(root.childStack.value.active.instance)

        // Open command palette on top of Details
        root.openCommandPalette()
        assertIs<OverlayChild.CommandPalette>(
            root.overlaySlot.value.child
                ?.instance
        )

        // First onBack dismisses overlay, leaves Details active
        assertTrue(root.onBack())
        assertNull(root.overlaySlot.value.child)
        assertIs<RootComponent.Child.Details>(root.childStack.value.active.instance)

        // Second onBack pops Details back to Main
        assertTrue(root.onBack())
        assertIs<RootComponent.Child.Main>(root.childStack.value.active.instance)
    }

    @Test
    fun navigateToMain_switchesTabWithoutRecreatingMain() {
        val (root, _) = createRoot()
        val initialMain = root.childStack.value.active.instance
        assertIs<RootComponent.Child.Main>(initialMain)

        root.navigateToMain(com.pilldev.zenith.navigation.MainComponent.Tab.SEARCH)
        val activeAfterSearch = root.childStack.value.active.instance
        assertIs<RootComponent.Child.Main>(activeAfterSearch)
        // MainComponent instance must be preserved, not recreated
        assertEquals(initialMain, activeAfterSearch)

        root.navigateToBookmarks()
        val activeAfterBookmarks = root.childStack.value.active.instance
        assertIs<RootComponent.Child.Main>(activeAfterBookmarks)
        assertEquals(initialMain, activeAfterBookmarks)
    }

    @Test
    fun navigateToMemoryManagement_pushesChildAndPops() {
        val (root, _) = createRoot()
        root.navigateToMemoryManagement()
        val active = root.childStack.value.active.instance
        assertIs<RootComponent.Child.MemoryManagement>(active)

        assertTrue(root.onBack())
        assertIs<RootComponent.Child.Main>(root.childStack.value.active.instance)
    }

    @Test
    fun navigateToWebAuth_pushesWebAuthChildAndPops() {
        val (root, _) = createRoot()
        root.navigateToWebAuth(url = "https://example.com/auth", providerId = "test_provider")
        val active = root.childStack.value.active.instance
        assertIs<RootComponent.Child.WebAuth>(active)
        assertEquals("https://example.com/auth", active.url)
        assertEquals("test_provider", active.providerId)

        assertTrue(root.onBack())
        assertIs<RootComponent.Child.Main>(root.childStack.value.active.instance)
    }

    @Test
    fun handleDeepLink_emptyAndMalformedUrls_returnsFalse() {
        val (root, _) = createRoot()
        assertFalse(root.handleDeepLink(""))
        assertFalse(root.handleDeepLink("not_a_url"))
        assertFalse(root.handleDeepLink("zenith://"))
        assertFalse(root.handleDeepLink("https://zenith.app/repo"))
    }
}
