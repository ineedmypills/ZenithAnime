package com.pilldev.zenith.data.repository.hls

internal object HlsPlaylistWriter {
    fun generateLocalMediaPlaylist(
        mediaPlaylist: HlsMediaPlaylist,
        keyFileMap: Map<String, String> = emptyMap(),
        initFileMap: Map<String, String> = emptyMap(),
        segmentFileNames: List<String> = emptyList(),
    ): String {
        val lines = mutableListOf<String>()
        lines.add("#EXTM3U")
        val version = if (mediaPlaylist.segments.any { it.byteRange != null || it.initSegment != null }) 4 else 3
        lines.add("#EXT-X-VERSION:$version")
        if (mediaPlaylist.targetDuration > 0) {
            lines.add("#EXT-X-TARGETDURATION:${mediaPlaylist.targetDuration}")
        }
        lines.add("#EXT-X-MEDIA-SEQUENCE:${mediaPlaylist.mediaSequence}")

        var currentActiveKey: HlsKey? = null
        var currentActiveMap: HlsInitSegment? = null

        for (seg in mediaPlaylist.segments) {
            val segKey = seg.key
            if (segKey != currentActiveKey) {
                if (segKey != null && segKey.uri != null) {
                    val localKeyName = keyFileMap[segKey.uri] ?: segKey.uri
                    val ivPart = if (!segKey.iv.isNullOrBlank()) ",IV=${segKey.iv}" else ""
                    val formatPart = if (!segKey.keyFormat.isNullOrBlank()) ",KEYFORMAT=\"${segKey.keyFormat}\"" else ""
                    val versionsPart =
                        if (!segKey.keyFormatVersions.isNullOrBlank()) ",KEYFORMATVERSIONS=\"${segKey.keyFormatVersions}\"" else ""
                    lines.add("#EXT-X-KEY:METHOD=${segKey.method},URI=\"$localKeyName\"$ivPart$formatPart$versionsPart")
                } else if (currentActiveKey != null) {
                    lines.add("#EXT-X-KEY:METHOD=NONE")
                }
                currentActiveKey = segKey
            }

            val segMap = seg.initSegment
            if (segMap != currentActiveMap) {
                if (segMap != null) {
                    val mapKey = "${segMap.uri}|${segMap.byteRange?.offset}|${segMap.byteRange?.length}"
                    val localMapName = initFileMap[mapKey] ?: initFileMap[segMap.uri] ?: segMap.uri
                    lines.add("#EXT-X-MAP:URI=\"$localMapName\"")
                }
                currentActiveMap = segMap
            }

            if (seg.discontinuity) {
                lines.add("#EXT-X-DISCONTINUITY")
            }

            val titleSuffix = if (!seg.title.isNullOrBlank()) ",${seg.title}" else ","
            lines.add("#EXTINF:${seg.duration}$titleSuffix")
            lines.add(segmentFileNames.getOrNull(seg.index) ?: "seg_${seg.index}.ts")
        }

        // Offline downloaded playback must always terminate with ENDLIST to prevent live-stream stalling
        lines.add("#EXT-X-ENDLIST")
        return lines.joinToString("\n")
    }
}
