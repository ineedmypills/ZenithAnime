package com.pilldev.zenith.data.repository.hls

import io.ktor.http.Url

internal object HlsPlaylistParser {
    fun parse(
        manifestContent: String,
        baseUri: String,
    ): HlsPlaylist {
        val lines = manifestContent
            .lineSequence()
            .map { it.trim().removePrefix("\uFEFF") }
            .filter { it.isNotEmpty() }
            .toList()

        require(lines.isNotEmpty() && lines.any { it.startsWith("#EXTM3U") }) {
            "Invalid HLS manifest: missing #EXTM3U header in $baseUri"
        }

        val isMaster = lines.any { it.startsWith("#EXT-X-STREAM-INF:") }
        return if (isMaster) {
            parseMasterPlaylist(lines, baseUri)
        } else {
            parseMediaPlaylist(lines, baseUri)
        }
    }

    fun parseAttributes(raw: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        var i = 0
        val len = raw.length
        while (i < len) {
            while (i < len && (raw[i].isWhitespace() || raw[i] == ',')) i++
            if (i >= len) break

            val eq = raw.indexOf('=', i)
            if (eq == -1) break

            val key = raw.substring(i, eq).trim()
            i = eq + 1
            while (i < len && raw[i].isWhitespace()) i++
            if (i >= len) {
                result[key] = ""
                break
            }

            if (raw[i] == '"') {
                i++
                val sb = StringBuilder()
                while (i < len) {
                    val c = raw[i]
                    if (c == '\\' && i + 1 < len) {
                        sb.append(raw[i + 1])
                        i += 2
                    } else if (c == '"') {
                        i++
                        break
                    } else {
                        sb.append(c)
                        i++
                    }
                }
                result[key] = sb.toString()
            } else {
                val comma = raw.indexOf(',', i)
                if (comma != -1) {
                    result[key] = raw.substring(i, comma).trim()
                    i = comma + 1
                } else {
                    result[key] = raw.substring(i).trim()
                    i = len
                }
            }
        }
        return result
    }

    fun selectBestVariant(
        master: HlsMasterPlaylist,
        preferredQuality: String? = null,
    ): HlsVariantStream? {
        if (master.variants.isEmpty()) return null
        if (!preferredQuality.isNullOrBlank()) {
            val cleanPref = preferredQuality.trim().lowercase()
            val prefHeight = cleanPref.removeSuffix("p").toIntOrNull()
            if (prefHeight != null) {
                val matching = master.variants.filter { it.resolution?.height == prefHeight }
                if (matching.isNotEmpty()) {
                    return matching.maxByOrNull { it.bandwidth }
                }
            }
            val exactResMatch = master.variants.filter { it.resolution?.toString()?.lowercase() == cleanPref }
            if (exactResMatch.isNotEmpty()) {
                return exactResMatch.maxByOrNull { it.bandwidth }
            }
        }
        return master.variants.maxByOrNull { it.bandwidth } ?: master.variants.firstOrNull()
    }

    fun resolveUri(
        baseUri: String,
        uri: String,
    ): String {
        val trimmed = uri.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed
        }
        if (trimmed.startsWith("//")) {
            val scheme = if (baseUri.startsWith("http://")) "http:" else "https:"
            return "$scheme$trimmed"
        }
        return try {
            val base = Url(baseUri)
            if (trimmed.startsWith("/")) {
                val portPart = if (base.port != base.protocol.defaultPort) ":${base.port}" else ""
                "${base.protocol.name}://${base.host}$portPart$trimmed"
            } else {
                val baseWithoutQuery = baseUri.substringBefore('?')
                val schemeSep = baseWithoutQuery.indexOf("://")
                val parentPath = if (schemeSep != -1) {
                    val hostEnd = baseWithoutQuery.indexOf('/', schemeSep + 3)
                    if (hostEnd == -1) {
                        baseWithoutQuery
                    } else {
                        val lastSlash = baseWithoutQuery.lastIndexOf('/')
                        if (lastSlash > hostEnd) {
                            baseWithoutQuery.substring(0, lastSlash)
                        } else {
                            baseWithoutQuery.substring(0, hostEnd)
                        }
                    }
                } else {
                    baseWithoutQuery.substringBeforeLast('/', "")
                }
                val combined = if (parentPath.isNotEmpty()) "$parentPath/$trimmed" else "$baseUri/$trimmed"
                normalizeUrlPath(combined)
            }
        } catch (_: Exception) {
            trimmed
        }
    }

    private fun parseMasterPlaylist(
        lines: List<String>,
        baseUri: String,
    ): HlsMasterPlaylist {
        val variants = mutableListOf<HlsVariantStream>()
        var pendingAttributes: Map<String, String>? = null

        for (line in lines) {
            if (line.startsWith("#EXT-X-STREAM-INF:")) {
                val attrText = line.removePrefix("#EXT-X-STREAM-INF:")
                pendingAttributes = parseAttributes(attrText)
            } else if (!line.startsWith("#")) {
                val attrs = pendingAttributes
                if (attrs != null) {
                    val bandwidth = attrs["BANDWIDTH"]?.toLongOrNull() ?: 0L
                    val avgBandwidth = attrs["AVERAGE-BANDWIDTH"]?.toLongOrNull()
                    val resolutionStr = attrs["RESOLUTION"]
                    val resolution = resolutionStr?.let { parseResolution(it) }
                    val frameRate = attrs["FRAME-RATE"]?.toDoubleOrNull()
                    val codecs = attrs["CODECS"]
                    val audio = attrs["AUDIO"]
                    val subtitles = attrs["SUBTITLES"]
                    val name = attrs["NAME"]
                    val resolvedUri = resolveUri(baseUri, line)

                    variants.add(
                        HlsVariantStream(
                            uri = resolvedUri,
                            bandwidth = bandwidth,
                            averageBandwidth = avgBandwidth,
                            resolution = resolution,
                            frameRate = frameRate,
                            codecs = codecs,
                            audio = audio,
                            subtitles = subtitles,
                            name = name,
                        ),
                    )
                    pendingAttributes = null
                }
            }
        }
        return HlsMasterPlaylist(variants)
    }

    private fun parseMediaPlaylist(
        lines: List<String>,
        baseUri: String,
    ): HlsMediaPlaylist {
        var targetDuration = 0
        var mediaSequence = 0L
        var hasEndList = false
        var currentKey: HlsKey? = null
        var currentMap: HlsInitSegment? = null
        val keys = mutableListOf<HlsKey>()

        var pendingDuration: Double? = null
        var pendingTitle: String? = null
        var pendingByteRange: HlsByteRange? = null
        var pendingDiscontinuity = false

        val segments = mutableListOf<HlsMediaSegment>()
        val lastByteRangeEndByUri = mutableMapOf<String, Long>()
        var segIndex = 0

        for (line in lines) {
            when {
                line.startsWith("#EXT-X-TARGETDURATION:") -> {
                    targetDuration = line.removePrefix("#EXT-X-TARGETDURATION:").trim().toIntOrNull() ?: 0
                }
                line.startsWith("#EXT-X-MEDIA-SEQUENCE:") -> {
                    mediaSequence = line.removePrefix("#EXT-X-MEDIA-SEQUENCE:").trim().toLongOrNull() ?: 0L
                }
                line.startsWith("#EXT-X-KEY:") -> {
                    val attrs = parseAttributes(line.removePrefix("#EXT-X-KEY:"))
                    val method = attrs["METHOD"] ?: "NONE"
                    if (method.equals("NONE", ignoreCase = true)) {
                        currentKey = null
                    } else {
                        val rawUri = attrs["URI"]
                        val keyUri = rawUri?.let { resolveUri(baseUri, it) }
                        val key = HlsKey(
                            method = method,
                            uri = keyUri,
                            iv = attrs["IV"],
                            keyFormat = attrs["KEYFORMAT"],
                            keyFormatVersions = attrs["KEYFORMATVERSIONS"],
                        )
                        currentKey = key
                        keys.add(key)
                    }
                }
                line.startsWith("#EXT-X-MAP:") -> {
                    val attrs = parseAttributes(line.removePrefix("#EXT-X-MAP:"))
                    val rawUri = attrs["URI"]
                    if (rawUri != null) {
                        val mapUri = resolveUri(baseUri, rawUri)
                        val rawByteRange = attrs["BYTERANGE"]
                        val byteRange = rawByteRange?.let { parseByteRangeWithOptionalOffset(it, 0L) }
                        currentMap = HlsInitSegment(uri = mapUri, byteRange = byteRange)
                    }
                }
                line.startsWith("#EXT-X-BYTERANGE:") -> {
                    val rawRange = line.removePrefix("#EXT-X-BYTERANGE:").trim()
                    pendingByteRange = parseByteRangeWithOptionalOffset(rawRange, -1L)
                }
                line.startsWith("#EXTINF:") -> {
                    val info = line.removePrefix("#EXTINF:").trim()
                    val comma = info.indexOf(',')
                    if (comma != -1) {
                        pendingDuration = info.substring(0, comma).trim().toDoubleOrNull() ?: 0.0
                        pendingTitle = info.substring(comma + 1).trim()
                    } else {
                        pendingDuration = info.toDoubleOrNull() ?: 0.0
                        pendingTitle = null
                    }
                }
                line == "#EXT-X-DISCONTINUITY" || line.startsWith("#EXT-X-DISCONTINUITY:") -> {
                    pendingDiscontinuity = true
                }
                line.startsWith("#EXT-X-ENDLIST") -> {
                    hasEndList = true
                }
                !line.startsWith("#") -> {
                    val segUri = resolveUri(baseUri, line)
                    val duration = pendingDuration ?: 0.0

                    val byteRange = pendingByteRange?.let { br ->
                        val offset = if (br.offset >= 0L) {
                            br.offset
                        } else {
                            lastByteRangeEndByUri[segUri] ?: 0L
                        }
                        val length = br.length
                        lastByteRangeEndByUri[segUri] = offset + length
                        HlsByteRange(length = length, offset = offset)
                    }

                    segments.add(
                        HlsMediaSegment(
                            index = segIndex++,
                            uri = segUri,
                            duration = duration,
                            title = pendingTitle,
                            byteRange = byteRange,
                            key = currentKey,
                            initSegment = currentMap,
                            discontinuity = pendingDiscontinuity,
                        ),
                    )

                    pendingDuration = null
                    pendingTitle = null
                    pendingByteRange = null
                    pendingDiscontinuity = false
                }
            }
        }

        return HlsMediaPlaylist(
            targetDuration = targetDuration,
            mediaSequence = mediaSequence,
            segments = segments,
            keys = keys,
            hasEndList = hasEndList,
        )
    }

    private fun parseResolution(raw: String): HlsResolution? {
        val parts = raw.split('x', 'X')
        if (parts.size != 2) return null
        val width = parts[0].trim().toIntOrNull() ?: return null
        val height = parts[1].trim().toIntOrNull() ?: return null
        return HlsResolution(width, height)
    }

    private fun parseByteRangeWithOptionalOffset(
        raw: String,
        defaultOffset: Long = -1L,
    ): HlsByteRange? {
        val clean = raw.trim().removeSurrounding("\"")
        val parts = clean.split('@')
        val length = parts[0].trim().toLongOrNull() ?: return null
        val offset = if (parts.size > 1) parts[1].trim().toLongOrNull() ?: defaultOffset else defaultOffset
        return HlsByteRange(length, offset)
    }

    private fun normalizeUrlPath(url: String): String {
        val queryIndex = url.indexOf('?')
        val base = if (queryIndex != -1) url.substring(0, queryIndex) else url
        val query = if (queryIndex != -1) url.substring(queryIndex) else ""

        val schemeSep = base.indexOf("://")
        if (schemeSep == -1) return url
        val schemeAndHostEnd = base.indexOf('/', schemeSep + 3)
        if (schemeAndHostEnd == -1) return url

        val prefix = base.substring(0, schemeAndHostEnd)
        val path = base.substring(schemeAndHostEnd)

        val segments = path.split('/')
        val resolvedSegments = mutableListOf<String>()
        for (seg in segments) {
            when (seg) {
                "", "." -> {
                    if (resolvedSegments.isEmpty() && seg.isEmpty()) {
                        resolvedSegments.add("")
                    }
                }
                ".." -> {
                    if (resolvedSegments.size > 1) {
                        resolvedSegments.removeAt(resolvedSegments.lastIndex)
                    }
                }
                else -> resolvedSegments.add(seg)
            }
        }
        val normalizedPath = resolvedSegments.joinToString("/")
        return "$prefix$normalizedPath$query"
    }
}
