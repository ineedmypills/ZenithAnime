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
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DeepLinkRouterTest {
    private val router = DefaultDeepLinkRouter()

    @Test
    fun parse_animeDetailsPathWithId() {
        val target = router.parse("zenith://anime/54856")
        assertIs<DeepLinkTarget.AnimeDetails>(target)
        assertEquals(54856, target.animeId)
        assertNull(target.episode)
    }

    @Test
    fun parse_animeDetailsPathWithIdAndEpisode() {
        val target = router.parse("zenith://anime/54856?episode=3")
        assertIs<DeepLinkTarget.AnimeDetails>(target)
        assertEquals(54856, target.animeId)
        assertEquals(3, target.episode)
    }

    @Test
    fun parse_animeQueryParameters() {
        val target = router.parse("zenith://anime?id=1234&episode=5")
        assertIs<DeepLinkTarget.AnimeDetails>(target)
        assertEquals(1234, target.animeId)
        assertEquals(5, target.episode)
    }

    @Test
    fun parse_playerQueryWithIdAndTitle() {
        val target = router.parse("zenith://player?id=54856&episode=2&title=Horimiya")
        assertIs<DeepLinkTarget.Player>(target)
        assertEquals(54856, target.animeId)
        assertEquals(2, target.episodeNumber)
        assertEquals("Horimiya", target.animeName)
    }

    @Test
    fun parse_playerQueryWithStreamUrl() {
        val target = router.parse("zenith://player?url=https%3A%2F%2Fexample.com%2Fvideo.mp4&title=Sample")
        assertIs<DeepLinkTarget.Player>(target)
        assertEquals("https://example.com/video.mp4", target.videoUrl)
        assertEquals("Sample", target.animeName)
    }

    @Test
    fun parse_repoAddWithUrl() {
        val target = router.parse("zenith://repo/add?url=https%3A%2F%2Fraw.githubusercontent.com%2Frepo%2Findex.json")
        assertIs<DeepLinkTarget.AddRepository>(target)
        assertEquals("https://raw.githubusercontent.com/repo/index.json", target.url)
    }

    @Test
    fun parse_searchWithQuery() {
        val target = router.parse("zenith://search?q=demon+slayer")
        assertIs<DeepLinkTarget.Search>(target)
        assertEquals("demon slayer", target.query)
    }

    @Test
    fun parse_mainTabs() {
        val bookmarks = router.parse("zenith://bookmarks")
        assertIs<DeepLinkTarget.MainTab>(bookmarks)
        assertEquals(MainComponent.Tab.BOOKMARKS, bookmarks.tab)

        val settings = router.parse("zenith://settings")
        assertIs<DeepLinkTarget.MainTab>(settings)
        assertEquals(MainComponent.Tab.SETTINGS, settings.tab)

        val home = router.parse("zenith://home")
        assertIs<DeepLinkTarget.MainTab>(home)
        assertEquals(MainComponent.Tab.HOME, home.tab)
    }

    @Test
    fun parseCliArgs_supportsDirectUriAndFlags() {
        val direct = router.parseCliArgs(arrayOf("--control=9999", "zenith://anime/100"))
        assertNotNull(direct)
        assertIs<DeepLinkTarget.AnimeDetails>(direct)
        assertEquals(100, direct.animeId)

        val flagWithEqual = router.parseCliArgs(arrayOf("--uri=zenith://search?q=naruto"))
        assertNotNull(flagWithEqual)
        assertIs<DeepLinkTarget.Search>(flagWithEqual)
        assertEquals("naruto", flagWithEqual.query)

        val flagSpace = router.parseCliArgs(arrayOf("--deep-link", "zenith://bookmarks"))
        assertNotNull(flagSpace)
        assertIs<DeepLinkTarget.MainTab>(flagSpace)
        assertEquals(MainComponent.Tab.BOOKMARKS, flagSpace.tab)

        val empty = router.parseCliArgs(arrayOf("--control=9999", "--other-flag"))
        assertNull(empty)
    }

    @Test
    fun parse_animeDetailsPathWithSlashEpisode() {
        val directSlash = router.parse("zenith://anime/54856/3")
        assertIs<DeepLinkTarget.AnimeDetails>(directSlash)
        assertEquals(54856, directSlash.animeId)
        assertEquals(3, directSlash.episode)

        val episodeWord = router.parse("zenith://anime/54856/episode/5")
        assertIs<DeepLinkTarget.AnimeDetails>(episodeWord)
        assertEquals(54856, episodeWord.animeId)
        assertEquals(5, episodeWord.episode)
    }

    @Test
    fun parse_playerPathWithEpisode() {
        val target = router.parse("zenith://player/54856/4?title=Test")
        assertIs<DeepLinkTarget.Player>(target)
        assertEquals(54856, target.animeId)
        assertEquals(4, target.episodeNumber)
        assertEquals("Test", target.animeName)
    }

    @Test
    fun parse_quotedCliArgsAndSingleColonScheme() {
        val quoted = router.parseCliArgs(arrayOf("--uri=\"zenith://anime/200\""))
        assertNotNull(quoted)
        assertIs<DeepLinkTarget.AnimeDetails>(quoted)
        assertEquals(200, quoted.animeId)

        val singleColon = router.parseCliArgs(arrayOf("zenith:bookmarks"))
        assertNotNull(singleColon)
        assertIs<DeepLinkTarget.MainTab>(singleColon)
        assertEquals(MainComponent.Tab.BOOKMARKS, singleColon.tab)

        val localFile = router.parseCliArgs(arrayOf("/home/user/Videos/sample_video.mkv"))
        assertNotNull(localFile)
        assertIs<DeepLinkTarget.Player>(localFile)
        assertEquals(0, localFile.animeId)
        assertEquals("sample_video.mkv", localFile.animeName)
        assertEquals("/home/user/Videos/sample_video.mkv", localFile.videoUrl)
    }

    @Test
    fun parse_invalidOrUnknownUris() {
        assertEquals(DeepLinkTarget.Unknown, router.parse("http://example.com"))
        assertEquals(DeepLinkTarget.Unknown, router.parse("zenith://anime/-1"))
        assertEquals(DeepLinkTarget.Unknown, router.parse("zenith://anime/not_a_number"))
        assertEquals(DeepLinkTarget.Unknown, router.parse("zenith://unknown_route"))
        assertEquals(DeepLinkTarget.Unknown, router.parse("zenith://repo/add?url=file:///etc/passwd"))
    }

    @Test
    fun route_playerWithDirectStreamUrl_propagatesVideoUrlAndTitle() {
        val recorder = PlayerRecordingRootComponent()
        val handled =
            router.route(
                uriString = "zenith://player?url=https%3A%2F%2Fcdn.example.com%2Fsample.m3u8&title=Direct+Sample&episode=3",
                rootComponent = recorder,
            )

        assertTrue(handled)
        assertEquals(1, recorder.playerNavigations.size)
        val nav = recorder.playerNavigations.single()
        assertTrue(nav.animeId > 0)
        assertEquals("Direct Sample", nav.animeName)
        assertEquals(3, nav.initialEpisode)
        assertEquals("https://cdn.example.com/sample.m3u8", nav.videoUrl)
    }

    @Test
    fun route_playerWithoutStreamUrl_propagatesNullVideoUrl() {
        val recorder = PlayerRecordingRootComponent()
        val handled =
            router.route(
                uriString = "zenith://player?id=54856&episode=2&title=Horimiya",
                rootComponent = recorder,
            )

        assertTrue(handled)
        val nav = recorder.playerNavigations.single()
        assertEquals(54856, nav.animeId)
        assertEquals("Horimiya", nav.animeName)
        assertEquals(2, nav.initialEpisode)
        assertNull(nav.videoUrl)
    }

    private data class RecordedPlayerNavigation(
        val animeId: Int,
        val animeName: String,
        val russianName: String?,
        val initialEpisode: Int,
        val videoUrl: String?,
    )

    private class PlayerRecordingRootComponent : RootComponent {
        val playerNavigations = mutableListOf<RecordedPlayerNavigation>()

        override val childStack: Value<ChildStack<*, RootComponent.Child>> =
            MutableValue(
                ChildStack<Any, RootComponent.Child>(
                    configuration = RootComponent.Config.Onboarding,
                    instance = RootComponent.Child.Splash,
                ),
            )
        override val overlaySlot: Value<ChildSlot<OverlayConfig, OverlayChild>> =
            MutableValue(ChildSlot(child = null))
        override val isReady: Value<Boolean> = MutableValue(true)
        override val backHandler: BackHandler = DefaultComponentContext(LifecycleRegistry()).backHandler

        override fun onBack(): Boolean = false

        override fun openCommandPalette() = Unit

        override fun openShortcutsDialog() = Unit

        override fun dismissOverlay() = Unit

        override fun navigateToMain(tab: MainComponent.Tab?) = Unit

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
        ) {
            playerNavigations +=
                RecordedPlayerNavigation(
                    animeId = animeId,
                    animeName = animeName,
                    russianName = russianName,
                    initialEpisode = initialEpisode,
                    videoUrl = videoUrl,
                )
        }

        override fun navigateToProviderSettings(providerId: String) = Unit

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
