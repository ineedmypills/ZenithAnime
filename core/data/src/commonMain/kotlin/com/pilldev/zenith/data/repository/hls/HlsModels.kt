package com.pilldev.zenith.data.repository.hls

internal sealed interface HlsPlaylist

internal data class HlsResolution(
    val width: Int,
    val height: Int,
) {
    override fun toString(): String = "${width}x$height"
}

internal data class HlsByteRange(
    val length: Long,
    val offset: Long,
) {
    fun toHttpRangeHeader(): String = "bytes=$offset-${offset + length - 1}"
}

internal data class HlsKey(
    val method: String,
    val uri: String? = null,
    val iv: String? = null,
    val keyFormat: String? = null,
    val keyFormatVersions: String? = null,
) {
    fun resolveIV(sequenceNumber: Long): String? {
        if (!iv.isNullOrBlank()) return iv
        if (method.equals("NONE", ignoreCase = true)) return null
        val hex = sequenceNumber.toString(16)
        return "0x" + hex.padStart(32, '0')
    }
}

internal data class HlsInitSegment(
    val uri: String,
    val byteRange: HlsByteRange? = null,
)

internal data class HlsVariantStream(
    val uri: String,
    val bandwidth: Long,
    val averageBandwidth: Long? = null,
    val resolution: HlsResolution? = null,
    val frameRate: Double? = null,
    val codecs: String? = null,
    val audio: String? = null,
    val subtitles: String? = null,
    val name: String? = null,
)

internal data class HlsMediaSegment(
    val index: Int,
    val uri: String,
    val duration: Double,
    val title: String? = null,
    val byteRange: HlsByteRange? = null,
    val key: HlsKey? = null,
    val initSegment: HlsInitSegment? = null,
    val discontinuity: Boolean = false,
)

internal data class HlsMasterPlaylist(
    val variants: List<HlsVariantStream>,
) : HlsPlaylist

internal data class HlsMediaPlaylist(
    val targetDuration: Int,
    val mediaSequence: Long = 0L,
    val segments: List<HlsMediaSegment>,
    val keys: List<HlsKey> = emptyList(),
    val hasEndList: Boolean = true,
) : HlsPlaylist
