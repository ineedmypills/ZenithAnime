package com.pilldev.zenith.data.torrent.engine.impl

import com.frostwire.jlibtorrent.TorrentInfo
import com.frostwire.jlibtorrent.TorrentStatus

internal fun buildPieceMap(
    status: TorrentStatus,
    info: TorrentInfo?,
    pieceBuckets: Int,
): Map<Int, Boolean> {
    val pieces = status.pieces()
    if (info == null || pieces.isEmpty) return emptyMap()
    val totalPieces = info.numPieces()
    val pieceMap = mutableMapOf<Int, Boolean>()
    for (bucket in 0 until pieceBuckets) {
        val startPiece = bucket * totalPieces / pieceBuckets
        val endPiece = (bucket + 1) * totalPieces / pieceBuckets - 1
        pieceMap[bucket] = (startPiece..endPiece).all { it < pieces.size() && pieces.getBit(it) }
    }
    return pieceMap
}
