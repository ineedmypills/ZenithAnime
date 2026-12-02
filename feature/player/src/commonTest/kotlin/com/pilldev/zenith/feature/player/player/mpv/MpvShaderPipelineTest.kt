package com.pilldev.zenith.feature.player.player.mpv

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MpvShaderPipelineTest {
    private val testDispatcher = StandardTestDispatcher()
    private val scope = TestScope(testDispatcher)

    private val fakePlatform =
        object : MpvPlatform {
            override val isMobile: Boolean = false
            override val isGpuNext: Boolean = true
            override val pathListSeparator: Char = ';'

            override fun baseOptions(): List<Pair<String, String>> = listOf("vo" to "gpu-next")

            override fun isShaderPipelineBlocked(
                shaders: List<String>,
                videoWidth: Int,
                videoHeight: Int,
            ): Boolean = videoHeight > 1080
        }

    private val fakeLibrary =
        object : ShaderLibrary {
            override val names: List<String> = listOf("KrigBilateral", "AMD_CAS", "Anime4K_Clamp_Highlights")

            override fun resolve(
                name: String,
                strength: Float,
            ): String = "C:\\Users\\zenith\\.zenith\\shaders\\$name.glsl"
        }

    @Test
    fun apply_appliesShadersUsingNormalizedChangeListCommands() {
        val engine = FakeMpvEngine()
        var activeShaders: List<String>? = null
        var isBlocked: Boolean? = null

        val pipeline =
            MpvShaderPipeline(
                platform = fakePlatform,
                library = fakeLibrary,
                scope = scope,
                ioDispatcher = testDispatcher,
                onBlockedChanged = { isBlocked = it },
                onActiveChanged = { activeShaders = it },
            )

        pipeline.apply(
            engine = engine,
            shaders = listOf("KrigBilateral", "AMD_CAS"),
            strength = 1.0f,
            videoWidth = 1920,
            videoHeight = 1080,
        )
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(isBlocked == true)
        assertEquals(listOf("KrigBilateral", "AMD_CAS"), activeShaders)

        // Check that commands were issued with normalized forward slashes
        val clearCmd = engine.commands.find { it == listOf("change-list", "glsl-shaders", "clr", "") }
        assertTrue(clearCmd != null, "Must clear shaders before appending")

        val appended = engine.commands.filter { it.size >= 4 && it[0] == "change-list" && it[1] == "glsl-shaders" && it[2] == "append" }
        assertEquals(2, appended.size)
        assertEquals("C:/Users/zenith/.zenith/shaders/KrigBilateral.glsl", appended[0][3])
        assertEquals("C:/Users/zenith/.zenith/shaders/AMD_CAS.glsl", appended[1][3])
        assertFalse(appended.any { it[3].contains('\\') }, "Paths must not contain backslashes")
    }

    @Test
    fun apply_whenBlocked_clearsShaders() {
        val engine = FakeMpvEngine()
        var activeShaders: List<String>? = null
        var isBlocked: Boolean? = null

        val pipeline =
            MpvShaderPipeline(
                platform = fakePlatform,
                library = fakeLibrary,
                scope = scope,
                ioDispatcher = testDispatcher,
                onBlockedChanged = { isBlocked = it },
                onActiveChanged = { activeShaders = it },
            )

        pipeline.apply(
            engine = engine,
            shaders = listOf("KrigBilateral"),
            strength = 1.0f,
            videoWidth = 3840,
            videoHeight = 2160,
        )
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(isBlocked == true)
        assertEquals(emptyList(), activeShaders)
        val clearCmd = engine.commands.find { it == listOf("change-list", "glsl-shaders", "clr", "") }
        assertTrue(clearCmd != null)
    }

    @Test
    fun apply_preservesGeometryWithoutSharpen() {
        val engine = FakeMpvEngine()
        engine.properties["brightness"] = "10"
        engine.properties["contrast"] = "5"
        engine.properties["panscan"] = "1.0"

        val pipeline =
            MpvShaderPipeline(
                platform = fakePlatform,
                library = fakeLibrary,
                scope = scope,
                ioDispatcher = testDispatcher,
                onBlockedChanged = {},
                onActiveChanged = {},
            )

        pipeline.apply(
            engine = engine,
            shaders = listOf("AMD_CAS"),
            strength = 1.0f,
            videoWidth = 1280,
            videoHeight = 720,
        )
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("10", engine.properties["brightness"])
        assertEquals("5", engine.properties["contrast"])
        assertEquals("1.0", engine.properties["panscan"])
        assertFalse(engine.properties.containsKey("sharpen"), "sharpen must never be restored on gpu-next")
    }
}
