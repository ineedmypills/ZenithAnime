package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.dao.ZenithDownloadDao
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.DownloadStatus
import com.pilldev.zenith.domain.repository.AppDispatchers
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.cancel
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject
import okio.FileSystem
import okio.Path
import okio.buffer

private const val BUFFER_SIZE = 64 * 1024
private val CONTENT_RANGE_REGEX = Regex("""^bytes\s+(\d+)-(\d+)/(\d+|\*)$""", RegexOption.IGNORE_CASE)

@AppScope
class DownloadHttpEngine
    @Inject
    constructor(
        private val client: HttpClient,
        private val dao: ZenithDownloadDao,
        private val appDispatchers: AppDispatchers,
    ) {
        suspend fun downloadHttp(
            downloadUrl: String,
            headers: Map<String, String>,
            destFile: Path,
            tempFile: Path,
            animeId: Int,
            episodeNumber: Int,
            onProgressUpdate: ((progress: Float, speed: Long, eta: Long) -> Unit)? = null,
        ) {
            val alreadyDownloaded = FileSystem.SYSTEM.metadataOrNull(tempFile)?.size ?: 0L

            val statement =
                client.get(downloadUrl) {
                    headers.forEach { (k, v) -> header(k, v) }
                    if (alreadyDownloaded > 0) header("Range", "bytes=$alreadyDownloaded-")
                }

            val channel: ByteReadChannel = statement.bodyAsChannel()
            if (statement.status.value !in 200..299) {
                channel.cancel()
                throw IllegalStateException("HTTP download failed with status ${statement.status.value}: ${statement.status.description}")
            }

            val isPartial = statement.status == HttpStatusCode.PartialContent
            val appendMode: Boolean
            var resolvedTotalBytes: Long? = null
            if (isPartial && alreadyDownloaded > 0) {
                val contentRange = statement.headers[HttpHeaders.ContentRange]
                val rangeMatch = contentRange?.let { CONTENT_RANGE_REGEX.find(it) }
                val rangeStart = rangeMatch?.groupValues?.getOrNull(1)?.toLongOrNull()
                val totalLength = rangeMatch?.groupValues?.getOrNull(3)?.toLongOrNull()
                if (totalLength != null && totalLength > 0L) {
                    resolvedTotalBytes = totalLength
                }
                if (rangeStart == null || rangeStart == alreadyDownloaded) {
                    appendMode = true
                } else if (rangeStart == 0L) {
                    appendMode = false
                } else {
                    channel.cancel()
                    throw IllegalStateException("Server returned mismatched Content-Range start ($rangeStart != $alreadyDownloaded)")
                }
            } else {
                appendMode = false
            }

            val responseLength = statement.headers[HttpHeaders.ContentLength]?.toLongOrNull() ?: 0L
            val totalBytes = resolvedTotalBytes ?: if (appendMode) alreadyDownloaded + responseLength else responseLength
            var downloaded = if (appendMode) alreadyDownloaded else 0L

            withContext(appDispatchers.io) {
                var lastDbWriteTime = 0L
                var lastDownloadedBytes = downloaded
                var lastProgress = 0f

                try {
                    val rawSink = if (appendMode) FileSystem.SYSTEM.appendingSink(tempFile) else FileSystem.SYSTEM.sink(tempFile)
                    rawSink.buffer().use { output ->
                        val transferBuffer = ByteArray(BUFFER_SIZE)
                        while (!channel.isClosedForRead) {
                            val bytesRead = channel.readAvailable(transferBuffer, 0, transferBuffer.size)
                            if (bytesRead <= 0) break
                            output.write(transferBuffer, 0, bytesRead)
                            downloaded += bytesRead

                            val now = kotlin.time.Clock.System
                                .now()
                                .toEpochMilliseconds()
                            val timeDelta = now - lastDbWriteTime
                            val progress = if (totalBytes > 0) downloaded.toFloat() / totalBytes else 0f

                            if (timeDelta >= 500L || (progress - lastProgress >= 0.02f)) {
                                val bytesDelta = downloaded - lastDownloadedBytes
                                val speed = if (timeDelta > 0) (bytesDelta * 1000L) / timeDelta else 0L
                                val remainingBytes = if (totalBytes > downloaded) totalBytes - downloaded else 0L
                                val eta = if (speed > 0) remainingBytes / speed else 0L

                                dao.updateDownloadProgress(
                                    mediaId = animeId.toString(),
                                    episodeNumber = episodeNumber,
                                    status = DownloadStatus.DOWNLOADING.name,
                                    progress = progress,
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes,
                                    speedBytesPerSecond = speed,
                                    etaSeconds = eta,
                                )
                                onProgressUpdate?.invoke(progress, speed, eta)
                                lastDbWriteTime = now
                                lastDownloadedBytes = downloaded
                                lastProgress = progress
                            }
                        }
                    }
                } catch (e: Throwable) {
                    channel.cancel(e)
                    throw e
                }

                FileSystem.SYSTEM.delete(destFile, mustExist = false)
                FileSystem.SYSTEM.atomicMove(tempFile, destFile)

                dao.updateDownloadProgress(
                    mediaId = animeId.toString(),
                    episodeNumber = episodeNumber,
                    status = DownloadStatus.COMPLETED.name,
                    progress = 1.0f,
                    downloadedBytes = downloaded,
                    totalBytes = downloaded,
                )
                dao.updateDownloadStatus(
                    mediaId = animeId.toString(),
                    episodeNumber = episodeNumber,
                    status = DownloadStatus.COMPLETED.name,
                    localPath = destFile.toString(),
                    errorMessage = null,
                )
            }
        }
    }
