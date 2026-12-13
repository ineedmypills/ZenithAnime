package com.pilldev.zenith.feature.player.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Samples video frames periodically and extracts edge colors for ambient lighting. */
internal class MpvAmbientSampler(
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val playerSettings: PlayerSettingsRepository?,
    private val isPlaying: StateFlow<Boolean>,
    private val playbackState: StateFlow<PlaybackState>,
    private val isReleased: () -> Boolean,
    private val captureFrame: suspend () -> AmbientFrame?,
    private val onColors: (List<Color>) -> Unit,
    private val onImage: (ImageBitmap) -> Unit,
) {
    private var samplingJob: Job? = null

    fun start() {
        samplingJob?.cancel()
        samplingJob =
            scope.launch(ioDispatcher) {
                while (isActive && !isReleased()) {
                    val isAmbientOn = playerSettings?.ambientModeEnabled?.value ?: true
                    val ambientType = playerSettings?.ambientModeType?.value ?: "BLOB"
                    if (isAmbientOn && isPlaying.value && playbackState.value == PlaybackState.READY) {
                        sampleOnce()
                    }
                    delay(if (ambientType == "BLOB") 66L else 80L)
                }
            }
    }

    fun stop() {
        samplingJob?.cancel()
        samplingJob = null
    }

    private suspend fun sampleOnce() {
        runCatching {
            val frame = captureFrame() ?: return
            try {
                if (frame.width > 0 && frame.height > 0) {
                    val colors = extractEdgeColors(frame)
                    if (colors.isNotEmpty()) onColors(colors)
                    frame.toImageBitmap()?.let(onImage)
                }
            } finally {
                frame.release()
            }
        }.let { }
    }

    companion object {
        fun extractEdgeColors(frame: AmbientFrame): List<Color> {
            val w = frame.width
            val h = frame.height
            if (w <= 0 || h <= 0) return emptyList()

            fun avgEdge(
                count: Int,
                pixelAt: (Int) -> Int,
            ): Color {
                var r = 0L
                var g = 0L
                var b = 0L
                for (i in 0 until count) {
                    val p = pixelAt(i)
                    r += (p shr 16) and 0xFF
                    g += (p shr 8) and 0xFF
                    b += p and 0xFF
                }
                return Color((r / count).toInt(), (g / count).toInt(), (b / count).toInt())
            }

            return listOf(
                avgEdge(w) { x -> frame.getRgb(x, 0) },
                avgEdge(h) { y -> frame.getRgb(w - 1, y) },
                avgEdge(w) { x -> frame.getRgb(x, h - 1) },
                avgEdge(h) { y -> frame.getRgb(0, y) },
            )
        }
    }
}
