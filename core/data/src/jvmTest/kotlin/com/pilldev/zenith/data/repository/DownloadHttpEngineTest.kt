package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.DownloadEntity
import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithDownloadDao
import com.pilldev.zenith.domain.model.DownloadStatus
import com.pilldev.zenith.domain.repository.AppDispatchers
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class DownloadHttpEngineTest {
    private val testDispatchers =
        object : AppDispatchers {
            override val main = Dispatchers.Unconfined
            override val io = Dispatchers.Unconfined
            override val default = Dispatchers.Unconfined
            override val unconfined = Dispatchers.Unconfined
        }

    private lateinit var database: ZenithDatabase
    private lateinit var downloadDao: ZenithDownloadDao
    private lateinit var tempDir: File

    @Before
    fun setup() {
        database = createInMemoryTestDatabase()
        downloadDao = database.downloadDao()
        tempDir = Files.createTempDirectory("zenith_download_http_test").toFile()
    }

    @After
    fun teardown() {
        database.close()
        tempDir.deleteRecursively()
    }

    private suspend fun insertInitialDownload(
        mediaId: String,
        episodeNumber: Int
    ) {
        downloadDao.insertDownload(
            DownloadEntity(
                mediaId = mediaId,
                episodeNumber = episodeNumber,
                animeName = "Test Anime",
                russianName = "Тест",
                voiceoverName = "Voiceover",
                sourceType = "DIRECT",
                videoUrl = "https://example.com/video.mp4",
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
    }

    @Test
    fun downloadHttp_fullDownload_streamsDirectlyAndCompletes() =
        runTest {
            insertInitialDownload("101", 1)
            val payload = ByteArray(192 * 1024) { (it % 127).toByte() }
            val client =
                HttpClient(
                    MockEngine { request ->
                        assertEquals("https://example.com/video.mp4", request.url.toString())
                        respond(
                            content = ByteReadChannel(payload),
                            status = HttpStatusCode.OK,
                            headers =
                                headersOf(
                                    HttpHeaders.ContentLength,
                                    payload.size.toString(),
                                ),
                        )
                    },
                )

            val destFile = File(tempDir, "video.mp4").absolutePath.toPath()
            val tempFile = File(tempDir, "video.mp4.tmp").absolutePath.toPath()
            val engine = DownloadHttpEngine(client, downloadDao, testDispatchers)

            val progressEvents = mutableListOf<Float>()
            engine.downloadHttp(
                downloadUrl = "https://example.com/video.mp4",
                headers = emptyMap(),
                destFile = destFile,
                tempFile = tempFile,
                animeId = 101,
                episodeNumber = 1,
                onProgressUpdate = { progress, _, _ -> progressEvents.add(progress) },
            )

            assertTrue(FileSystem.SYSTEM.exists(destFile))
            assertFalse(FileSystem.SYSTEM.exists(tempFile))
            val writtenBytes = FileSystem.SYSTEM.read(destFile) { readByteArray() }
            assertArrayEquals(payload, writtenBytes)

            val entity = downloadDao.getDownload("101", 1)
            assertNotNull(entity)
            assertEquals(DownloadStatus.COMPLETED.name, entity?.status)
            assertEquals(1.0f, entity?.progress ?: 0f, 0.001f)
            assertEquals(payload.size.toLong(), entity?.downloadedBytes)
        }

    @Test
    fun downloadHttp_rangeResume_appendsAndCompletes() =
        runTest {
            insertInitialDownload("202", 2)
            val fullPayload = ByteArray(256 * 1024) { (it % 251).toByte() }
            val alreadyDownloadedSize = 100 * 1024
            val firstChunk = fullPayload.copyOfRange(0, alreadyDownloadedSize)
            val secondChunk = fullPayload.copyOfRange(alreadyDownloadedSize, fullPayload.size)

            val destFile = File(tempDir, "resume_video.mp4").absolutePath.toPath()
            val tempFile = File(tempDir, "resume_video.mp4.tmp").absolutePath.toPath()

            FileSystem.SYSTEM.write(tempFile) {
                write(firstChunk)
            }
            assertEquals(alreadyDownloadedSize.toLong(), FileSystem.SYSTEM.metadataOrNull(tempFile)?.size)

            val client =
                HttpClient(
                    MockEngine { request ->
                        val rangeHeader = request.headers["Range"]
                        assertEquals("bytes=$alreadyDownloadedSize-", rangeHeader)
                        respond(
                            content = ByteReadChannel(secondChunk),
                            status = HttpStatusCode.PartialContent,
                            headers =
                                headersOf(
                                    HttpHeaders.ContentLength,
                                    secondChunk.size.toString(),
                                ),
                        )
                    },
                )

            val engine = DownloadHttpEngine(client, downloadDao, testDispatchers)
            engine.downloadHttp(
                downloadUrl = "https://example.com/stream.mp4",
                headers = emptyMap(),
                destFile = destFile,
                tempFile = tempFile,
                animeId = 202,
                episodeNumber = 2,
            )

            assertTrue(FileSystem.SYSTEM.exists(destFile))
            assertFalse(FileSystem.SYSTEM.exists(tempFile))
            val writtenBytes = FileSystem.SYSTEM.read(destFile) { readByteArray() }
            assertArrayEquals(fullPayload, writtenBytes)

            val entity = downloadDao.getDownload("202", 2)
            assertNotNull(entity)
            assertEquals(DownloadStatus.COMPLETED.name, entity?.status)
            assertEquals(fullPayload.size.toLong(), entity?.downloadedBytes)
        }

    @Test
    fun downloadHttp_rangeNotSupported_overwritesExistingTempAndCompletes() =
        runTest {
            insertInitialDownload("303", 3)
            val fullPayload = ByteArray(128 * 1024) { (it % 100).toByte() }
            val staleBytes = ByteArray(30 * 1024) { 9 }

            val destFile = File(tempDir, "overwrite_video.mp4").absolutePath.toPath()
            val tempFile = File(tempDir, "overwrite_video.mp4.tmp").absolutePath.toPath()

            FileSystem.SYSTEM.write(tempFile) {
                write(staleBytes)
            }

            val client =
                HttpClient(
                    MockEngine {
                        // Server ignores Range header and returns 200 OK with full payload
                        respond(
                            content = ByteReadChannel(fullPayload),
                            status = HttpStatusCode.OK,
                            headers =
                                headersOf(
                                    HttpHeaders.ContentLength,
                                    fullPayload.size.toString(),
                                ),
                        )
                    },
                )

            val engine = DownloadHttpEngine(client, downloadDao, testDispatchers)
            engine.downloadHttp(
                downloadUrl = "https://example.com/no-range.mp4",
                headers = emptyMap(),
                destFile = destFile,
                tempFile = tempFile,
                animeId = 303,
                episodeNumber = 3,
            )

            assertTrue(FileSystem.SYSTEM.exists(destFile))
            assertFalse(FileSystem.SYSTEM.exists(tempFile))
            val writtenBytes = FileSystem.SYSTEM.read(destFile) { readByteArray() }
            assertArrayEquals(fullPayload, writtenBytes)

            val entity = downloadDao.getDownload("303", 3)
            assertEquals(DownloadStatus.COMPLETED.name, entity?.status)
            assertEquals(fullPayload.size.toLong(), entity?.downloadedBytes)
        }

    @Test
    fun downloadHttp_http404NotFound_throwsExceptionAndLeavesFilesUnmodified() =
        runTest {
            insertInitialDownload("404", 4)
            val destFile = File(tempDir, "notfound_video.mp4").absolutePath.toPath()
            val tempFile = File(tempDir, "notfound_video.mp4.tmp").absolutePath.toPath()

            val client =
                HttpClient(
                    MockEngine {
                        respond(
                            content = ByteReadChannel("<html>404 Not Found</html>"),
                            status = HttpStatusCode.NotFound,
                        )
                    },
                )

            val engine = DownloadHttpEngine(client, downloadDao, testDispatchers)
            val result =
                runCatching {
                    engine.downloadHttp(
                        downloadUrl = "https://example.com/missing.mp4",
                        headers = emptyMap(),
                        destFile = destFile,
                        tempFile = tempFile,
                        animeId = 404,
                        episodeNumber = 4,
                    )
                }.let { }

            assertTrue(result.isFailure)
            assertFalse(FileSystem.SYSTEM.exists(destFile))
            val entity = downloadDao.getDownload("404", 4)
            assertEquals(DownloadStatus.PENDING.name, entity?.status)
        }

    @Test
    fun downloadHttp_partialContent_mismatchedRangeStart_throwsExceptionAndLeavesTempIntact() =
        runTest {
            insertInitialDownload("505", 5)
            val destFile = File(tempDir, "mismatch_video.mp4").absolutePath.toPath()
            val tempFile = File(tempDir, "mismatch_video.mp4.tmp").absolutePath.toPath()
            val initialBytes = ByteArray(50 * 1024) { 1 }

            FileSystem.SYSTEM.write(tempFile) {
                write(initialBytes)
            }

            val client =
                HttpClient(
                    MockEngine {
                        // Responds 206 but with wrong start offset (e.g. 100 instead of 51200)
                        respond(
                            content = ByteReadChannel(ByteArray(1024)),
                            status = HttpStatusCode.PartialContent,
                            headers =
                                headersOf(
                                    HttpHeaders.ContentRange,
                                    "bytes 100-1123/100000",
                                ),
                        )
                    },
                )

            val engine = DownloadHttpEngine(client, downloadDao, testDispatchers)
            val result =
                runCatching {
                    engine.downloadHttp(
                        downloadUrl = "https://example.com/mismatch.mp4",
                        headers = emptyMap(),
                        destFile = destFile,
                        tempFile = tempFile,
                        animeId = 505,
                        episodeNumber = 5,
                    )
                }.let { }

            assertTrue(result.isFailure)
            assertFalse(FileSystem.SYSTEM.exists(destFile))
            assertTrue(FileSystem.SYSTEM.exists(tempFile))
            assertEquals(initialBytes.size.toLong(), FileSystem.SYSTEM.metadataOrNull(tempFile)?.size)
        }

    @Test
    fun downloadHttp_partialContent_zeroRangeStart_overwritesFromZero() =
        runTest {
            insertInitialDownload("606", 6)
            val destFile = File(tempDir, "zero_range_video.mp4").absolutePath.toPath()
            val tempFile = File(tempDir, "zero_range_video.mp4.tmp").absolutePath.toPath()
            val initialBytes = ByteArray(50 * 1024) { 1 }
            val fullPayload = ByteArray(100 * 1024) { 7 }

            FileSystem.SYSTEM.write(tempFile) {
                write(initialBytes)
            }

            val client =
                HttpClient(
                    MockEngine {
                        // Responds 206 but delivered full content starting from offset 0
                        respond(
                            content = ByteReadChannel(fullPayload),
                            status = HttpStatusCode.PartialContent,
                            headers =
                                headersOf(
                                    HttpHeaders.ContentRange to listOf("bytes 0-102399/102400"),
                                    HttpHeaders.ContentLength to listOf(fullPayload.size.toString()),
                                ),
                        )
                    },
                )

            val engine = DownloadHttpEngine(client, downloadDao, testDispatchers)
            engine.downloadHttp(
                downloadUrl = "https://example.com/zero-start.mp4",
                headers = emptyMap(),
                destFile = destFile,
                tempFile = tempFile,
                animeId = 606,
                episodeNumber = 6,
            )

            assertTrue(FileSystem.SYSTEM.exists(destFile))
            assertFalse(FileSystem.SYSTEM.exists(tempFile))
            val writtenBytes = FileSystem.SYSTEM.read(destFile) { readByteArray() }
            assertArrayEquals(fullPayload, writtenBytes)
            val entity = downloadDao.getDownload("606", 6)
            assertEquals(DownloadStatus.COMPLETED.name, entity?.status)
            assertEquals(fullPayload.size.toLong(), entity?.downloadedBytes)
        }
}
