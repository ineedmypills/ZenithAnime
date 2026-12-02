package com.pilldev.zenith.domain.model

data class TorrentMetrics(
    val phase: TorrentPhase = TorrentPhase.IDLE,
    val progress: Float = 0f,
    val downloadSpeedBytesPerSec: Long = 0L,
    val uploadSpeedBytesPerSec: Long = 0L,
    val activePeers: Int = 0,
    val totalPeers: Int = 0,
    val pieceMap: Map<Int, Boolean> = emptyMap(),
)
