package com.pilldev.zenith.data.torrent.engine.impl

import com.frostwire.jlibtorrent.Priority
import com.frostwire.jlibtorrent.TorrentHandle
import com.frostwire.jlibtorrent.TorrentInfo
import okio.Path

internal data class FileInfo(
    val startOffset: Long,
    val size: Long,
)

internal object TorrentPrioritizer {
    private const val BUFFER_MB = 32L
    private const val BUFFER_BYTES = BUFFER_MB * 1024L * 1024L
    private const val SEEK_DEADLINE_MS = 500
    private const val FULL_FILE_DEADLINE_STEP_MS = 100
    private const val HEADER_DEADLINE_STEP_MS = 200
    private const val FOOTER_INITIAL_DEADLINE_MS = 3000
    private const val SMALL_FILE_FACTOR = 2

    fun prioritizeStartAndEndOfFile(
        handle: TorrentHandle,
        info: TorrentInfo,
        fileIndex: Int,
    ) {
        runCatching {
            val files = info.files()
            val fileOffset = files.fileOffset(fileIndex)
            val fileSize = files.fileSize(fileIndex)
            val pieceSize = info.pieceLength().toLong()

            val fileFirstPiece = (fileOffset / pieceSize).toInt()
            val fileLastPiece = ((fileOffset + fileSize - 1) / pieceSize).toInt()
            val filePiecesCount = fileLastPiece - fileFirstPiece + 1
            val piecesCount = kotlin.math.max(1, (BUFFER_BYTES / pieceSize).toInt())

            val fileRange = fileFirstPiece..fileLastPiece
            if (piecesCount * SMALL_FILE_FACTOR >= filePiecesCount) {
                applyFullFilePriority(handle, fileRange)
                return@runCatching
            }

            applyHeaderFooterPriority(handle, fileRange, piecesCount)
        }.let { }
    }

    fun prioritizeRange(
        handle: TorrentHandle,
        info: TorrentInfo,
        currentFile: Path,
        offset: Long,
        length: Long,
    ) {
        runCatching {
            val fileInfo = resolveCurrentFileInfo(info, currentFile) ?: return@runCatching
            val (fileStartOffset, fileSize) = fileInfo

            val pieceSize = info.pieceLength().toLong()
            val fileFirstPiece = (fileStartOffset / pieceSize).toInt()
            val fileLastPiece = ((fileStartOffset + fileSize - 1) / pieceSize).toInt()
            val filePiecesCount = fileLastPiece - fileFirstPiece + 1
            val piecesCount = kotlin.math.max(1, (BUFFER_BYTES / pieceSize).toInt())

            val absoluteOffset = fileStartOffset + offset
            val targetFirstPiece =
                (absoluteOffset / pieceSize)
                    .toInt()
                    .coerceIn(fileFirstPiece, fileLastPiece)
            val requestedLastPiece =
                ((absoluteOffset + length - 1) / pieceSize)
                    .toInt()
                    .coerceIn(fileFirstPiece, fileLastPiece)

            val targetLastPiece =
                kotlin.math
                    .min(
                        requestedLastPiece,
                        targetFirstPiece + piecesCount - 1,
                    ).coerceIn(fileFirstPiece, fileLastPiece)

            handle.clearPieceDeadlines()

            val fileRange = fileFirstPiece..fileLastPiece
            val targetRange = targetFirstPiece..targetLastPiece

            if (piecesCount * SMALL_FILE_FACTOR >= filePiecesCount) {
                applySmallFileSeek(handle, fileRange, targetRange)
                return@runCatching
            }

            val priorities = buildPriorityArray(handle, info, fileRange, targetRange, piecesCount)
            handle.prioritizePieces(priorities)
            for (i in targetRange) {
                handle.setPieceDeadline(i, SEEK_DEADLINE_MS + (i - targetFirstPiece) * FULL_FILE_DEADLINE_STEP_MS)
            }
        }.let { }
    }

    fun isRangeDownloaded(
        handle: TorrentHandle?,
        currentFile: Path?,
        offset: Long,
        length: Long,
    ): Boolean {
        if (handle == null || !handle.isValid) return false
        val info: TorrentInfo = handle.torrentFile() ?: return false
        val files = info.files()
        val targetFile = currentFile ?: return false
        val fileIndex = (0 until files.numFiles()).firstOrNull {
            targetFile.name == files.filePath(it).substringAfterLast('/').substringAfterLast('\\')
        } ?: return false
        val fileStartOffset = files.fileOffset(fileIndex)
        val absoluteOffset = fileStartOffset + offset
        val pieceSize = info.pieceLength().toLong()
        val firstPiece = (absoluteOffset / pieceSize).toInt()
        val lastPiece = ((absoluteOffset + length - 1) / pieceSize).toInt()
        val numPieces = info.numPieces()
        val pieces = handle.status().pieces()
        if (pieces.isEmpty) return false

        for (i in firstPiece..kotlin.math.min(lastPiece, numPieces - 1)) {
            if (i >= pieces.size() || !pieces.getBit(i)) return false
        }
        return true
    }

    private fun resolveCurrentFileInfo(
        info: TorrentInfo,
        currentFile: Path,
    ): FileInfo? {
        val files = info.files()
        val index =
            (0 until files.numFiles()).firstOrNull {
                currentFile.name == files.filePath(it).substringAfterLast('/').substringAfterLast('\\')
            }
        return index?.let { FileInfo(files.fileOffset(it), files.fileSize(it)) }
    }

    private fun applyFullFilePriority(
        handle: TorrentHandle,
        fileRange: IntRange,
    ) {
        val priorities = handle.piecePriorities()
        for (i in fileRange) {
            priorities[i] = Priority.SEVEN
        }
        handle.prioritizePieces(priorities)
        for (i in fileRange) {
            handle.setPieceDeadline(i, SEEK_DEADLINE_MS + (i - fileRange.first) * FULL_FILE_DEADLINE_STEP_MS)
        }
    }

    private fun applyHeaderFooterPriority(
        handle: TorrentHandle,
        fileRange: IntRange,
        piecesCount: Int,
    ) {
        val firstPiece = fileRange.first
        val lastPiece = fileRange.last
        val headerEnd = firstPiece + piecesCount - 1
        val footerStart = lastPiece - piecesCount + 1

        val priorities = handle.piecePriorities()
        for (i in firstPiece..headerEnd) priorities[i] = Priority.SEVEN
        for (i in footerStart..lastPiece) priorities[i] = Priority.SEVEN
        handle.prioritizePieces(priorities)

        for (i in firstPiece..headerEnd) {
            handle.setPieceDeadline(i, SEEK_DEADLINE_MS + (i - firstPiece) * HEADER_DEADLINE_STEP_MS)
        }
        for (i in footerStart..lastPiece) {
            handle.setPieceDeadline(i, FOOTER_INITIAL_DEADLINE_MS + (i - footerStart) * HEADER_DEADLINE_STEP_MS)
        }
    }

    private fun applySmallFileSeek(
        handle: TorrentHandle,
        fileRange: IntRange,
        targetRange: IntRange,
    ) {
        val priorities = handle.piecePriorities()
        val downloadedBits = handle.status().pieces()
        for (i in fileRange) {
            if (i < downloadedBits.size() && !downloadedBits.getBit(i)) priorities[i] = Priority.SEVEN
        }
        handle.prioritizePieces(priorities)
        for (i in targetRange) {
            handle.setPieceDeadline(i, SEEK_DEADLINE_MS + (i - targetRange.first) * FULL_FILE_DEADLINE_STEP_MS)
        }
    }

    private fun buildPriorityArray(
        handle: TorrentHandle,
        info: TorrentInfo,
        fileRange: IntRange,
        targetRange: IntRange,
        piecesCount: Int,
    ): Array<Priority> {
        val priorities = handle.piecePriorities()
        val downloadedBits = handle.status().pieces()
        val headerEnd = fileRange.first + piecesCount - 1
        val footerStart = fileRange.last - piecesCount + 1

        for (i in fileRange) {
            if (i < downloadedBits.size() && downloadedBits.getBit(i)) continue
            priorities[i] =
                when {
                    i in targetRange -> Priority.SEVEN
                    i <= headerEnd || i >= footerStart -> Priority.NORMAL
                    i < targetRange.first -> Priority.IGNORE
                    else -> Priority.NORMAL
                }
        }
        return priorities
    }
}
