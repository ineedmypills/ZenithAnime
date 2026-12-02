package com.pilldev.zenith.domain.model

public object RepoDeepLinkHandler {
    public sealed interface DeepLinkResult {
        public data class AddRepository(
            val url: String
        ) : DeepLinkResult

        public data class OpenAnime(
            val animeId: Int,
            val episode: Int? = null,
        ) : DeepLinkResult

        public data object Unknown : DeepLinkResult
    }

    public fun parse(uriString: String): DeepLinkResult {
        val trimmed = uriString.trim()
        if (!trimmed.startsWith("zenith://", ignoreCase = true)) {
            return DeepLinkResult.Unknown
        }

        val afterScheme = trimmed.substring("zenith://".length)
        val pathAndQuery = afterScheme.split('?', limit = 2)
        val path = pathAndQuery.getOrNull(0)?.trim('/') ?: return DeepLinkResult.Unknown
        val queryString = pathAndQuery.getOrNull(1)

        if (path.startsWith("anime/", ignoreCase = true) || path.equals("anime", ignoreCase = true)) {
            val idStr = if (path.startsWith("anime/", ignoreCase = true)) {
                path.substring("anime/".length).trim()
            } else {
                queryString?.let { qs ->
                    val queryParams = qs.split('&')
                    queryParams
                        .firstOrNull { it.startsWith("id=", ignoreCase = true) }
                        ?.substring("id=".length)
                        ?.trim()
                } ?: ""
            }
            val animeId = idStr.toIntOrNull()?.takeIf { it > 0 } ?: return DeepLinkResult.Unknown
            val episode = queryString?.let { qs ->
                val queryParams = qs.split('&')
                queryParams
                    .firstOrNull { it.startsWith("episode=", ignoreCase = true) }
                    ?.substring("episode=".length)
                    ?.trim()
                    ?.toIntOrNull()
                    ?.takeIf { it > 0 }
            }
            return DeepLinkResult.OpenAnime(animeId, episode)
        }

        if (path.lowercase() != "repo/add" || queryString == null) {
            return DeepLinkResult.Unknown
        }

        val targetUrl = if (queryString.startsWith("url=", ignoreCase = true)) {
            decodePercent(queryString.substring(4).trim())
        } else {
            val queryParams = queryString.split('&')
            var found: String? = null
            for (param in queryParams) {
                val keyValue = param.split('=', limit = 2)
                if (keyValue.size == 2 && keyValue[0].trim().equals("url", ignoreCase = true)) {
                    found = decodePercent(keyValue[1].trim())
                    break
                }
            }
            found
        } ?: return DeepLinkResult.Unknown

        if (!targetUrl.startsWith("http://", ignoreCase = true) && !targetUrl.startsWith("https://", ignoreCase = true)) {
            return DeepLinkResult.Unknown
        }

        return DeepLinkResult.AddRepository(targetUrl)
    }

    private fun decodePercent(input: String): String {
        val result = StringBuilder()
        val byteBuffer = mutableListOf<Byte>()
        var i = 0

        fun flushBytes() {
            if (byteBuffer.isNotEmpty()) {
                val bytes = ByteArray(byteBuffer.size) { byteBuffer[it] }
                result.append(bytes.decodeToString())
                byteBuffer.clear()
            }
        }

        while (i < input.length) {
            val c = input[i]
            if (c == '%' && i + 2 < input.length) {
                val hex = input.substring(i + 1, i + 3)
                val byteVal = hex.toIntOrNull(16)
                if (byteVal != null) {
                    byteBuffer.add(byteVal.toByte())
                    i += 3
                    continue
                }
            }
            flushBytes()
            if (c == '+') {
                result.append(' ')
            } else {
                result.append(c)
            }
            i++
        }
        flushBytes()
        return result.toString()
    }
}
