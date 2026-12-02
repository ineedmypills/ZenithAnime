@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.details.store

import androidx.compose.ui.graphics.Color
import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.states
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.SourceFetchResult
import com.pilldev.zenith.domain.model.TranslationType
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeAnimeRepository
import com.pilldev.zenith.domain.testing.FakeAuthRepository
import com.pilldev.zenith.domain.testing.FakeBookmarkRepository
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.domain.usecase.anime.GetAnimeFullDetailsUseCase
import com.pilldev.zenith.provider.model.ProviderId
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DetailsStoreTest {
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
    private lateinit var playerSettings: FakePlayerSettingsRepository
    private lateinit var authRepository: FakeAuthRepository
    private lateinit var paletteCache: PaletteCache
    private lateinit var factory: DetailsStoreFactory

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        animeRepository = FakeAnimeRepository(listOf(canonicalHorimiya))
        bookmarkRepository = FakeBookmarkRepository(
            listOf(BookmarkItem(anime = canonicalHorimiya, status = "watching")),
        )
        playerSettings = FakePlayerSettingsRepository()
        authRepository = FakeAuthRepository()
        paletteCache = PaletteCache()

        val deps =
            DetailsStoreFactoryDeps(
                getAnimeFullDetailsUseCase = GetAnimeFullDetailsUseCase(animeRepository, testAppDispatchers),
                bookmarkRepository = bookmarkRepository,
                animeRepository = animeRepository,
            )

        factory =
            DetailsStoreFactory(
                storeFactory = DefaultStoreFactory(),
                deps = deps,
                authRepository = authRepository,
                playerSettings = playerSettings,
                paletteCache = paletteCache,
                appDispatchers = testAppDispatchers,
            )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadDetails_existingBookmark_updatesStateWithoutPublishingFeedbackPrompt() =
        runTest(testDispatcher) {
            val store = factory.create()

            store.labels.test {
                store.accept(DetailsStore.Intent.LoadDetails(canonicalHorimiya.id))
                testDispatcher.scheduler.advanceUntilIdle()

                store.states.test {
                    val state = awaitItem()
                    assertTrue(state.isBookmarked)
                    assertEquals("watching", state.bookmarkStatus)
                    assertEquals(canonicalHorimiya.id, state.anime?.id)
                }

                expectNoEvents()
            }
        }

    @Test
    fun updateBookmarkStatus_withStatusAndDopamineThresholdReached_publishesShowFeedbackPrompt() =
        runTest(testDispatcher) {
            playerSettings.shouldShowDopamineFeedbackValue = true
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.labels.test {
                store.accept(DetailsStore.Intent.UpdateBookmarkStatus(canonicalHorimiya, "completed"))
                testDispatcher.scheduler.advanceUntilIdle()

                val label = awaitItem()
                assertTrue(label is DetailsStore.Label.ShowFeedbackPrompt)
                assertEquals(14, playerSettings.postponeFeedbackDays)
                assertTrue(playerSettings.recordBookmarkAddedCalls > 0)
            }

            val saved = bookmarkRepository.getBookmark(canonicalHorimiya.mediaId)
            assertEquals("completed", saved?.status)
        }

    @Test
    fun updateBookmarkStatus_withStatusAndNoDopamineThreshold_doesNotPublishFeedbackPrompt() =
        runTest(testDispatcher) {
            playerSettings.shouldShowDopamineFeedbackValue = false
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.labels.test {
                store.accept(DetailsStore.Intent.UpdateBookmarkStatus(canonicalHorimiya, "planned"))
                testDispatcher.scheduler.advanceUntilIdle()

                expectNoEvents()
            }

            val saved = bookmarkRepository.getBookmark(canonicalHorimiya.mediaId)
            assertEquals("planned", saved?.status)
        }

    @Test
    fun updateBookmarkStatus_nullStatus_unbookmark_doesNotPublishFeedbackPrompt() =
        runTest(testDispatcher) {
            playerSettings.shouldShowDopamineFeedbackValue = true
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.labels.test {
                store.accept(DetailsStore.Intent.UpdateBookmarkStatus(canonicalHorimiya, null))
                testDispatcher.scheduler.advanceUntilIdle()

                expectNoEvents()
            }

            val saved = bookmarkRepository.getBookmark(canonicalHorimiya.mediaId)
            assertNull(saved)
        }

    @Test
    fun loadDetails_withCachedImmersiveColor_setsImmersiveColor() =
        runTest(testDispatcher) {
            val posterUrl = canonicalHorimiya.displayPoster ?: "https://example.com/poster.jpg"
            val expectedColor = Color(0xFF112233)
            paletteCache.setColor("Catalog", posterUrl, expectedColor)

            val store = factory.create()
            store.accept(DetailsStore.Intent.LoadDetails(canonicalHorimiya.id, previewPoster = posterUrl))
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(expectedColor.value.toLong(), store.state.immersiveColor)
        }

    @Test
    fun settingsChange_activePosters_reloadsDetailsAndAppliesProviderColor() =
        runTest(testDispatcher) {
            val providerBPoster = "https://example.com/horimiya.jpg"
            val providerBColor = Color(0xFF445566)
            animeRepository.providerPosters["${canonicalHorimiya.id}|ProviderB"] = providerBPoster
            paletteCache.setColor("ProviderB", providerBPoster, providerBColor)

            val store = factory.create()
            store.accept(DetailsStore.Intent.LoadDetails(canonicalHorimiya.id))
            testDispatcher.scheduler.advanceUntilIdle()

            // Switch to ProviderB
            playerSettings._activePosters.value = setOf("ProviderB")
            playerSettings._posterFallbackOrder.value = listOf("ProviderB")
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(providerBPoster, store.state.alPosterUrl)
            assertEquals(providerBColor.value.toLong(), store.state.immersiveColor)
        }

    @Test
    fun updateImmersiveColor_whenColorAlreadySet_doesNotOverwriteExistingColor() =
        runTest(testDispatcher) {
            val posterUrl = canonicalHorimiya.displayPoster ?: "https://example.com/poster.jpg"
            val initialColor = Color(0xFF112233)
            val uiExtractedColor = Color(0xFF998877)
            paletteCache.setColor("Catalog", posterUrl, initialColor)

            val store = factory.create()
            store.accept(DetailsStore.Intent.LoadDetails(canonicalHorimiya.id, previewPoster = posterUrl))
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(initialColor.value.toLong(), store.state.immersiveColor)

            // UI tries to update color after AsyncImage loads
            store.accept(DetailsStore.Intent.UpdateImmersiveColor(posterUrl, uiExtractedColor.value.toLong()))
            testDispatcher.scheduler.advanceUntilIdle()

            // Color must NOT be overwritten, preventing theme shift/flicker
            assertEquals(initialColor.value.toLong(), store.state.immersiveColor)
            // But cache should have the color
            assertEquals(uiExtractedColor, paletteCache.getColor(posterUrl))
        }

    @Test
    fun updateImmersiveColor_whenColorNull_setsImmersiveColor() =
        runTest(testDispatcher) {
            val posterUrl = "https://example.com/nocache.jpg"
            val newColor = Color(0xFF556677)

            val store = factory.create()
            assertNull(store.state.immersiveColor)

            store.accept(DetailsStore.Intent.UpdateImmersiveColor(posterUrl, newColor.value.toLong()))
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(newColor.value.toLong(), store.state.immersiveColor)
            assertEquals(newColor, paletteCache.getColor(posterUrl))
        }

    @Test
    fun playbackMode_defaultsToStreamingAndUpdatesState() =
        runTest(testDispatcher) {
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(PlaybackMode.STREAMING, store.state.playbackMode)

            playerSettings.setPlaybackMode(PlaybackMode.TORRENTS)
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(PlaybackMode.TORRENTS, store.state.playbackMode)
        }

    @Test
    fun torrentsMode_loadsTorrentReleasesOnDetailsLoad() =
        runTest(testDispatcher) {
            playerSettings.setPlaybackMode(PlaybackMode.TORRENTS)

            val torrentRelease = VideoSource(
                name = "Horimiya [01-13] 1080p",
                translationName = "Subs",
                translationType = TranslationType.SUB,
                providerId = ProviderId("torrent"),
                episodes = listOf(
                    EpisodeSource(number = 1, url = "magnet:?xt=urn:btih:1"),
                    EpisodeSource(number = 2, url = "magnet:?xt=urn:btih:1"),
                ),
                quality = "1080p",
            )
            animeRepository.sourcesResult = SourceFetchResult(listOf(torrentRelease), false)

            val store = factory.create()
            store.accept(DetailsStore.Intent.LoadDetails(canonicalHorimiya.id))
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(1, store.state.torrentReleases.size)
            assertEquals(
                "Horimiya [01-13] 1080p",
                store.state.torrentReleases
                    .first()
                    .name
            )
        }

    @Test
    fun selectTorrentRelease_updatesSelectedTorrentReleaseInState() =
        runTest(testDispatcher) {
            val store = factory.create()
            val release = VideoSource(
                name = "Horimiya 1080p",
                translationName = "Subs",
                translationType = TranslationType.SUB,
                providerId = ProviderId("torrent"),
                episodes = listOf(EpisodeSource(number = 1, url = "magnet:?xt=urn:btih:1")),
            )

            store.accept(DetailsStore.Intent.SelectTorrentRelease(release))
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(release, store.state.selectedTorrentRelease)

            store.accept(DetailsStore.Intent.SelectTorrentRelease(null))
            testDispatcher.scheduler.advanceUntilIdle()
            assertNull(store.state.selectedTorrentRelease)
        }

    @Test
    fun playTorrentEpisode_savesLastPlayerAndEmitsPlayEpisodeLabel() =
        runTest(testDispatcher) {
            val store = factory.create()
            val release = VideoSource(
                name = "Horimiya 1080p",
                translationName = "Subs",
                translationType = TranslationType.SUB,
                providerId = ProviderId("torrent"),
                episodes = listOf(EpisodeSource(number = 2, url = "magnet:?xt=urn:btih:1")),
            )

            store.labels.test {
                store.accept(DetailsStore.Intent.PlayTorrentEpisode(canonicalHorimiya, 2, release))
                testDispatcher.scheduler.advanceUntilIdle()

                val label = awaitItem()
                assertTrue(label is DetailsStore.Label.PlayEpisode)
                assertEquals(canonicalHorimiya.id, label.anime.id)
                assertEquals(2, label.episodeNumber)
                assertEquals("Horimiya 1080p", label.releaseName)
                assertEquals("Horimiya 1080p", authRepository.getLastPlayer(canonicalHorimiya.id))
            }
        }

    @Test
    fun hasVideoProvider_withMediaProviderOnly_trueForStreamingFalseForTorrents() =
        runTest(testDispatcher) {
            val mediaProvider = object : com.pilldev.zenith.provider.ZenithProvider {
                override val manifest = com.pilldev.zenith.provider.model.PluginManifest(
                    id = ProviderId("media_streamer"),
                    name = "MediaStreamer",
                    version = "1.0",
                    capabilities = setOf(com.pilldev.zenith.provider.model.ProviderCapability.MEDIA_SOURCE),
                )

                override suspend fun dispose() {}
            }
            val registry = com.pilldev.zenith.domain.testing
                .FakeProviderRegistry(listOf(mediaProvider))
            val depsWithRegistry = DetailsStoreFactoryDeps(
                getAnimeFullDetailsUseCase = GetAnimeFullDetailsUseCase(animeRepository, testAppDispatchers),
                bookmarkRepository = bookmarkRepository,
                providerRegistry = registry,
                animeRepository = animeRepository,
            )
            val customFactory = DetailsStoreFactory(
                storeFactory = DefaultStoreFactory(),
                deps = depsWithRegistry,
                authRepository = authRepository,
                playerSettings = playerSettings,
                paletteCache = paletteCache,
                appDispatchers = testAppDispatchers,
            )
            playerSettings.setPlaybackMode(PlaybackMode.STREAMING)
            val store = customFactory.create()
            testDispatcher.scheduler.advanceUntilIdle()
            assertTrue(store.state.hasVideoProvider)

            playerSettings.setPlaybackMode(PlaybackMode.TORRENTS)
            testDispatcher.scheduler.advanceUntilIdle()
            assertFalse(store.state.hasVideoProvider)
        }

    @Test
    fun hasVideoProvider_withTorrentProviderOnly_falseForStreamingTrueForTorrents() =
        runTest(testDispatcher) {
            val torrentProvider = object : com.pilldev.zenith.provider.ZenithProvider {
                override val manifest = com.pilldev.zenith.provider.model.PluginManifest(
                    id = ProviderId("torrent_tracker"),
                    name = "TorrentTracker",
                    version = "1.0",
                    capabilities = setOf(com.pilldev.zenith.provider.model.ProviderCapability.TORRENT_SOURCE),
                )

                override suspend fun dispose() {}
            }
            val registry = com.pilldev.zenith.domain.testing
                .FakeProviderRegistry(listOf(torrentProvider))
            val depsWithRegistry = DetailsStoreFactoryDeps(
                getAnimeFullDetailsUseCase = GetAnimeFullDetailsUseCase(animeRepository, testAppDispatchers),
                bookmarkRepository = bookmarkRepository,
                providerRegistry = registry,
                animeRepository = animeRepository,
            )
            val customFactory = DetailsStoreFactory(
                storeFactory = DefaultStoreFactory(),
                deps = depsWithRegistry,
                authRepository = authRepository,
                playerSettings = playerSettings,
                paletteCache = paletteCache,
                appDispatchers = testAppDispatchers,
            )
            playerSettings.setPlaybackMode(PlaybackMode.STREAMING)
            val store = customFactory.create()
            testDispatcher.scheduler.advanceUntilIdle()
            assertFalse(store.state.hasVideoProvider)

            playerSettings.setPlaybackMode(PlaybackMode.TORRENTS)
            testDispatcher.scheduler.advanceUntilIdle()
            assertTrue(store.state.hasVideoProvider)
        }

    @Test
    fun loadDetails_whenMainPosterResolvesNull_preservesPreviewPoster() =
        runTest(testDispatcher) {
            val previewUrl = "https://preview.example.com/horimiya.jpg"
            playerSettings.setActivePosters(emptySet())
            playerSettings.setPosterFallbackOrder(emptyList())

            val store = factory.create()
            store.accept(
                DetailsStore.Intent.LoadDetails(
                    animeId = canonicalHorimiya.id,
                    previewAnime = canonicalHorimiya,
                    previewPoster = previewUrl,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(previewUrl, store.state.resolvedPosterUrl)
        }

    @Test
    fun loadDetails_whenSecondaryAnimeHasNullMetadata_preservesPreviewDescriptionGenresAndPoster() =
        runTest(testDispatcher) {
            val previewAnime = canonicalHorimiya.copy(
                description = "Full preview synopsis",
                genres = listOf(
                    com.pilldev.zenith.domain.model
                        .Genre(id = 1, name = "Romance")
                ),
                posterUrl = "https://preview.example.com/poster.jpg",
            )
            val sparseRemoteAnime = com.pilldev.zenith.domain.model.Anime(
                id = canonicalHorimiya.id,
                name = canonicalHorimiya.name,
                description = null,
                genres = null,
                poster = null,
                posterUrl = null,
            )
            animeRepository.getAnimeDetailsHandler = { sparseRemoteAnime }

            val store = factory.create()
            store.accept(
                DetailsStore.Intent.LoadDetails(
                    animeId = canonicalHorimiya.id,
                    previewAnime = previewAnime,
                    previewPoster = previewAnime.posterUrl,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("Full preview synopsis", store.state.anime?.description)
            assertEquals(
                1,
                store.state.anime
                    ?.genres
                    ?.size
            )
            assertEquals(
                "Romance",
                store.state.anime
                    ?.genres
                    ?.firstOrNull()
                    ?.name
            )
            assertEquals("https://preview.example.com/poster.jpg", store.state.anime?.displayPoster)
            assertEquals("https://preview.example.com/poster.jpg", store.state.resolvedPosterUrl)
        }

    @Test
    fun loadDetails_crossProviderIdCollision_guardsAgainstUnrelatedActiveCatalog() =
        runTest(testDispatcher) {
            val providerCId = 9542
            val previewFromProviderC = com.pilldev.zenith.domain.model.Anime(
                id = providerCId,
                name = "Sousou no Frieren",
                russian = "Провожающая в последний путь Фрирен",
                description = "Frieren journey",
                posterUrl = "https://example.com/frieren.jpg",
                mediaRef = com.pilldev.zenith.provider.model.MediaRef(
                    id = com.pilldev.zenith.provider.model
                        .MediaId(providerCId.toString()),
                    externalIds = mapOf(ProviderId("zenith:source") to "provider_c"),
                    title = "Sousou no Frieren",
                ),
            )
            // Simulate active catalog provider switched to altcatalog where id=9542 is an unrelated anime
            playerSettings.setMetadataProvider("altcatalog")
            var detailsQueriedOnActiveCatalog = false
            animeRepository.getAnimeDetailsHandler = {
                detailsQueriedOnActiveCatalog = true
                com.pilldev.zenith.domain.model.Anime(
                    id = providerCId,
                    name = "Puttsun Make Love",
                    mediaRef = com.pilldev.zenith.provider.model.MediaRef(
                        id = com.pilldev.zenith.provider.model
                            .MediaId(providerCId.toString()),
                        externalIds = mapOf(ProviderId("zenith:source") to "altcatalog"),
                    ),
                )
            }
            animeRepository.relatedAnimes = mapOf(
                providerCId to listOf(
                    com.pilldev.zenith.domain.model.RelatedAnime(
                        relation = "related",
                        anime = com.pilldev.zenith.domain.model.Anime(
                            id = 999,
                            name = "Unrelated AltCatalog Item",
                            mediaRef = com.pilldev.zenith.provider.model.MediaRef(
                                id = com.pilldev.zenith.provider.model
                                    .MediaId("999"),
                                externalIds = mapOf(ProviderId("zenith:source") to "altcatalog"),
                            ),
                        ),
                    ),
                ),
            )

            val store = factory.create()
            store.accept(
                DetailsStore.Intent.LoadDetails(
                    animeId = providerCId,
                    previewAnime = previewFromProviderC,
                    previewPoster = previewFromProviderC.posterUrl,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            assertFalse(detailsQueriedOnActiveCatalog)
            assertEquals("Sousou no Frieren", store.state.anime?.name)
            assertEquals("Frieren journey", store.state.anime?.description)
            assertEquals("https://example.com/frieren.jpg", store.state.resolvedPosterUrl)
            assertTrue(store.state.relatedAnime.isEmpty())
            assertFalse(store.state.isLoading)
        }
}
