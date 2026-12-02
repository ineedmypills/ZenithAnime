package com.pilldev.zenith.feature.player.player.mpv

import com.pilldev.zenith.feature.player.player.PlaybackStats

/** Pure reducer updating [PlaybackStats] from libmpv property change events. */
internal object MpvPlaybackStatsUpdater {
    fun apply(
        current: PlaybackStats,
        name: String,
        value: Any?,
    ): PlaybackStats? =
        when (name) {
            "video-codec" -> (value as? String)?.let { current.copy(videoCodec = it) }
            "audio-codec-name" -> (value as? String)?.let { current.copy(audioCodec = it) }
            "hwdec-current" -> (value as? String)?.let { current.copy(hwdecCurrent = it) }
            "estimated-vf-fps" -> (value as? Double)?.let { current.copy(fps = it) }
            "frame-drop-count" -> (value as? Long)?.let { current.copy(droppedFrames = it) }
            "video-bitrate" -> (value as? Double)?.let { current.copy(videoBitrateKbps = (it / 1000.0).toLong()) }
            "vo" -> (value as? String)?.let { current.copy(vo = it) }
            else -> null
        }
}
