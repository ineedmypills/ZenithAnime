package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.DesktopPlatformContext
import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.data.filesDir
import com.pilldev.zenith.data.local.DownloadEntity
import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao
import com.pilldev.zenith.data.local.dao.ZenithDownloadDao
import com.pilldev.zenith.data.testing.FakeAppNotificationManager
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.model.DownloadStatus
import com.pilldev.zenith.domain.model.TorrentMetrics
import com.pilldev.zenith.domain.model.TorrentPhase
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeResolveEpisodeUrlUseCase
import com.pilldev.zenith.domain.testing.FakeTorrentClient
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class DownloadEngineTest {
    private val testAppDispatchers =
        object : AppDispatchers {
            override val main = Dispatchers.Unconfined
            override val io = Dispatchers.Unconfined
            override val default = Dispatchers.Unconfined
            override val unconfined = Dispatchers.Unconfined
        }

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val mockResolveUseCase = FakeResolveEpisodeUrlUseCase()
    private val mockNotificationManager = FakeAppNotificationManager()
    private val fakeTorrentClient = FakeTorrentClient()
    private lateinit var database: ZenithDatabase
    private lateinit var downloadDao: ZenithDownloadDao
    private lateinit var animeCacheDao: ZenithAnimeCacheDao
    private lateinit var torrentEngine: DownloadTorrentEngine
    private val platformContext: PlatformContext = DesktopPlatformContext()

    @Before
    fun setup() {
        database = createInMemoryTestDatabase()
        downloadDao = database.downloadDao()
        animeCacheDao = database.animeCacheDao()
        torrentEngine = DownloadTorrentEngine(downloadDao, testAppDispatchers, fakeTorrentClient)
    }

    @After
    fun teardown() {
        database.close()
    }

    private fun createRepository(): DownloadRepositoryImpl {
        val hlsEngine = DownloadHlsEngine(HttpClient(), downloadDao, testAppDispatchers)
        val httpEngine = DownloadHttpEngine(HttpClient(), downloadDao, testAppDispatchers)
        return DownloadRepositoryImpl(
            context = platformContext,
            dao = downloadDao,
            animeCacheDao = animeCacheDao,
            resolveEpisodeUrlUseCase = mockResolveUseCase,
            downloadNotificationManager = mockNotificationManager,
            appDispatchers = testAppDispatchers,
            applicationScope = applicationScope,
            hlsEngine = hlsEngine,
            httpEngine = httpEngine,
            torrentEngine = torrentEngine,
            networkObserverFactory = JvmDownloadNetworkObserverFactory(),
        )
    }

    private suspend fun waitUntil(
        timeoutMs: Long = 3000L,
        condition: suspend () -> Boolean,
    ) {
        val start = System.currentTimeMillis()
        while (!condition()) {
            if (System.currentTimeMillis() - start > timeoutMs) {
                break
            }
            kotlinx.coroutines.delay(20)
        }
    }

    @Test
    fun downloadRepository_cascadeDeletion_removesEpisodeFolderAndDbEntry() =
        runTest {
            val mediaId = CanonicalAnimeFixtures.HORIMIYA.mediaId
            val episodeNumber = 1
            val voiceover = "Crunchyroll"
            val sanitizedVo = voiceover.replace("[^a-zA-Z0-9]".toRegex(), "_")

            val episodeDir = File(platformContext.filesDir.toFile(), "downloads/${mediaId.value}/ep_${episodeNumber}_$sanitizedVo")
            episodeDir.mkdirs()
            val mockFile = File(episodeDir, "playlist.m3u8")
            mockFile.writeText("#EXTM3U\n")

            downloadDao.insertDownload(
                DownloadEntity(
                    mediaId = mediaId.value,
                    episodeNumber = episodeNumber,
                    animeName = "Horimiya",
                    russianName = "Хоримия",
                    voiceoverName = voiceover,
                    sourceType = "PROVIDER_A",
                    videoUrl = "https://example.com/stream.m3u8",
                    localPath = mockFile.absolutePath,
                    status = DownloadStatus.COMPLETED.name,
                    progress = 1.0f,
                    downloadedBytes = 1000,
                    totalBytes = 1000,
                    speedBytesPerSecond = 0,
                    etaSeconds = 0,
                    errorMessage = null,
                    timestamp = System.currentTimeMillis(),
                    resumeData = null,
                ),
            )

            val repo = createRepository()

            assertTrue(mockFile.exists())
            repo.deleteDownload(mediaId, episodeNumber)

            assertFalse(mockFile.exists())
            assertFalse(episodeDir.exists())
            val inDb = repo.getDownload(mediaId, episodeNumber)
            assertEquals(null, inDb)
        }

    @Test
    fun downloadRepository_pauseAndResume_updatesStatus() =
        runTest {
            val mediaId = CanonicalAnimeFixtures.NEVERLAND.mediaId
            val episodeNumber = 1

            downloadDao.insertDownload(
                DownloadEntity(
                    mediaId = mediaId.value,
                    episodeNumber = episodeNumber,
                    animeName = "Neverland",
                    russianName = "Неверленд",
                    voiceoverName = "Studio Band",
                    sourceType = "PROVIDER_A",
                    videoUrl = "https://example.com/stream.m3u8",
                    localPath = null,
                    status = DownloadStatus.DOWNLOADING.name,
                    progress = 0.5f,
                    downloadedBytes = 500,
                    totalBytes = 1000,
                    speedBytesPerSecond = 100,
                    etaSeconds = 5,
                    errorMessage = null,
                    timestamp = System.currentTimeMillis(),
                    resumeData = null,
                ),
            )

            val repo = createRepository()

            repo.pauseDownload(mediaId, episodeNumber)
            val paused = repo.getDownload(mediaId, episodeNumber)
            assertEquals(DownloadStatus.PENDING, paused?.status)
        }

    @Test
    fun downloadRepository_missingProviderIdFailsInsteadOfFallingBackToProviderA() =
        runTest {
            val mediaId = CanonicalAnimeFixtures.HORIMIYA.mediaId
            downloadDao.insertDownload(
                DownloadEntity(
                    mediaId = mediaId.value,
                    episodeNumber = 1,
                    animeName = "Horimiya",
                    russianName = "Хоримия",
                    voiceoverName = "Crunchyroll",
                    sourceType = "",
                    videoUrl = "https://example.com/stream.m3u8",
                    localPath = null,
                    status = DownloadStatus.PENDING.name,
                    progress = 0f,
                    downloadedBytes = 0,
                    totalBytes = 0,
                    speedBytesPerSecond = 0,
                    etaSeconds = 0,
                    errorMessage = null,
                    timestamp = System.currentTimeMillis(),
                    resumeData = null,
                ),
            )

            createRepository()
            waitUntil { downloadDao.getDownload(mediaId.value, 1)?.status == DownloadStatus.FAILED.name }

            val failed = downloadDao.getDownload(mediaId.value, 1)
            assertEquals(DownloadStatus.FAILED.name, failed?.status)
            assertTrue(failed?.errorMessage.orEmpty().contains("without a provider ID"))
            assertEquals(null, mockResolveUseCase.lastProviderId)
        }

    @Test
    fun downloadRepository_batchDeleteDownloads_removesAllSpecifiedEntriesAndFiles() =
        runTest {
            val mediaId = CanonicalAnimeFixtures.HORIMIYA.mediaId
            val voiceover = "Crunchyroll"
            val sanitizedVo = voiceover.replace("[^a-zA-Z0-9]".toRegex(), "_")

            val ep1Dir = File(platformContext.filesDir.toFile(), "downloads/${mediaId.value}/ep_1_$sanitizedVo")
            ep1Dir.mkdirs()
            val ep1File = File(ep1Dir, "playlist.m3u8")
            ep1File.writeText("#EXTM3U\n")

            val ep2Dir = File(platformContext.filesDir.toFile(), "downloads/${mediaId.value}/ep_2_$sanitizedVo")
            ep2Dir.mkdirs()
            val ep2File = File(ep2Dir, "playlist.m3u8")
            ep2File.writeText("#EXTM3U\n")

            downloadDao.insertDownload(
                DownloadEntity(
                    mediaId = mediaId.value,
                    episodeNumber = 1,
                    animeName = "Horimiya",
                    russianName = "Хоримия",
                    voiceoverName = voiceover,
                    sourceType = "PROVIDER_A",
                    videoUrl = "https://example.com/stream1.m3u8",
                    localPath = ep1File.absolutePath,
                    status = DownloadStatus.COMPLETED.name,
                    progress = 1.0f,
                    downloadedBytes = 1000,
                    totalBytes = 1000,
                    speedBytesPerSecond = 0,
                    etaSeconds = 0,
                    errorMessage = null,
                    timestamp = System.currentTimeMillis(),
                    resumeData = null,
                ),
            )
            downloadDao.insertDownload(
                DownloadEntity(
                    mediaId = mediaId.value,
                    episodeNumber = 2,
                    animeName = "Horimiya",
                    russianName = "Хоримия",
                    voiceoverName = voiceover,
                    sourceType = "PROVIDER_A",
                    videoUrl = "https://example.com/stream2.m3u8",
                    localPath = ep2File.absolutePath,
                    status = DownloadStatus.COMPLETED.name,
                    progress = 1.0f,
                    downloadedBytes = 1000,
                    totalBytes = 1000,
                    speedBytesPerSecond = 0,
                    etaSeconds = 0,
                    errorMessage = null,
                    timestamp = System.currentTimeMillis(),
                    resumeData = null,
                ),
            )

            val repo = createRepository()

            assertEquals(2, repo.getDownloadsForAnime(mediaId).size)
            repo.deleteDownloads(mediaId, listOf(1, 2))

            assertFalse(ep1File.exists())
            assertFalse(ep2File.exists())
            assertEquals(0, repo.getDownloadsForAnime(mediaId).size)
        }

    @Test
    fun downloadRepository_torrentDownload_progressAndCompletion_persistsStateAndResumeData() =
        runTest {
            val mediaId = CanonicalAnimeFixtures.BOCCHI.mediaId
            val episodeNumber = 1
            val magnetUrl = "magnet:?xt=urn:btih:b0cch170rr3n7d0wnl04d"
            val expectedResumeBytes = byteArrayOf(10, 20, 30, 40)
            val expectedFilePath = "/path/to/downloaded/bocchi_ep1.mkv"

            fakeTorrentClient.fakeResumeData = expectedResumeBytes
            fakeTorrentClient.mutableSelectedFilePath.value = expectedFilePath
            fakeTorrentClient.mutableMetrics.value =
                TorrentMetrics(
                    phase = TorrentPhase.FINISHED,
                    progress = 100f,
                    downloadSpeedBytesPerSec = 500_000L,
                )

            val repo = createRepository()

            repo.addDownload(
                mediaId = mediaId,
                episodeNumber = episodeNumber,
                animeName = "Bocchi the Rock!",
                russianName = "Одинокий рокер!",
                voiceoverName = "ProviderC",
                sourceType = "TORRENT",
                videoUrl = magnetUrl,
            )

            waitUntil {
                val item = repo.getDownload(mediaId, episodeNumber)
                item?.status == DownloadStatus.COMPLETED && item.localPath != null
            }

            val downloadItem = repo.getDownload(mediaId, episodeNumber)
            assertEquals(DownloadStatus.COMPLETED, downloadItem?.status)
            assertEquals(1.0f, downloadItem?.progress ?: 0f, 0.01f)
            assertEquals(expectedFilePath, downloadItem?.localPath)

            val entity = downloadDao.getDownload(mediaId.value, episodeNumber)
            assertArrayEquals(expectedResumeBytes, entity?.resumeData)
        }

    @Test
    fun downloadRepository_torrentDownload_restartResumesWithSavedResumeData() =
        runTest {
            val mediaId = CanonicalAnimeFixtures.BOCCHI.mediaId
            val episodeNumber = 2
            val magnetUrl = "magnet:?xt=urn:btih:r35um3t0rr3n7d0wnl04d"
            val existingResumeBytes = byteArrayOf(99, 88, 77, 66)

            downloadDao.insertDownload(
                DownloadEntity(
                    mediaId = mediaId.value,
                    episodeNumber = episodeNumber,
                    animeName = "Bocchi the Rock!",
                    russianName = "Одинокий рокер!",
                    voiceoverName = "ProviderC",
                    sourceType = "TORRENT",
                    videoUrl = magnetUrl,
                    localPath = null,
                    status = DownloadStatus.DOWNLOADING.name,
                    progress = 0.5f,
                    downloadedBytes = 500,
                    totalBytes = 1000,
                    speedBytesPerSecond = 200,
                    etaSeconds = 10,
                    errorMessage = null,
                    timestamp = System.currentTimeMillis(),
                    resumeData = existingResumeBytes,
                ),
            )

            fakeTorrentClient.mutableSelectedFilePath.value = "/path/to/ep2.mkv"
            fakeTorrentClient.mutableMetrics.value =
                TorrentMetrics(
                    phase = TorrentPhase.FINISHED,
                    progress = 100f,
                )

            val repo = createRepository()
            waitUntil { fakeTorrentClient.startedMagnetUri != null }

            assertEquals(magnetUrl, fakeTorrentClient.startedMagnetUri)
            assertEquals(episodeNumber, fakeTorrentClient.startedTargetEpisode)
            assertArrayEquals(existingResumeBytes, fakeTorrentClient.lastLoadedResumeData)
        }

    @Test
    fun downloadTorrentEngine_pauseAndResume_persistsResumeData() =
        runTest {
            val mediaId = "12345"
            val episodeNumber = 1
            val magnetUrl = "magnet:?xt=urn:btih:t35t1nf0h45h"
            val resumeBytes = byteArrayOf(1, 2, 3, 4, 5)

            downloadDao.insertDownload(
                DownloadEntity(
                    mediaId = mediaId,
                    episodeNumber = episodeNumber,
                    animeName = "Test Anime",
                    russianName = "Тест",
                    voiceoverName = "Subtitles",
                    sourceType = "TORRENT",
                    videoUrl = magnetUrl,
                    localPath = null,
                    status = DownloadStatus.PENDING.name,
                    progress = 0f,
                    downloadedBytes = 0,
                    totalBytes = 0,
                    speedBytesPerSecond = 0,
                    etaSeconds = 0,
                    errorMessage = null,
                    timestamp = System.currentTimeMillis(),
                    resumeData = null,
                ),
            )

            fakeTorrentClient.fakeResumeData = resumeBytes
            fakeTorrentClient.mutableSelectedFilePath.value = "/path/to/video.mkv"
            fakeTorrentClient.mutableMetrics.value =
                TorrentMetrics(
                    phase = TorrentPhase.FINISHED,
                    progress = 100f,
                )

            val destFile = platformContext.filesDir / "test.mkv"
            torrentEngine.downloadTorrent(
                mediaId = mediaId,
                episodeNumber = episodeNumber,
                torrentUrl = magnetUrl,
                episodeDir = platformContext.filesDir,
                destFile = destFile,
            )

            val entity = downloadDao.getDownload(mediaId, episodeNumber)
            assertEquals(DownloadStatus.COMPLETED.name, entity?.status)
            assertArrayEquals(resumeBytes, entity?.resumeData)
        }
}
