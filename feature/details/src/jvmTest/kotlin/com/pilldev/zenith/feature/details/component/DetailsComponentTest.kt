@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.details.component

import androidx.compose.ui.graphics.Color
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import com.pilldev.zenith.domain.testing.FakeAuthRepository
import com.pilldev.zenith.domain.testing.FakeBookmarkRepository
import com.pilldev.zenith.domain.testing.FakeDownloadRepository
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.domain.testing.FakeThemeSettingsDelegate
import com.pilldev.zenith.domain.usecase.anime.GetAnimeFullDetailsUseCase
import com.pilldev.zenith.feature.details.store.DetailsStore
import com.pilldev.zenith.feature.details.store.DetailsStoreFactory
import com.pilldev.zenith.feature.details.store.DetailsStoreFactoryDeps
import com.pilldev.zenith.ui.di.ComponentDeps
import com.pilldev.zenith.ui.system.SystemStatusManager
import com.pilldev.zenith.ui.theme.PaletteCache
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DetailsComponentTest {
    private val testDispatcher = StandardTestDispatcher()

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private val canonicalHorimiya = CanonicalAnimeFixtures.HORIMIYA

    private lateinit var animeRepository: FakeAnimeRepository
    private lateinit var bookmarkRepository: FakeBookmarkRepository
    private lateinit var playerSettingsRepository: FakePlayerSettingsRepository
    private lateinit var authRepository: FakeAuthRepository
    private lateinit var downloadRepository: FakeDownloadRepository
    private lateinit var themeDelegate: FakeThemeSettingsDelegate
    private lateinit var paletteCache: PaletteCache
    private lateinit var storeFactory: DetailsStoreFactory
    private lateinit var componentDeps: ComponentDeps

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        animeRepository = FakeAnimeRepository(listOf(canonicalHorimiya))
        bookmarkRepository = FakeBookmarkRepository(
            listOf(BookmarkItem(anime = canonicalHorimiya, status = "watching")),
        )
        playerSettingsRepository = FakePlayerSettingsRepository()
        authRepository = FakeAuthRepository()
        downloadRepository = FakeDownloadRepository()
        themeDelegate = FakeThemeSettingsDelegate()
        paletteCache = PaletteCache()

        val deps =
            DetailsStoreFactoryDeps(
                getAnimeFullDetailsUseCase = GetAnimeFullDetailsUseCase(animeRepository, testAppDispatchers),
                bookmarkRepository = bookmarkRepository,
                animeRepository = animeRepository,
            )

        storeFactory =
            DetailsStoreFactory(
                storeFactory = DefaultStoreFactory(),
                deps = deps,
                authRepository = authRepository,
                playerSettings = playerSettingsRepository,
                paletteCache = paletteCache,
                appDispatchers = testAppDispatchers,
            )

        componentDeps =
            ComponentDeps(
                playerSettingsRepository = playerSettingsRepository,
                systemStatusManager = SystemStatusManager(),
                appDispatchers = testAppDispatchers,
            )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun models_reactivelyUpdatesFromStore() =
        runTest(testDispatcher) {
            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultDetailsComponent(
                    componentContext = context,
                    storeFactory = storeFactory,
                    downloadRepository = downloadRepository,
                    animeRepository = animeRepository,
                    deps = componentDeps,
                )

            component.onIntent(DetailsStore.Intent.LoadDetails(canonicalHorimiya.id))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = component.models.value
            assertFalse(state.isLoading)
            assertNotNull(state.anime)
            assertEquals(canonicalHorimiya.id, state.anime.id)
            assertTrue(state.isBookmarked)
            assertEquals("watching", state.bookmarkStatus)

            lifecycle.destroy()
        }

    @Test
    fun getCachedColor_returnsCachedColorFromPaletteCache() =
        runTest(testDispatcher) {
            val posterUrl = "https://example.com/poster.jpg"
            val expectedColor = Color(0xFF112233)
            paletteCache.setColor("Catalog", posterUrl, expectedColor)

            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultDetailsComponent(
                    componentContext = context,
                    storeFactory = storeFactory,
                    downloadRepository = downloadRepository,
                    animeRepository = animeRepository,
                    deps = componentDeps,
                )

            assertEquals(expectedColor.value.toLong(), component.getCachedColorArgb(posterUrl))
            assertEquals(null, component.getCachedColorArgb(null))

            lifecycle.destroy()
        }

    @Test
    fun downloadOperations_delegateToRepositories() =
        runTest(testDispatcher) {
            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultDetailsComponent(
                    componentContext = context,
                    storeFactory = storeFactory,
                    downloadRepository = downloadRepository,
                    animeRepository = animeRepository,
                    deps = componentDeps,
                )

            val sources = component.getSources(canonicalHorimiya.id, canonicalHorimiya.name, canonicalHorimiya.russian)
            assertNotNull(sources)

            component.addDownload(
                animeId = canonicalHorimiya.id,
                episodeNumber = 1,
                animeName = canonicalHorimiya.name,
                russianName = canonicalHorimiya.russian,
                voiceoverName = "TestVO",
                sourceType = "TestType",
                videoUrl = "https://example.com/video.mp4",
            )
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(1, downloadRepository.getDownloads().size)

            component.deleteDownload(canonicalHorimiya.id, 1)
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(0, downloadRepository.getDownloads().size)

            lifecycle.destroy()
        }

    @Test
    fun downloadManagerSlot_controlsPresentationOfDownloadSheet() =
        runTest(testDispatcher) {
            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultDetailsComponent(
                    componentContext = context,
                    storeFactory = storeFactory,
                    downloadRepository = downloadRepository,
                    animeRepository = animeRepository,
                    deps = componentDeps,
                )

            assertEquals(null, component.downloadManagerSlot.value.child)

            component.onOpenDownloadManager()
            val activeChild = component.downloadManagerSlot.value.child
            assertNotNull(activeChild)
            assertEquals(DetailsComponent.DownloadManagerChild.DownloadManager, activeChild.instance)

            component.onDismissDownloadManager()
            assertEquals(null, component.downloadManagerSlot.value.child)

            lifecycle.destroy()
        }

    @Test
    fun feedbackSlot_controlsPresentationOfFeedbackSheet() =
        runTest(testDispatcher) {
            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val component =
                DefaultDetailsComponent(
                    componentContext = context,
                    storeFactory = storeFactory,
                    downloadRepository = downloadRepository,
                    animeRepository = animeRepository,
                    deps = componentDeps,
                )

            assertEquals(null, component.feedbackSlot.value.child)

            component.onOpenFeedback()
            val activeChild = component.feedbackSlot.value.child
            assertNotNull(activeChild)
            assertEquals(DetailsComponent.FeedbackChild.Feedback, activeChild.instance)

            component.onDismissFeedback()
            assertEquals(null, component.feedbackSlot.value.child)

            lifecycle.destroy()
        }
}
