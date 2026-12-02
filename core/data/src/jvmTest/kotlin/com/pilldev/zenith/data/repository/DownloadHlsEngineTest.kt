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
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class DownloadHlsEngineTest {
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
        tempDir = Files.createTempDirectory("zenith_download_hls_test").toFile()
    }

    @After
    fun teardown() {
        database.close()
        tempDir.deleteRecursively()
    }

    private suspend fun insertInitialDownload(
        mediaId: String,
        episodeNumber: Int,
    ) {
        downloadDao.insertDownload(
            DownloadEntity(
                mediaId = mediaId,
                episodeNumber = episodeNumber,
                animeName = "Test Anime",
                russianName = "Тест",
                voiceoverName = "Original",
                sourceType = "HLS",
                videoUrl = "https://example.com/master.m3u8",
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
    fun downloadHls_masterPlaylist_selectsHighestVariantAndDownloadsSegments() =
        runTest {
            val masterM3u8 =
                """
                #EXTM3U
                #EXT-X-STREAM-INF:BANDWIDTH=1000000,RESOLUTION=640x360
                360p.m3u8
                #EXT-X-STREAM-INF:BANDWIDTH=5000000,RESOLUTION=1920x1080
                1080p.m3u8
                """.trimIndent()

            val mediaM3u8 =
                """
                #EXTM3U
                #EXT-X-TARGETDURATION:10
                #EXT-X-MEDIA-SEQUENCE:1
                #EXTINF:10.0,
                seg_0.ts
                #EXTINF:10.0,
                seg_1.ts
                #EXT-X-ENDLIST
                """.trimIndent()

            val seg0Bytes = ByteArray(188) { if (it == 0) 0x47.toByte() else 0x01.toByte() }
            val seg1Bytes = ByteArray(188) { if (it == 0) 0x47.toByte() else 0x02.toByte() }

            val requestedUrls = mutableListOf<String>()

            val mockEngine =
                MockEngine { request ->
                    requestedUrls.add(request.url.toString())
                    when (request.url.encodedPath) {
                        "/master.m3u8" ->
                            respond(
                                content = masterM3u8,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "application/vnd.apple.mpegurl"),
                            )
                        "/1080p.m3u8" ->
                            respond(
                                content = mediaM3u8,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "application/vnd.apple.mpegurl"),
                            )
                        "/seg_0.ts" ->
                            respond(
                                content = seg0Bytes,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "video/mp2t"),
                            )
                        "/seg_1.ts" ->
                            respond(
                                content = seg1Bytes,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "video/mp2t"),
                            )
                        else -> respondError(HttpStatusCode.NotFound)
                    }
                }

            val client = HttpClient(mockEngine)
            val engine = DownloadHlsEngine(client, downloadDao, testDispatchers)
            insertInitialDownload("100", 1)

            val episodeDir = tempDir.absolutePath.toPath()
            val destFile = episodeDir / "playlist.m3u8"
            val tempFile = episodeDir / "playlist.m3u8.tmp"

            engine.downloadHls(
                downloadUrl = "https://example.com/master.m3u8",
                headers = emptyMap(),
                episodeDir = episodeDir,
                destFile = destFile,
                tempFile = tempFile,
                animeId = 100,
                episodeNumber = 1,
            )

            assertTrue(FileSystem.SYSTEM.exists(destFile))
            assertFalse(FileSystem.SYSTEM.exists(tempFile))

            val downloadedPlaylist = FileSystem.SYSTEM.read(destFile) { readUtf8() }
            assertTrue(downloadedPlaylist.contains("seg_0.ts"))
            assertTrue(downloadedPlaylist.contains("seg_1.ts"))
            assertTrue(downloadedPlaylist.contains("#EXT-X-ENDLIST"))

            assertTrue(FileSystem.SYSTEM.exists(episodeDir / "seg_0.ts"))
            assertTrue(FileSystem.SYSTEM.exists(episodeDir / "seg_1.ts"))

            val entity = downloadDao.getDownload("100", 1)
            assertEquals(DownloadStatus.COMPLETED.name, entity?.status)
            assertEquals(1.0f, entity?.progress ?: 0f, 0.001f)
            assertEquals(destFile.toString(), entity?.localPath)
        }

    @Test
    fun downloadHls_byteRangeSegments_sendsHttpRangeHeadersAndSlicesCorrectly() =
        runTest {
            val mediaM3u8 =
                """
                #EXTM3U
                #EXT-X-VERSION:4
                #EXT-X-TARGETDURATION:10
                #EXT-X-BYTERANGE:100@0
                #EXTINF:10.0,
                full_video.ts
                #EXT-X-BYTERANGE:100
                #EXTINF:10.0,
                full_video.ts
                #EXT-X-ENDLIST
                """.trimIndent()

            val rangeHeaders = mutableListOf<String>()

            val mockEngine =
                MockEngine { request ->
                    val range = request.headers[HttpHeaders.Range]
                    if (range != null) rangeHeaders.add(range)
                    when (request.url.encodedPath) {
                        "/stream.m3u8" ->
                            respond(
                                content = mediaM3u8,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "application/vnd.apple.mpegurl"),
                            )
                        "/full_video.ts" -> {
                            val chunk = ByteArray(100) { 0x47.toByte() }
                            respond(
                                content = chunk,
                                status = HttpStatusCode.PartialContent,
                                headers = headersOf(HttpHeaders.ContentType, "video/mp2t"),
                            )
                        }
                        else -> respondError(HttpStatusCode.NotFound)
                    }
                }

            val client = HttpClient(mockEngine)
            val engine = DownloadHlsEngine(client, downloadDao, testDispatchers)
            insertInitialDownload("200", 1)

            val episodeDir = tempDir.absolutePath.toPath()
            val destFile = episodeDir / "playlist.m3u8"
            val tempFile = episodeDir / "playlist.m3u8.tmp"

            engine.downloadHls(
                downloadUrl = "https://example.com/stream.m3u8",
                headers = emptyMap(),
                episodeDir = episodeDir,
                destFile = destFile,
                tempFile = tempFile,
                animeId = 200,
                episodeNumber = 1,
            )

            assertEquals(2, rangeHeaders.size)
            assertEquals("bytes=0-99", rangeHeaders[0])
            assertEquals("bytes=100-199", rangeHeaders[1])

            val downloadedPlaylist = FileSystem.SYSTEM.read(destFile) { readUtf8() }
            // In the local playlist, byte-range tags must be omitted because files are sliced standalone
            assertFalse(downloadedPlaylist.contains("#EXT-X-BYTERANGE"))
            assertTrue(downloadedPlaylist.contains("seg_0.ts"))
            assertTrue(downloadedPlaylist.contains("seg_1.ts"))

            assertEquals(100L, FileSystem.SYSTEM.metadataOrNull(episodeDir / "seg_0.ts")?.size)
            assertEquals(100L, FileSystem.SYSTEM.metadataOrNull(episodeDir / "seg_1.ts")?.size)
        }

    @Test
    fun downloadHls_encryptionTags_downloadsKeyAndRewritesLocalPlaylist() =
        runTest {
            val mediaM3u8 =
                """
                #EXTM3U
                #EXT-X-VERSION:3
                #EXT-X-TARGETDURATION:10
                #EXT-X-MEDIA-SEQUENCE:1
                #EXT-X-KEY:METHOD=AES-128,URI="https://example.com/enc.key",IV=0x0123456789abcdef0123456789abcdef
                #EXTINF:10.0,
                seg_0.ts
                #EXT-X-ENDLIST
                """.trimIndent()

            val keyBytes = ByteArray(16) { 0xAA.toByte() }
            // Real AES-128 ciphertext: 256 bytes (multiple of 16) with first byte NOT 0x47
            val segBytes = ByteArray(256) { ((it * 31 + 7) % 256).toByte() }

            val mockEngine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/playlist.m3u8" ->
                            respond(
                                content = mediaM3u8,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "application/vnd.apple.mpegurl"),
                            )
                        "/enc.key" ->
                            respond(
                                content = keyBytes,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "application/octet-stream"),
                            )
                        "/seg_0.ts" ->
                            respond(
                                content = segBytes,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "video/mp2t"),
                            )
                        else -> respondError(HttpStatusCode.NotFound)
                    }
                }

            val client = HttpClient(mockEngine)
            val engine = DownloadHlsEngine(client, downloadDao, testDispatchers)
            insertInitialDownload("300", 1)

            val episodeDir = tempDir.absolutePath.toPath()
            val destFile = episodeDir / "playlist.m3u8"
            val tempFile = episodeDir / "playlist.m3u8.tmp"

            engine.downloadHls(
                downloadUrl = "https://example.com/playlist.m3u8",
                headers = emptyMap(),
                episodeDir = episodeDir,
                destFile = destFile,
                tempFile = tempFile,
                animeId = 300,
                episodeNumber = 1,
            )

            val localKeyFile = episodeDir / "enc_key_0.bin"
            assertTrue(FileSystem.SYSTEM.exists(localKeyFile))
            assertEquals(16L, FileSystem.SYSTEM.metadataOrNull(localKeyFile)?.size)

            val downloadedPlaylist = FileSystem.SYSTEM.read(destFile) { readUtf8() }
            assertTrue(downloadedPlaylist.contains("URI=\"enc_key_0.bin\""))
            assertTrue(downloadedPlaylist.contains("IV=0x0123456789abcdef0123456789abcdef"))
        }

    @Test
    fun downloadHls_resume_skipsValidExistingSegmentsAndRedownloadsCorrupt() =
        runTest {
            val mediaM3u8 =
                """
                #EXTM3U
                #EXT-X-TARGETDURATION:10
                #EXTINF:10.0,
                seg_0.ts
                #EXTINF:10.0,
                seg_1.ts
                #EXT-X-ENDLIST
                """.trimIndent()

            val episodeDir = tempDir.absolutePath.toPath()
            val destFile = episodeDir / "playlist.m3u8"
            val tempFile = episodeDir / "playlist.m3u8.tmp"

            // Pre-create seg_0.ts as valid TS file (sync byte 0x47)
            val seg0File = episodeDir / "seg_0.ts"
            FileSystem.SYSTEM.sink(seg0File).buffer().use { sink ->
                sink.write(ByteArray(188) { if (it == 0) 0x47.toByte() else 0x11.toByte() })
            }

            // Pre-create seg_1.ts as corrupt file (empty/zero byte)
            val seg1File = episodeDir / "seg_1.ts"
            FileSystem.SYSTEM
                .sink(seg1File)
                .buffer()
                .use { }

            val requestedUrls = mutableListOf<String>()

            val mockEngine =
                MockEngine { request ->
                    requestedUrls.add(request.url.encodedPath)
                    when (request.url.encodedPath) {
                        "/index.m3u8" ->
                            respond(
                                content = mediaM3u8,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "application/vnd.apple.mpegurl"),
                            )
                        "/seg_0.ts" ->
                            respond(
                                content = ByteArray(188) { 0x47.toByte() },
                                status = HttpStatusCode.OK,
                            )
                        "/seg_1.ts" ->
                            respond(
                                content = ByteArray(188) { if (it == 0) 0x47.toByte() else 0x22.toByte() },
                                status = HttpStatusCode.OK,
                            )
                        else -> respondError(HttpStatusCode.NotFound)
                    }
                }

            val client = HttpClient(mockEngine)
            val engine = DownloadHlsEngine(client, downloadDao, testDispatchers)
            insertInitialDownload("400", 1)

            engine.downloadHls(
                downloadUrl = "https://example.com/index.m3u8",
                headers = emptyMap(),
                episodeDir = episodeDir,
                destFile = destFile,
                tempFile = tempFile,
                animeId = 400,
                episodeNumber = 1,
            )

            // seg_0 was already valid, so only seg_1 should have been fetched over network
            assertFalse(requestedUrls.contains("/seg_0.ts"))
            assertTrue(requestedUrls.contains("/seg_1.ts"))

            assertEquals(188L, FileSystem.SYSTEM.metadataOrNull(seg0File)?.size)
            assertEquals(188L, FileSystem.SYSTEM.metadataOrNull(seg1File)?.size)

            val entity = downloadDao.getDownload("400", 1)
            assertEquals(DownloadStatus.COMPLETED.name, entity?.status)
        }

    @Test
    fun downloadHls_manifest404_throwsExceptionAndDoesNotMarkCompleted() =
        runTest {
            val mockEngine =
                MockEngine { _ ->
                    respondError(HttpStatusCode.NotFound)
                }

            val client = HttpClient(mockEngine)
            val engine = DownloadHlsEngine(client, downloadDao, testDispatchers)
            insertInitialDownload("500", 1)

            val episodeDir = tempDir.absolutePath.toPath()
            var caught = false
            try {
                engine.downloadHls(
                    downloadUrl = "https://example.com/missing.m3u8",
                    headers = emptyMap(),
                    episodeDir = episodeDir,
                    destFile = episodeDir / "playlist.m3u8",
                    tempFile = episodeDir / "playlist.m3u8.tmp",
                    animeId = 500,
                    episodeNumber = 1,
                )
            } catch (_: Exception) {
                caught = true
            }

            assertTrue(caught)
            val entity = downloadDao.getDownload("500", 1)
            assertEquals(DownloadStatus.PENDING.name, entity?.status)
        }

    @Test
    fun downloadHls_byteRangeWithHttp200Ok_slicesRequestedSubRange() =
        runTest {
            val mediaM3u8 =
                """
                #EXTM3U
                #EXT-X-VERSION:4
                #EXT-X-TARGETDURATION:10
                #EXT-X-BYTERANGE:188@10
                #EXTINF:10.0,
                full.ts
                #EXT-X-ENDLIST
                """.trimIndent()

            // Full file is 300 bytes; offset 10..197 is a TS packet (first byte 0x47)
            val fullFile = ByteArray(300) { idx ->
                if (idx == 10) 0x47.toByte() else 0x11.toByte()
            }

            val mockEngine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/stream.m3u8" ->
                            respond(
                                content = mediaM3u8,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "application/vnd.apple.mpegurl"),
                            )
                        "/full.ts" ->
                            // Server ignores Range header and returns 200 OK with full file
                            respond(
                                content = fullFile,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "video/mp2t"),
                            )
                        else -> respondError(HttpStatusCode.NotFound)
                    }
                }

            val client = HttpClient(mockEngine)
            val engine = DownloadHlsEngine(client, downloadDao, testDispatchers)
            insertInitialDownload("600", 1)

            val episodeDir = tempDir.absolutePath.toPath()
            val destFile = episodeDir / "playlist.m3u8"
            val tempFile = episodeDir / "playlist.m3u8.tmp"

            engine.downloadHls(
                downloadUrl = "https://example.com/stream.m3u8",
                headers = emptyMap(),
                episodeDir = episodeDir,
                destFile = destFile,
                tempFile = tempFile,
                animeId = 600,
                episodeNumber = 1,
            )

            val segFile = episodeDir / "seg_0.ts"
            assertTrue(FileSystem.SYSTEM.exists(segFile))
            assertEquals(188L, FileSystem.SYSTEM.metadataOrNull(segFile)?.size)

            val entity = downloadDao.getDownload("600", 1)
            assertEquals(DownloadStatus.COMPLETED.name, entity?.status)
        }

    @Test
    fun downloadHls_id3TaggedSegment_passesValidation() =
        runTest {
            val mediaM3u8 =
                """
                #EXTM3U
                #EXT-X-TARGETDURATION:10
                #EXTINF:10.0,
                seg_id3.ts
                #EXT-X-ENDLIST
                """.trimIndent()

            // Segment prepended with ID3 tag (starts with 'I', 'D', '3')
            val id3Segment = ByteArray(200) { idx ->
                when (idx) {
                    0 -> 'I'.code.toByte()
                    1 -> 'D'.code.toByte()
                    2 -> '3'.code.toByte()
                    else -> 0x00.toByte()
                }
            }

            val mockEngine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/stream.m3u8" ->
                            respond(
                                content = mediaM3u8,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "application/vnd.apple.mpegurl"),
                            )
                        "/seg_id3.ts" ->
                            respond(
                                content = id3Segment,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "video/mp2t"),
                            )
                        else -> respondError(HttpStatusCode.NotFound)
                    }
                }

            val client = HttpClient(mockEngine)
            val engine = DownloadHlsEngine(client, downloadDao, testDispatchers)
            insertInitialDownload("700", 1)

            val episodeDir = tempDir.absolutePath.toPath()
            val destFile = episodeDir / "playlist.m3u8"
            val tempFile = episodeDir / "playlist.m3u8.tmp"

            engine.downloadHls(
                downloadUrl = "https://example.com/stream.m3u8",
                headers = emptyMap(),
                episodeDir = episodeDir,
                destFile = destFile,
                tempFile = tempFile,
                animeId = 700,
                episodeNumber = 1,
            )

            assertTrue(FileSystem.SYSTEM.exists(episodeDir / "seg_0.ts"))
            val entity = downloadDao.getDownload("700", 1)
            assertEquals(DownloadStatus.COMPLETED.name, entity?.status)
        }

    @Test
    fun downloadHls_emptySegments_throwsException() =
        runTest {
            val mediaM3u8 =
                """
                #EXTM3U
                #EXT-X-TARGETDURATION:10
                #EXT-X-ENDLIST
                """.trimIndent()

            val mockEngine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/empty.m3u8" ->
                            respond(
                                content = mediaM3u8,
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "application/vnd.apple.mpegurl"),
                            )
                        else -> respondError(HttpStatusCode.NotFound)
                    }
                }

            val client = HttpClient(mockEngine)
            val engine = DownloadHlsEngine(client, downloadDao, testDispatchers)
            insertInitialDownload("800", 1)

            val episodeDir = tempDir.absolutePath.toPath()
            var caught = false
            try {
                engine.downloadHls(
                    downloadUrl = "https://example.com/empty.m3u8",
                    headers = emptyMap(),
                    episodeDir = episodeDir,
                    destFile = episodeDir / "playlist.m3u8",
                    tempFile = episodeDir / "playlist.m3u8.tmp",
                    animeId = 800,
                    episodeNumber = 1,
                )
            } catch (_: Exception) {
                caught = true
            }

            assertTrue(caught)
            val entity = downloadDao.getDownload("800", 1)
            assertEquals(DownloadStatus.PENDING.name, entity?.status)
        }
}
