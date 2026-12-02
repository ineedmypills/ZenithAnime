package com.pilldev.zenith.data.torrent.proxy

import com.pilldev.zenith.data.torrent.proxy.impl.LocalStreamProxy
import com.pilldev.zenith.domain.repository.AppDispatchers
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.request.head
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toPath
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LocalStreamProxyTest {
    private val appDispatchers =
        object : AppDispatchers {
            override val io = Dispatchers.IO
            override val default = Dispatchers.Default
            override val main = Dispatchers.Main
            override val unconfined = Dispatchers.Unconfined
        }

    private lateinit var proxy: LocalStreamProxy
    private lateinit var client: HttpClient
    private lateinit var tempFile: File
    private val sampleData = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789".repeat(10).encodeToByteArray()

    @BeforeTest
    fun setUp() {
        proxy = LocalStreamProxy(appDispatchers)
        client = HttpClient(OkHttp)
        tempFile = File.createTempFile("test_stream_", ".mp4")
        tempFile.writeBytes(sampleData)
    }

    @AfterTest
    fun tearDown() {
        proxy.stop()
        client.close()
        if (tempFile.exists()) tempFile.delete()
    }

    @Test
    fun testStartProxyReturnsValidLoopbackUrl() {
        val path = tempFile.absolutePath.toPath()
        val url =
            proxy.start(
                file = path,
                isRangeDownloaded = { _, _ -> true },
                onRangeRequested = { _, _ -> },
            )

        assertTrue(url.startsWith("http://127.0.0.1:"), "Expected loopback URL, was: $url")
        assertTrue(url.endsWith(tempFile.name), "Expected URL to end with filename: $url")
    }

    @Test
    fun testFullContentDelivery() =
        runBlocking {
            val path = tempFile.absolutePath.toPath()
            val url =
                proxy.start(
                    file = path,
                    isRangeDownloaded = { _, _ -> true },
                    onRangeRequested = { _, _ -> },
                )

            val response = client.get(url)
            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals(sampleData.size.toLong(), response.headers[HttpHeaders.ContentLength]?.toLong())
            assertEquals("video/mp4", response.headers[HttpHeaders.ContentType])
            assertTrue(response.bodyAsBytes().contentEquals(sampleData))
        }

    @Test
    fun testPartialContentRangeRequest() =
        runBlocking {
            val path = tempFile.absolutePath.toPath()
            val requestedRangeStart = 10L
            val requestedRangeEnd = 45L
            val requestedLength = requestedRangeEnd - requestedRangeStart + 1

            val requestedOffset = AtomicReference<Long>()
            val requestedLen = AtomicReference<Long>()

            val url =
                proxy.start(
                    file = path,
                    isRangeDownloaded = { _, _ -> true },
                    onRangeRequested = { offset, len ->
                        requestedOffset.set(offset)
                        requestedLen.set(len)
                    },
                )

            val response =
                client.get(url) {
                    header("Range", "bytes=$requestedRangeStart-$requestedRangeEnd")
                }

            assertEquals(HttpStatusCode.PartialContent, response.status)
            assertEquals(
                "bytes $requestedRangeStart-$requestedRangeEnd/${sampleData.size}",
                response.headers[HttpHeaders.ContentRange],
            )
            assertEquals(requestedLength, response.headers[HttpHeaders.ContentLength]?.toLong())

            val expectedSlice = sampleData.copyOfRange(requestedRangeStart.toInt(), (requestedRangeEnd + 1).toInt())
            assertTrue(response.bodyAsBytes().contentEquals(expectedSlice))

            assertEquals(requestedRangeStart, requestedOffset.get())
            assertEquals(requestedLength, requestedLen.get())
        }

    @Test
    fun testDelayedRangeDownloadPolling() =
        runBlocking {
            val path = tempFile.absolutePath.toPath()
            val isDownloaded = AtomicBoolean(false)

            val url =
                proxy.start(
                    file = path,
                    isRangeDownloaded = { _, _ -> isDownloaded.get() },
                    onRangeRequested = { _, _ -> },
                )

            // Make the range available after 200 milliseconds
            CoroutineScope(Dispatchers.IO).launch {
                delay(200)
                isDownloaded.set(true)
            }

            val response =
                client.get(url) {
                    header("Range", "bytes=0-19")
                }

            assertEquals(HttpStatusCode.PartialContent, response.status)
            val expectedSlice = sampleData.copyOfRange(0, 20)
            assertTrue(response.bodyAsBytes().contentEquals(expectedSlice))
        }

    @Test
    fun testMultipleStartsCleansUpPreviousSession() =
        runBlocking {
            val path = tempFile.absolutePath.toPath()
            val url1 =
                proxy.start(
                    file = path,
                    isRangeDownloaded = { _, _ -> true },
                    onRangeRequested = { _, _ -> },
                )

            val resp1 = client.get(url1)
            assertEquals(HttpStatusCode.OK, resp1.status)

            // Second start replaces the first
            val url2 =
                proxy.start(
                    file = path,
                    isRangeDownloaded = { _, _ -> true },
                    onRangeRequested = { _, _ -> },
                )

            val resp2 = client.get(url2)
            assertEquals(HttpStatusCode.OK, resp2.status)

            // url1 should now fail to respond or be refused
            val oldSessionFailed =
                try {
                    client.get(url1)
                    false
                } catch (_: Exception) {
                    true
                }
            assertTrue(oldSessionFailed, "Old proxy server should be stopped and reject connections")
        }

    @Test
    fun testStopProxyClosesServer() =
        runBlocking {
            val path = tempFile.absolutePath.toPath()
            val url =
                proxy.start(
                    file = path,
                    isRangeDownloaded = { _, _ -> true },
                    onRangeRequested = { _, _ -> },
                )

            val resp = client.get(url)
            assertEquals(HttpStatusCode.OK, resp.status)

            proxy.stop()

            val stopped =
                try {
                    client.get(url)
                    false
                } catch (_: Exception) {
                    true
                }
            assertTrue(stopped, "Proxy server should be completely closed after stop()")
        }

    @Test
    fun testHeadRequestPreservesHeadersWithoutBody() =
        runBlocking {
            val path = tempFile.absolutePath.toPath()
            val url =
                proxy.start(
                    file = path,
                    isRangeDownloaded = { _, _ -> true },
                    onRangeRequested = { _, _ -> },
                )

            val headClient = HttpClient(OkHttp)
            try {
                val resp = headClient.head(url)
                assertEquals(HttpStatusCode.OK, resp.status)
                assertEquals(sampleData.size.toLong(), resp.headers[HttpHeaders.ContentLength]?.toLong())
                assertEquals("bytes", resp.headers[HttpHeaders.AcceptRanges])
                assertEquals(0, resp.bodyAsBytes().size)
            } finally {
                headClient.close()
            }
        }

    @Test
    fun testFileNotFoundReturns404() =
        runBlocking {
            val fastProxy = LocalStreamProxy(appDispatchers, allocationRetries = 2, allocationDelayMs = 10)
            try {
                val nonExistentPath = "/tmp/non_existent_zenith_test_${System.currentTimeMillis()}.mp4".toPath()
                val url =
                    fastProxy.start(
                        file = nonExistentPath,
                        isRangeDownloaded = { _, _ -> true },
                        onRangeRequested = { _, _ -> },
                    )

                val resp = client.get(url)
                assertEquals(HttpStatusCode.NotFound, resp.status)
            } finally {
                fastProxy.stop()
            }
        }

    @Test
    fun testUnicodeFilenameStreamingAndHeaders() =
        runBlocking {
            val unicodeFile = File(tempFile.parentFile, "Атака_Титанов_[1080p]_Сезон_1.mp4")
            try {
                unicodeFile.writeBytes(sampleData)
                val url =
                    proxy.start(
                        file = unicodeFile.absolutePath.toPath(),
                        isRangeDownloaded = { _, _ -> true },
                        onRangeRequested = { _, _ -> },
                    )

                val response = client.get(url)
                assertEquals(HttpStatusCode.OK, response.status)
                assertTrue(response.bodyAsBytes().contentEquals(sampleData))
            } finally {
                if (unicodeFile.exists()) unicodeFile.delete()
            }
        }
}
