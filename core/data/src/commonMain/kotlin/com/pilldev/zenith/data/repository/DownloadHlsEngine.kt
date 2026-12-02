package com.pilldev.zenith.data.repository

import arrow.resilience.retry
import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.local.dao.ZenithDownloadDao
import com.pilldev.zenith.data.network.ProviderResilienceSchedule
import com.pilldev.zenith.data.repository.hls.HlsByteRange
import com.pilldev.zenith.data.repository.hls.HlsMasterPlaylist
import com.pilldev.zenith.data.repository.hls.HlsMediaPlaylist
import com.pilldev.zenith.data.repository.hls.HlsPlaylistParser
import com.pilldev.zenith.data.repository.hls.HlsPlaylistWriter
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.DownloadStatus
import com.pilldev.zenith.domain.repository.AppDispatchers
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject
import okio.FileSystem
import okio.Path
import okio.buffer
import kotlin.time.Duration.Companion.milliseconds

@AppScope
class DownloadHlsEngine
    @Inject
    constructor(
        private val client: HttpClient,
        private val dao: ZenithDownloadDao,
        private val appDispatchers: AppDispatchers,
    ) {
        private val logger = Logger.withTag("DownloadHlsEngine")
        private val downloadSchedule =
            ProviderResilienceSchedule.create(
                maxRetries = 3,
                baseDelay = 500.milliseconds,
                maxDelay = 4000.milliseconds,
                jitter = true,
            )

        suspend fun downloadHls(
            downloadUrl: String,
            headers: Map<String, String>,
            episodeDir: Path,
            destFile: Path,
            tempFile: Path,
            animeId: Int,
            episodeNumber: Int,
            onProgressUpdate: ((progress: Float, speed: Long, eta: Long) -> Unit)? = null,
        ) = withContext(appDispatchers.io) {
            if (!FileSystem.SYSTEM.exists(episodeDir)) {
                FileSystem.SYSTEM.createDirectories(episodeDir)
            }

            val initialResp = downloadSchedule.retry {
                client.get(downloadUrl) {
                    headers.forEach { (k, v) -> header(k, v) }
                    header("Accept", "*/*")
                }
            }
            if (initialResp.status.value !in 200..299) {
                error("Failed to fetch initial playlist: HTTP ${initialResp.status} from $downloadUrl")
            }
            val initialManifestText = initialResp.bodyAsText()

            val parsedInitial = HlsPlaylistParser.parse(initialManifestText, downloadUrl)
            val mediaPlaylist: HlsMediaPlaylist

            when (parsedInitial) {
                is HlsMasterPlaylist -> {
                    val bestVariant = HlsPlaylistParser.selectBestVariant(parsedInitial)
                        ?: error("No playable variants found in master playlist: $downloadUrl")
                    val variantResp = downloadSchedule.retry {
                        client.get(bestVariant.uri) {
                            headers.forEach { (k, v) -> header(k, v) }
                            header("Accept", "*/*")
                        }
                    }
                    if (variantResp.status.value !in 200..299) {
                        error("Failed to fetch media playlist: HTTP ${variantResp.status} from ${bestVariant.uri}")
                    }
                    val mediaManifestText = variantResp.bodyAsText()
                    val parsedMedia = HlsPlaylistParser.parse(mediaManifestText, bestVariant.uri)
                    mediaPlaylist = parsedMedia as? HlsMediaPlaylist
                        ?: error("Target variant is not a valid media playlist: ${bestVariant.uri}")
                }
                is HlsMediaPlaylist -> {
                    mediaPlaylist = parsedInitial
                }
            }

            require(mediaPlaylist.segments.isNotEmpty()) {
                "HLS media playlist contains no segments: $downloadUrl"
            }

            // 1. Download unique encryption keys (#EXT-X-KEY)
            val keyFileMap = mutableMapOf<String, String>()
            var keyIndex = 0
            for (key in mediaPlaylist.keys) {
                val keyUri = key.uri ?: continue
                if (!keyFileMap.containsKey(keyUri)) {
                    val localKeyName = "enc_key_$keyIndex.bin"
                    keyIndex++
                    val localKeyFile = episodeDir / localKeyName
                    val keyMeta = FileSystem.SYSTEM.metadataOrNull(localKeyFile)
                    if (keyMeta == null || (keyMeta.size ?: 0L) == 0L) {
                        val tempKeyFile = episodeDir / "$localKeyName.tmp"
                        val keyResp = downloadSchedule.retry {
                            client.get(keyUri) {
                                headers.forEach { (k, v) -> header(k, v) }
                            }
                        }
                        if (keyResp.status.value !in 200..299) {
                            error("Failed to fetch encryption key: HTTP ${keyResp.status} from $keyUri")
                        }
                        val keyBytes = keyResp.bodyAsBytes()
                        FileSystem.SYSTEM
                            .sink(tempKeyFile)
                            .buffer()
                            .use { it.write(keyBytes) }
                        FileSystem.SYSTEM.delete(localKeyFile, mustExist = false)
                        FileSystem.SYSTEM.atomicMove(tempKeyFile, localKeyFile)
                    }
                    keyFileMap[keyUri] = localKeyName
                }
            }

            // 2. Download unique initialization segments (#EXT-X-MAP)
            val mapFileMap = mutableMapOf<String, String>()
            var mapIndex = 0
            for (seg in mediaPlaylist.segments) {
                val init = seg.initSegment ?: continue
                val mapKey = "${init.uri}|${init.byteRange?.offset}|${init.byteRange?.length}"
                if (!mapFileMap.containsKey(mapKey)) {
                    val localMapName = "init_$mapIndex.mp4"
                    mapIndex++
                    val localMapFile = episodeDir / localMapName
                    val mapMeta = FileSystem.SYSTEM.metadataOrNull(localMapFile)
                    if (mapMeta == null || (mapMeta.size ?: 0L) == 0L) {
                        val tempMapFile = episodeDir / "$localMapName.tmp"
                        val mapResp = downloadSchedule.retry {
                            client.get(init.uri) {
                                headers.forEach { (k, v) -> header(k, v) }
                                init.byteRange?.let { header("Range", it.toHttpRangeHeader()) }
                                header("Accept", "*/*")
                            }
                        }
                        if (mapResp.status.value !in 200..299) {
                            error("Failed to fetch init segment: HTTP ${mapResp.status} from ${init.uri}")
                        }
                        val rawBytes = mapResp.bodyAsBytes()
                        val initBytes = if (init.byteRange != null && mapResp.status == HttpStatusCode.OK) {
                            val start = init.byteRange.offset.toInt()
                            val end = (init.byteRange.offset + init.byteRange.length).toInt()
                            if (start in 0..rawBytes.size && end in start..rawBytes.size) {
                                rawBytes.copyOfRange(start, end)
                            } else {
                                rawBytes
                            }
                        } else {
                            rawBytes
                        }
                        FileSystem.SYSTEM
                            .sink(tempMapFile)
                            .buffer()
                            .use { it.write(initBytes) }
                        FileSystem.SYSTEM.delete(localMapFile, mustExist = false)
                        FileSystem.SYSTEM.atomicMove(tempMapFile, localMapFile)
                    }
                    mapFileMap[mapKey] = localMapName
                    mapFileMap[init.uri] = localMapName
                }
            }

            // 3. Map segment filenames and generate local rewritten playlist
            val segmentFileNames = mediaPlaylist.segments.map { seg ->
                val path = seg.uri.substringBefore('?').substringBefore('#')
                val ext = when {
                    path.endsWith(".m4s", ignoreCase = true) -> ".m4s"
                    path.endsWith(".mp4", ignoreCase = true) -> ".mp4"
                    path.endsWith(".aac", ignoreCase = true) -> ".aac"
                    else -> ".ts"
                }
                "seg_${seg.index}$ext"
            }

            val localPlaylistText = HlsPlaylistWriter.generateLocalMediaPlaylist(
                mediaPlaylist = mediaPlaylist,
                keyFileMap = keyFileMap,
                initFileMap = mapFileMap,
                segmentFileNames = segmentFileNames,
            )

            // 4. Inspect existing segments for resume
            val totalSegments = mediaPlaylist.segments.size
            var downloadedSegments = 0
            var totalBytesDownloaded = 0L

            for (seg in mediaPlaylist.segments) {
                val segFileName = segmentFileNames.getOrNull(seg.index) ?: "seg_${seg.index}.ts"
                val segFile = episodeDir / segFileName
                val isEnc = seg.key != null && !seg.key.method.equals("NONE", ignoreCase = true)
                if (isValidSegment(segFile, seg.byteRange, isEncrypted = isEnc)) {
                    downloadedSegments++
                    totalBytesDownloaded += FileSystem.SYSTEM.metadataOrNull(segFile)?.size ?: 0L
                }
            }

            var lastDbWriteTime = 0L
            var lastDownloadedBytes = totalBytesDownloaded
            var lastProgress = if (totalSegments > 0) downloadedSegments.toFloat() / totalSegments else 0f
            val progressMutex = Mutex()
            val semaphore = Semaphore(4)

            coroutineScope {
                mediaPlaylist.segments
                    .map { seg ->
                        async(appDispatchers.io) {
                            semaphore.withPermit {
                                val segFileName = segmentFileNames.getOrNull(seg.index) ?: "seg_${seg.index}.ts"
                                val segFile = episodeDir / segFileName
                                val isEnc = seg.key != null && !seg.key.method.equals("NONE", ignoreCase = true)

                                if (!isValidSegment(segFile, seg.byteRange, isEncrypted = isEnc)) {
                                    val tempSegFile = episodeDir / "$segFileName.tmp"
                                    FileSystem.SYSTEM.delete(tempSegFile, mustExist = false)

                                    val segResp = downloadSchedule.retry {
                                        client.get(seg.uri) {
                                            headers.forEach { (k, v) -> header(k, v) }
                                            seg.byteRange?.let { header("Range", it.toHttpRangeHeader()) }
                                            header("Accept", "*/*")
                                        }
                                    }
                                    if (segResp.status.value !in 200..299) {
                                        error("HTTP ${segResp.status} fetching segment ${seg.index} from ${seg.uri}")
                                    }

                                    val rawBytes = segResp.bodyAsBytes()
                                    val finalBytes = if (seg.byteRange != null && segResp.status == HttpStatusCode.OK) {
                                        val start = seg.byteRange.offset.toInt()
                                        val end = (seg.byteRange.offset + seg.byteRange.length).toInt()
                                        if (start in 0..rawBytes.size && end in start..rawBytes.size) {
                                            rawBytes.copyOfRange(start, end)
                                        } else {
                                            rawBytes
                                        }
                                    } else {
                                        rawBytes
                                    }

                                    FileSystem.SYSTEM
                                        .sink(tempSegFile)
                                        .buffer()
                                        .use { it.write(finalBytes) }

                                    if (!isValidSegment(tempSegFile, seg.byteRange, isEncrypted = isEnc)) {
                                        FileSystem.SYSTEM.delete(tempSegFile, mustExist = false)
                                        error("Downloaded segment $segFileName failed validation")
                                    }

                                    FileSystem.SYSTEM.delete(segFile, mustExist = false)
                                    FileSystem.SYSTEM.atomicMove(tempSegFile, segFile)

                                    val segLength = FileSystem.SYSTEM.metadataOrNull(segFile)?.size ?: 0L
                                    progressMutex.withLock {
                                        downloadedSegments++
                                        totalBytesDownloaded += segLength

                                        val now = kotlin.time.Clock.System
                                            .now()
                                            .toEpochMilliseconds()
                                        val timeDelta = now - lastDbWriteTime
                                        val progress = if (totalSegments > 0) downloadedSegments.toFloat() / totalSegments else 0f

                                        if (timeDelta >= 500L || (progress - lastProgress >= 0.02f) || downloadedSegments == totalSegments) {
                                            val bytesDelta = totalBytesDownloaded - lastDownloadedBytes
                                            val speed = if (timeDelta > 0) (bytesDelta * 1000L) / timeDelta else 0L
                                            val avgSegSize = totalBytesDownloaded / downloadedSegments.coerceAtLeast(1)
                                            val estimatedTotalBytes = avgSegSize * totalSegments
                                            val remainingBytes = (estimatedTotalBytes - totalBytesDownloaded).coerceAtLeast(0L)
                                            val eta = if (speed > 0) remainingBytes / speed else 0L

                                            dao.updateDownloadProgress(
                                                mediaId = animeId.toString(),
                                                episodeNumber = episodeNumber,
                                                status = DownloadStatus.DOWNLOADING.name,
                                                progress = progress,
                                                downloadedBytes = totalBytesDownloaded,
                                                totalBytes = estimatedTotalBytes,
                                                speedBytesPerSecond = speed,
                                                etaSeconds = eta,
                                            )
                                            onProgressUpdate?.invoke(progress, speed, eta)
                                            lastDbWriteTime = now
                                            lastDownloadedBytes = totalBytesDownloaded
                                            lastProgress = progress
                                        }
                                    }
                                }
                            }
                        }
                    }.forEach { it.await() }
            }

            // 5. Write local playlist atomically
            FileSystem.SYSTEM
                .sink(tempFile)
                .buffer()
                .use { it.writeUtf8(localPlaylistText) }
            FileSystem.SYSTEM.delete(destFile, mustExist = false)
            FileSystem.SYSTEM.atomicMove(tempFile, destFile)

            // 6. Complete status in database
            dao.updateDownloadProgress(
                mediaId = animeId.toString(),
                episodeNumber = episodeNumber,
                status = DownloadStatus.COMPLETED.name,
                progress = 1.0f,
                downloadedBytes = totalBytesDownloaded,
                totalBytes = totalBytesDownloaded,
                speedBytesPerSecond = 0,
                etaSeconds = 0,
            )
            dao.updateDownloadStatus(
                mediaId = animeId.toString(),
                episodeNumber = episodeNumber,
                status = DownloadStatus.COMPLETED.name,
                localPath = destFile.toString(),
                errorMessage = null,
            )
        }

        private fun isValidSegment(
            segFile: Path,
            expectedByteRange: HlsByteRange?,
            isEncrypted: Boolean,
        ): Boolean {
            val meta = FileSystem.SYSTEM.metadataOrNull(segFile) ?: return false
            val size = meta.size ?: 0L
            if (size <= 0L) return false

            if (expectedByteRange != null) {
                return size == expectedByteRange.length
            }

            if (isEncrypted) {
                // AES-128 ciphertext uses PKCS7 padding, so size must be a multiple of 16
                return size % 16L == 0L
            }

            val fileName = segFile.name.lowercase()
            if (fileName.endsWith(".ts")) {
                if (size < 188L) return false
                return runCatching {
                    FileSystem.SYSTEM.source(segFile).buffer().use { source ->
                        val firstByte = source.readByte()
                        if (firstByte == 0x47.toByte()) {
                            true
                        } else if (firstByte == 'I'.code.toByte()) {
                            val second = source.readByte()
                            val third = source.readByte()
                            second == 'D'.code.toByte() && third == '3'.code.toByte()
                        } else {
                            false
                        }
                    }
                }.getOrDefault(false)
            }

            if (fileName.endsWith(".m4s") || fileName.endsWith(".mp4")) {
                if (size < 8L) return false
                return runCatching {
                    FileSystem.SYSTEM.source(segFile).buffer().use { source ->
                        if (source.exhausted()) return false
                        val boxSize = source.readInt()
                        if (boxSize < 8) return false
                        val type = source.readUtf8(4)
                        type in setOf("styp", "moof", "ftyp", "free", "skip", "sidx")
                    }
                }.getOrDefault(false)
            }

            return true
        }
    }
