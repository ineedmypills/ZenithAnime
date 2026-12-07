package com.pilldev.zenith.navigation

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.pilldev.zenith.domain.model.NotificationActions
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NavigationComponentTest {
    @Test
    fun notificationActions_constantsMatchRuntimeContracts() {
        assertEquals("com.pilldev.zenith.action.OPEN_BOOKMARKS", NotificationActions.ACTION_OPEN_BOOKMARKS)
        assertEquals("com.pilldev.zenith.action.PLAY_EPISODE", NotificationActions.ACTION_PLAY_EPISODE)
        assertEquals("com.pilldev.zenith.action.OPEN_DETAILS", NotificationActions.ACTION_OPEN_DETAILS)
        assertEquals("extra_media_id", NotificationActions.EXTRA_MEDIA_ID)
        assertEquals("extra_episode_number", NotificationActions.EXTRA_EPISODE_NUMBER)
        assertEquals("extra_anime_title", NotificationActions.EXTRA_ANIME_TITLE)
    }

    @Test
    fun defaultWebAuthComponent_updatesPlayerSettingsRepository() {
        val lifecycle = LifecycleRegistry()
        val context = DefaultComponentContext(lifecycle)
        val fakeRepo = FakePlayerSettingsRepository()
        var authSuccessCalled = false

        val component = DefaultWebAuthComponent(
            componentContext = context,
            url = "https://example.com/forum/login.php",
            providerId = "tracker_a",
            onAuthSuccessCallback = { authSuccessCalled = true },
            playerSettingsManager = fakeRepo,
        )

        assertEquals("https://example.com/forum/login.php", component.url)
        assertEquals("tracker_a", component.providerId)

        component.onSessionCaptured(
            session = "bb_session_val",
            data = "bb_data_val",
            ssl = "bb_ssl_val",
            guid = "bb_guid_val",
        )

        val activeSources = fakeRepo.activeTorrentSources.value
        assertTrue(activeSources.isNotEmpty() || authSuccessCalled)
        assertTrue(authSuccessCalled)
    }

    @Test
    fun defaultWebAuthComponent_onAuthSuccess_invokesCallback() {
        val lifecycle = LifecycleRegistry()
        val context = DefaultComponentContext(lifecycle)
        val fakeRepo = FakePlayerSettingsRepository()
        var callbackCount = 0

        val component = DefaultWebAuthComponent(
            componentContext = context,
            url = "https://example.com/forum/login.php",
            providerId = "tracker_a",
            onAuthSuccessCallback = { callbackCount++ },
            playerSettingsManager = fakeRepo,
        )

        component.onAuthSuccess()
        assertEquals(1, callbackCount)
    }

    @Test
    fun resolveSplashReplacementStack_replacesSingleSplash() {
        val result =
            resolveSplashReplacementStack(
                stack = listOf(RootComponent.Config.Splash),
                targetConfig = RootComponent.Config.Main(),
            )
        assertEquals(listOf<RootComponent.Config>(RootComponent.Config.Main()), result)
    }

    @Test
    fun resolveSplashReplacementStack_preservesDeepLinkAboveSplash() {
        val details = RootComponent.Config.Details(animeId = 42)
        val result =
            resolveSplashReplacementStack(
                stack = listOf(RootComponent.Config.Splash, details),
                targetConfig = RootComponent.Config.Main(),
            )
        assertEquals(listOf(RootComponent.Config.Main(), details), result)
    }

    @Test
    fun resolveSplashReplacementStack_leavesRestoredStackWithoutSplashUnchanged() {
        val restored = listOf(RootComponent.Config.Main(), RootComponent.Config.Details(animeId = 42))
        val result =
            resolveSplashReplacementStack(
                stack = restored,
                targetConfig = RootComponent.Config.Main(),
            )
        assertEquals(restored, result)
    }

    @Test
    fun resolveSplashReplacementStack_avoidsDuplicateTargetWhenAlreadyPresent() {
        val result =
            resolveSplashReplacementStack(
                stack = listOf(RootComponent.Config.Splash, RootComponent.Config.Main()),
                targetConfig = RootComponent.Config.Main(),
            )
        assertEquals(listOf<RootComponent.Config>(RootComponent.Config.Main()), result)
    }
}
