@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.feature.settings.store

import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.states
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.domain.model.DownloadItem
import com.pilldev.zenith.domain.model.DownloadStatus
import com.pilldev.zenith.domain.model.StorageAnimeItem
import com.pilldev.zenith.domain.model.StorageStats
import com.pilldev.zenith.domain.model.StorageVoiceoverItem
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeDownloadRepository
import com.pilldev.zenith.domain.testing.FakeStorageManager
import com.pilldev.zenith.provider.model.MediaId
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MemoryManagementStoreTest {
    private val testDispatcher = StandardTestDispatcher()

    private val testAppDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private lateinit var storageManager: FakeStorageManager
    private lateinit var downloadRepository: FakeDownloadRepository
    private lateinit var factory: MemoryManagementStoreFactory

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        storageManager = FakeStorageManager(
            initialStats = StorageStats(
                videoBytes = 500_000_000L,
                posterBytes = 20_000_000L,
                coilCacheBytes = 50_000_000L,
                freeBytes = 10_000_000_000L,
                totalBytes = 64_000_000_000L,
            ),
            initialAnimeItems = listOf(
                StorageAnimeItem(
                    id = 54856,
                    name = "Horimiya: Piece",
                    russian = "Хоримия: Кусочек",
                    episodesCount = 13,
                    sizeBytes = 500_000_000L,
                    posterUrl = "https://example.com/poster.jpg",
                    voiceovers = listOf(
                        StorageVoiceoverItem(
                            voiceoverName = "Crunchyroll",
                            quality = "1080p",
                            episodesCount = 13,
                            sizeBytes = 500_000_000L,
                        ),
                    ),
                ),
            ),
        )

        downloadRepository = FakeDownloadRepository(
            initialDownloads = listOf(
                DownloadItem(
                    mediaId = MediaId("54856"),
                    episodeNumber = 1,
                    animeName = "Horimiya: Piece",
                    russianName = "Хоримия: Кусочек",
                    voiceoverName = "Crunchyroll",
                    sourceType = "ProviderA",
                    videoUrl = "https://video.example.com/ep1.mp4?quality=1080p",
                    localPath = "/data/ep1.mp4",
                    status = DownloadStatus.COMPLETED,
                    progress = 1f,
                    downloadedBytes = 250_000_000L,
                    totalBytes = 250_000_000L,
                    speedBytesPerSecond = 0L,
                    etaSeconds = 0L,
                    errorMessage = null,
                    timestamp = 1000L,
                ),
                DownloadItem(
                    mediaId = MediaId("54856"),
                    episodeNumber = 2,
                    animeName = "Horimiya: Piece",
                    russianName = "Хоримия: Кусочек",
                    voiceoverName = "Crunchyroll",
                    sourceType = "ProviderA",
                    videoUrl = "https://video.example.com/ep2.mp4?quality=1080p",
                    localPath = "/data/ep2.mp4",
                    status = DownloadStatus.COMPLETED,
                    progress = 1f,
                    downloadedBytes = 250_000_000L,
                    totalBytes = 250_000_000L,
                    speedBytesPerSecond = 0L,
                    etaSeconds = 0L,
                    errorMessage = null,
                    timestamp = 1001L,
                ),
            ),
        )

        factory = MemoryManagementStoreFactory(
            storeFactory = DefaultStoreFactory(),
            storageManager = storageManager,
            downloadRepository = downloadRepository,
            appDispatchers = testAppDispatchers,
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_loadsStorageStatsAndDownloadedAnimes() =
        runTest(testDispatcher) {
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val state = awaitItem()
                assertFalse(state.isLoading)
                assertNull(state.error)
                assertNotNull(state.stats)
                assertEquals(500_000_000L, state.stats.videoBytes)
                assertEquals(50_000_000L, state.stats.coilCacheBytes)
                assertEquals(1, state.downloadedAnimes.size)
                assertEquals(54856, state.downloadedAnimes.first().id)
            }
        }

    @Test
    fun clearCoilCache_clearsCacheAndPublishesMessage() =
        runTest(testDispatcher) {
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.labels.test {
                store.accept(MemoryManagementStore.Intent.ClearCoilCache)
                testDispatcher.scheduler.advanceUntilIdle()

                val label = awaitItem()
                assertTrue(label is MemoryManagementStore.Label.ShowMessage)
                assertEquals("Кэш изображений очищен", label.message)
                assertEquals(1, storageManager.clearCoilCacheCallCount)
                assertEquals(0L, store.state.stats?.coilCacheBytes)
            }
        }

    @Test
    fun clearMetadataCache_clearsCacheAndPublishesMessage() =
        runTest(testDispatcher) {
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.labels.test {
                store.accept(MemoryManagementStore.Intent.ClearMetadataCache)
                testDispatcher.scheduler.advanceUntilIdle()

                val label = awaitItem()
                assertTrue(label is MemoryManagementStore.Label.ShowMessage)
                assertEquals("Кэш метаданных очищен", label.message)
                assertEquals(1, storageManager.clearMetadataCacheCallCount)
                assertEquals(0L, store.state.stats?.posterBytes)
            }
        }

    @Test
    fun deleteAnime_deletesAllDownloadsForAnime() =
        runTest(testDispatcher) {
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(2, downloadRepository.getDownloadsForAnime(MediaId("54856")).size)

            store.labels.test {
                store.accept(MemoryManagementStore.Intent.DeleteAnime(54856))
                testDispatcher.scheduler.advanceUntilIdle()

                val label = awaitItem()
                assertTrue(label is MemoryManagementStore.Label.ShowMessage)
                assertEquals("Аниме удалено с устройства", label.message)
                assertEquals(0, downloadRepository.getDownloadsForAnime(MediaId("54856")).size)
            }
        }

    @Test
    fun deleteVoiceover_filtersAndDeletesMatchingEpisodes() =
        runTest(testDispatcher) {
            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.labels.test {
                store.accept(
                    MemoryManagementStore.Intent.DeleteVoiceover(
                        animeId = 54856,
                        voiceoverName = "Crunchyroll",
                        quality = "1080p",
                    ),
                )
                testDispatcher.scheduler.advanceUntilIdle()

                val label = awaitItem()
                assertTrue(label is MemoryManagementStore.Label.ShowMessage)
                assertEquals("Озвучка удалена с устройства", label.message)
                assertEquals(0, downloadRepository.getDownloadsForAnime(MediaId("54856")).size)
            }
        }

    @Test
    fun loadStats_whenStorageManagerThrows_setsErrorState() =
        runTest(testDispatcher) {
            storageManager.shouldFail = true
            storageManager.errorMessage = "Disk IO Failure"

            val store = factory.create()
            testDispatcher.scheduler.advanceUntilIdle()

            store.states.test {
                val state = awaitItem()
                assertFalse(state.isLoading)
                assertEquals("Disk IO Failure", state.error)
            }
        }
}
