package com.pilldev.zenith.feature.player.player

import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.feature.player.model.AspectRatioMode
import com.pilldev.zenith.feature.player.player.mpv.FakeMpvEngine
import com.pilldev.zenith.feature.player.player.mpv.MpvEndFileReason
import com.pilldev.zenith.feature.player.player.mpv.MpvError
import com.pilldev.zenith.feature.player.player.mpv.MpvLogLevel
import com.pilldev.zenith.feature.player.player.mpv.MpvPlatform
import com.pilldev.zenith.feature.player.player.mpv.ShaderLibrary
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MpvZenithPlayerTest {
    private val testDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = Dispatchers.Unconfined
            override val io: CoroutineDispatcher = Dispatchers.Unconfined
            override val default: CoroutineDispatcher = Dispatchers.Unconfined
            override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
        }

    private val fakePlatform =
        object : MpvPlatform {
            override val isMobile: Boolean = false
            override val pathListSeparator: Char = ':'

            override fun baseOptions(): List<Pair<String, String>> = listOf("vo" to "gpu-next")
        }

    private val fakeShaderLibrary =
        object : ShaderLibrary {
            override val names: List<String> = listOf("Anime4K_Restore_CNN_M")

            override fun resolve(
                name: String,
                strength: Float,
            ): String = "/shaders/$name.glsl"
        }

    private class TestableMpvPlayer(
        dispatchers: AppDispatchers,
        platform: MpvPlatform,
        library: ShaderLibrary,
    ) : MpvZenithPlayer(
            appDispatchers = dispatchers,
            playerSettings = null,
            platform = platform,
            shaderLibrary = library,
        ) {
        fun attach(engine: FakeMpvEngine) = attachEngine(engine)

        fun detach() = detachEngine()
    }

    @Test
    fun playbackControls_sendCorrectPropertiesAndCommands() {
        val player = TestableMpvPlayer(testDispatchers, fakePlatform, fakeShaderLibrary)
        val engine = FakeMpvEngine()
        player.attach(engine)

        player.play()
        assertEquals("no", engine.properties["pause"])

        player.pause()
        assertEquals("yes", engine.properties["pause"])

        player.seekTo(12000L)
        assertTrue(engine.commands.any { it == listOf("seek", "12.0", "absolute") })

        player.setPlaybackSpeed(1.25f)
        assertEquals("1.25", engine.properties["speed"])

        player.setAspectRatio(AspectRatioMode.ZOOM)
        assertEquals("1.0", engine.properties["panscan"])

        player.setAspectRatio(AspectRatioMode.FIT)
        assertEquals("0.0", engine.properties["panscan"])
    }

    @Test
    fun engineHotSwap_replaysMediaAndSavedPosition() {
        val player = TestableMpvPlayer(testDispatchers, fakePlatform, fakeShaderLibrary)
        val engine1 = FakeMpvEngine()
        player.attach(engine1)

        player.setMediaUrl("https://example.com/video.mp4", mapOf("User-Agent" to "ZenithTest"), 10000L)
        assertEquals("https://example.com/video.mp4", engine1.commands.firstOrNull { it.firstOrNull() == "loadfile" }?.getOrNull(1))

        // Position moves during playback
        engine1.emit("time-pos", 45.0)
        assertEquals(45000L, player.currentPosition.value)

        // Detach engine1 (e.g. desktop window resize / recreation)
        player.detach()
        assertTrue(engine1.released)

        // Attach fresh engine2
        val engine2 = FakeMpvEngine()
        player.attach(engine2)

        // Engine2 should automatically receive media replay with preserved position
        assertEquals("45.0", engine2.properties["start"])
        assertEquals("https://example.com/video.mp4", engine2.commands.firstOrNull { it.firstOrNull() == "loadfile" }?.getOrNull(1))
    }

    @Test
    fun subtitlesAndTracks_updateStateAndEngine() {
        val player = TestableMpvPlayer(testDispatchers, fakePlatform, fakeShaderLibrary)
        val engine = FakeMpvEngine()
        player.attach(engine)

        player.setSubtitleScale(1.3f)
        assertEquals("1.3", engine.properties["sub-scale"])
        assertEquals(1.3f, player.subtitleScale.value)

        player.setSubtitleDelay(0.5)
        assertEquals("0.5", engine.properties["sub-delay"])
        assertEquals(0.5, player.subtitleDelay.value)

        player.addExternalSubtitleTrack("https://subs.org/sub.srt", "Russian Subs")
        assertTrue(engine.commands.any { it == listOf("sub-add", "https://subs.org/sub.srt", "auto", "Russian Subs") })
    }

    @Test
    fun extractEdgeColors_computesCorrectBorderAverages() {
        val player = TestableMpvPlayer(testDispatchers, fakePlatform, fakeShaderLibrary)
        val frame =
            object : AmbientFrame {
                override val width: Int = 2
                override val height: Int = 2

                // Pixel layout:
                // (0,0) Red: 0x00FF0000, (1,0) Green: 0x0000FF00
                // (0,1) Blue: 0x000000FF, (1,1) White: 0x00FFFFFF
                override fun getRgb(
                    x: Int,
                    y: Int,
                ): Int =
                    when {
                        x == 0 && y == 0 -> 0x00FF0000
                        x == 1 && y == 0 -> 0x0000FF00
                        x == 0 && y == 1 -> 0x000000FF
                        else -> 0x00FFFFFF
                    }
            }

        val colors = player.extractEdgeColors(frame)
        assertEquals(4, colors.size)
        // Top edge: avg of (255,0,0) and (0,255,0) -> (127, 127, 0)
        assertEquals(127, (colors[0].red * 255).toInt())
        assertEquals(127, (colors[0].green * 255).toInt())
        assertEquals(0, (colors[0].blue * 255).toInt())
    }

    @Test
    fun fakeEngine_rejectsCallsAfterReleaseWithoutCrashing() {
        val engine = FakeMpvEngine()
        engine.release()
        assertTrue(engine.released)

        val propRes = engine.setProperty("pause", "yes")
        assertTrue(propRes.isLeft())
        assertEquals(MpvError.EngineClosed, propRes.leftOrNull())

        val cmdRes = engine.command("stop")
        assertTrue(cmdRes.isLeft())
        assertEquals(MpvError.EngineClosed, cmdRes.leftOrNull())
    }

    @Test
    fun endFileError_doesNotTriggerEndedState_andSurfacesPlaybackError() {
        val player = TestableMpvPlayer(testDispatchers, fakePlatform, fakeShaderLibrary)
        val engine = FakeMpvEngine()
        player.attach(engine)

        engine.emitStartFile()
        engine.emitEndFile(MpvEndFileReason.ERROR, MpvError(-13, "loading failed", "end-file"))

        assertEquals(PlaybackState.IDLE, player.playbackState.value)
        assertFalse(player.isPlaying.value)
        assertEquals("loading failed", player.playbackError.value)

        player.clearPlaybackError()
        assertNull(player.playbackError.value)
    }

    @Test
    fun endFileStop_doesNotTriggerEndedOrError() {
        val player = TestableMpvPlayer(testDispatchers, fakePlatform, fakeShaderLibrary)
        val engine = FakeMpvEngine()
        player.attach(engine)

        engine.emitFileLoaded()
        assertEquals(PlaybackState.READY, player.playbackState.value)

        engine.emitEndFile(MpvEndFileReason.STOP)
        assertEquals(PlaybackState.IDLE, player.playbackState.value)
        assertNull(player.playbackError.value)
    }

    @Test
    fun logMessages_andDisplayVideoSize_areTracked() {
        val player = TestableMpvPlayer(testDispatchers, fakePlatform, fakeShaderLibrary)
        val engine = FakeMpvEngine()
        player.attach(engine)

        engine.emit("width", 1920L)
        engine.emit("height", 1080L)
        assertEquals(1920 to 1080, player.videoSize.value)

        engine.emit("dwidth", 2560L)
        engine.emit("dheight", 1080L)
        assertEquals(2560 to 1080, player.videoSize.value)

        engine.emitLog("ffmpeg", MpvLogLevel.WARN, "Seek warning")
        assertEquals(1, player.recentLogs.value.size)
        assertEquals(
            "Seek warning",
            player.recentLogs.value
                .first()
                .text
        )
    }

    @Test
    fun stop_resetsStateWhileKeepingPlayerReusable() {
        val player = TestableMpvPlayer(testDispatchers, fakePlatform, fakeShaderLibrary)
        val engine = FakeMpvEngine()
        player.attach(engine)

        player.setMediaUrl("https://example.com/ep1.mp4", emptyMap(), 5000L)
        engine.emit("duration", 100.0)
        engine.emitFileLoaded()
        assertEquals(PlaybackState.READY, player.playbackState.value)

        player.stop()
        assertFalse(player.isReleased)
        assertEquals(PlaybackState.IDLE, player.playbackState.value)
        assertEquals(0L, player.currentPosition.value)
        assertEquals(0L, player.duration.value)
        assertTrue(engine.commands.any { it == listOf("stop") })

        player.setMediaUrl("https://example.com/ep2.mp4", emptyMap(), 0L)
        assertTrue(engine.commands.any { it == listOf("loadfile", "https://example.com/ep2.mp4") })
    }

    @Test
    fun coldStartSettings_replayHdrAudioAndInterpolationOnAttach() {
        val player = TestableMpvPlayer(testDispatchers, fakePlatform, fakeShaderLibrary)

        // Configure before engine is attached (cold start scenario)
        player.updateShaderOptions(anime4kStrength = 1.0f, hdrExposure = 1.25f, hdrContrast = 1.2f)
        player.updateVolumeNormalization(enabled = true)
        player.updateMpvAntiRinging(enabled = true)
        player.updateInterpolation(
            engine = com.pilldev.zenith.domain.model.InterpolationEngine.MPV_TEMPORAL,
        )

        val engine = FakeMpvEngine()
        player.attach(engine)

        assertEquals("162", engine.properties["target-peak"])
        assertEquals("0.4", engine.properties["hdr-contrast-recovery"])
        assertEquals("0.7", engine.properties["scale-antiring"])
        assertEquals("display-resample", engine.properties["video-sync"])
        assertEquals("yes", engine.properties["interpolation"])
        assertTrue(engine.properties["af"]?.contains("acompressor") == true)
    }
}
