package com.pilldev.zenith.data.torrent.engine.impl

import com.frostwire.jlibtorrent.FileStorage
import com.frostwire.jlibtorrent.Priority
import com.frostwire.jlibtorrent.TorrentHandle
import com.pilldev.zenith.domain.model.TorrentPhase
import kotlinx.coroutines.launch

internal fun JLibtorrentClient.selectAndPrioritizeFile(handle: TorrentHandle) {
    runCatching {
        val info = handle.torrentFile() ?: return@runCatching
        val files = info.files()
        val saveDir = cacheManager.getTorrentCacheDir()

        val videoFiles = findVideoFiles(files)
        if (videoFiles.isEmpty()) {
            _metrics.value = _metrics.value.copy(phase = TorrentPhase.ERROR)
            return@runCatching
        }

        val sortedVideoFiles = videoFiles.sortedBy { it.second.lowercase() }
        val selectedIndex = findBestFileForEpisode(sortedVideoFiles, targetEpisode)
        val pairIndex = sortedVideoFiles[selectedIndex].first
        val pairPath = sortedVideoFiles[selectedIndex].second
        val selectedFile = saveDir / pairPath

        val filePriorities = Priority.array(Priority.IGNORE, files.numFiles())
        filePriorities[pairIndex] = Priority.SEVEN
        handle.prioritizeFiles(filePriorities)

        _selectedFileFlow.value = selectedFile
        _selectedFilePathFlow.value = selectedFile.toString()
        TorrentPrioritizer.prioritizeStartAndEndOfFile(handle, info, pairIndex)

        clientScope.launch {
            _proxyUrl.value =
                proxy.start(
                    file = selectedFile,
                    isRangeDownloaded = { offset, length -> isRangeDownloaded(offset, length) },
                    onRangeRequested = { offset, length -> prioritizeRange(offset, length) },
                )
        }

        _metrics.value = _metrics.value.copy(phase = TorrentPhase.DOWNLOADING)
    }.onFailure {
        _metrics.value = _metrics.value.copy(phase = TorrentPhase.ERROR)
    }
}

internal fun findVideoFiles(files: FileStorage): List<Pair<Int, String>> {
    val videoFiles = mutableListOf<Pair<Int, String>>()
    for (i in 0 until files.numFiles()) {
        val path = files.filePath(i)
        if (path.lowercase().let { it.endsWith(".mkv") || it.endsWith(".mp4") || it.endsWith(".avi") }) {
            videoFiles.add(Pair(i, path))
        }
    }
    return videoFiles
}

internal fun findBestFileForEpisode(
    files: List<Pair<Int, String>>,
    episode: Int,
): Int {
    val patterns =
        listOf(
            Regex("""[^\d]0*$episode[^\d]"""),
            Regex("""\b0*$episode\b"""),
            Regex("""_0*${episode}_"""),
        )
    for (pattern in patterns) {
        val match = files.indexOfFirst { pattern.containsMatchIn(it.second) }
        if (match != -1) return match
    }
    if (files.size >= episode) return episode - 1
    return 0
}
