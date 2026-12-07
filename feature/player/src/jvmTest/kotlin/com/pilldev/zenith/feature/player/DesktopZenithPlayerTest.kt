package com.pilldev.zenith.feature.player

import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.feature.player.player.DesktopZenithPlayer
import com.pilldev.zenith.feature.player.player.PlaybackState
import com.pilldev.zenith.feature.player.player.VideoEnhancerPipelineBuilder
import com.pilldev.zenith.feature.player.player.mpv.FakeMpvEngine
import com.pilldev.zenith.feature.player.player.mpv.MpvDetector
import com.pilldev.zenith.feature.player.player.mpv.MpvTrackParser
import com.pilldev.zenith.feature.player.player.mpv.SkikoMpvRenderer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DesktopZenithPlayerTest {
    private val testDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = Dispatchers.Unconfined
            override val io: CoroutineDispatcher = Dispatchers.Unconfined
            override val default: CoroutineDispatcher = Dispatchers.Unconfined
            override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
        }

    @Test
    fun testMpvDetectorReturnsValidGuide() {
        val guide = MpvDetector.getGuide()
        assertNotNull(guide)
        assertTrue(guide.osName.isNotBlank())
        assertTrue(guide.installCommand.isNotBlank())
        assertTrue(guide.manualInstructions.isNotBlank())
    }

    @Test
    fun testTrackParsing() {
        val trackJson =
            """
            [
              {"id": 1, "type": "video", "selected": true},
              {"id": 1, "type": "audio", "title": "Japanese", "lang": "ja", "selected": true},
              {"id": 2, "type": "audio", "title": "Russian Crunchyroll", "lang": "ru", "selected": false},
              {"id": 1, "type": "sub", "title": "Full Subtitles", "lang": "ru", "selected": true}
            ]
            """.trimIndent()

        val tracks = MpvTrackParser.parse(trackJson)
        val audio = tracks.audio
        val subs = tracks.subtitles
        assertEquals(2, audio.size)
        assertEquals(1, subs.size)

        assertEquals("Japanese", audio[0].name)
        assertTrue(audio[0].isSelected)
        assertEquals("Russian Crunchyroll", audio[1].name)
        assertFalse(audio[1].isSelected)

        assertEquals("Full Subtitles", subs[0].name)
        assertTrue(subs[0].isSelected)
    }

    @Test
    fun testShaderPresetBuilding() {
        val shaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "Mode A",
                presetMode = "HQ",
                krigBilateral = true,
                casSharpen = true,
            )

        assertTrue(shaders.isNotEmpty())
        assertTrue(shaders.contains("KrigBilateral"))
        assertTrue(shaders.contains("Anime4K_Clamp_Highlights"))
        assertTrue(shaders.contains("Anime4K_Restore_CNN_VL"))
        assertTrue(shaders.contains("Anime4K_Upscale_CNN_x2_M"))
        assertTrue(shaders.contains("AMD_CAS"))
    }

    @Test
    fun testPlayerInitialState() {
        val player = DesktopZenithPlayer(testDispatchers)
        assertEquals(0L, player.currentPosition.value)
        assertEquals(0L, player.duration.value)
        assertFalse(player.isPlaying.value)
        assertFalse(player.isBuffering.value)
        assertEquals(1.0f, player.playbackSpeed.value)
        assertEquals(PlaybackState.IDLE, player.playbackState.value)
        assertNotNull(player.mpvGuide.value)
        assertEquals(100, player.volume.value)
        assertFalse(player.isMuted.value)
    }

    @Test
    fun testVolumeAndMuteControls() {
        val player = DesktopZenithPlayer(testDispatchers)
        player.setVolume(75)
        assertEquals(75, player.volume.value)

        player.setVolume(120)
        assertEquals(100, player.volume.value)

        player.setVolume(-10)
        assertEquals(0, player.volume.value)

        player.toggleMute()
        assertTrue(player.isMuted.value)

        player.toggleMute()
        assertFalse(player.isMuted.value)
    }

    @Test
    fun testPlayerEventCallbacks() {
        val player = DesktopZenithPlayer(testDispatchers)
        val engine = FakeMpvEngine()
        player.attachEngine(engine)

        engine.emit("time-pos", 42.0)
        assertEquals(42000L, player.currentPosition.value)

        engine.emit("duration", 1420.0)
        assertEquals(1420000L, player.duration.value)

        engine.emit("speed", 1.5)
        assertEquals(1.5f, player.playbackSpeed.value)

        engine.emit("pause", false)
        assertTrue(player.isPlaying.value)

        engine.emit("paused-for-cache", true)
        assertTrue(player.isBuffering.value)
        assertEquals(PlaybackState.BUFFERING, player.playbackState.value)

        engine.emitFileLoaded()
        assertTrue(player.isPlaying.value)
        assertFalse(player.isBuffering.value)
        assertEquals(PlaybackState.READY, player.playbackState.value)

        engine.emit("eof-reached", true)
        assertFalse(player.isPlaying.value)
        assertEquals(PlaybackState.ENDED, player.playbackState.value)
    }

    @Test
    fun testAttachCanvasDoesNotCreateEngineWhenUndisplayable() {
        val player = DesktopZenithPlayer(testDispatchers)
        val canvas = java.awt.Canvas()
        assertFalse(canvas.isDisplayable)
        player.attachCanvas(canvas)
        // Since canvas is not displayable, no engine with wid=0 should be attached
        assertEquals(PlaybackState.IDLE, player.playbackState.value)
        assertFalse(player.isPlaying.value)
    }

    @Test
    fun testAttachRendererActivatesTieredRenderApiWhenMpvInstalled() {
        if (!MpvDetector.getGuide(forceRefresh = true).isInstalled) return
        val player = DesktopZenithPlayer(testDispatchers)
        try {
            var redrawCount = 0
            val attached = player.attachRenderer { redrawCount++ }
            assertTrue(attached, "Expected attachRenderer to succeed when libmpv is installed")
            assertTrue(player.isRenderApiActive.value)
            assertTrue(
                player.mpvRenderer.renderTier.value in
                    setOf(SkikoMpvRenderer.RenderTier.OPENGL, SkikoMpvRenderer.RenderTier.SOFTWARE),
            )
        } finally {
            player.release()
        }
    }
}
