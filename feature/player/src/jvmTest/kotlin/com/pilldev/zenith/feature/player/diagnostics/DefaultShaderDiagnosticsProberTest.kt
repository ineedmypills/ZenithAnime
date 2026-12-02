package com.pilldev.zenith.feature.player.diagnostics

import com.pilldev.zenith.domain.model.DiagnosticCategory
import com.pilldev.zenith.domain.model.PlaybackStatus
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultShaderDiagnosticsProberTest {
    private val fileSystem = FileSystem.SYSTEM
    private val tempDir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "zenith_prober_test_${kotlin.random.Random.nextLong()}"

    @BeforeTest
    fun setUp() {
        fileSystem.createDirectories(tempDir)
    }

    @AfterTest
    fun tearDown() {
        fileSystem.deleteRecursively(tempDir)
    }

    @Test
    fun `probeShaders completes all categories and builds detailed developer logs`() =
        runTest {
            val shaderPath = tempDir / "AMD_CAS.glsl"
            val appliedPath = tempDir / "AMD_CAS_applied.glsl"
            val shaderContent =
                """
                //!DESC AMD FidelityFX CAS
                //!HOOK MAIN
                //!BIND HOOKED
                #define SHARPENING 0.0
                vec4 hook() { return vec4(1.0); }
                """.trimIndent()
            val appliedContent =
                """
                //!DESC AMD FidelityFX CAS
                //!HOOK MAIN
                //!BIND HOOKED
                #define SHARPENING 0.333
                vec4 hook() { return vec4(1.0); }
                """.trimIndent()

            fileSystem.write(shaderPath) { writeUtf8(shaderContent) }
            fileSystem.write(appliedPath) { writeUtf8(appliedContent) }

            val prober = DefaultShaderDiagnosticsProber(
                shaderMapProvider = { mapOf("AMD_CAS" to shaderPath.toString()) },
                appliedShaderProvider = { name, _ -> if (name == "AMD_CAS") appliedPath.toString() else null },
                isMobilePlatform = false,
                fileSystem = fileSystem,
            )

            val results = prober.probeShaders()

            assertEquals(3, results.size)
            assertTrue(results.all { it.category == DiagnosticCategory.SHADERS })

            val integrityResult = results.first { it.id == "shader_integrity_assets" }
            assertEquals(PlaybackStatus.PLAYING, integrityResult.playbackStatus)
            assertTrue(integrityResult.logs.isNotEmpty())

            val patchingResult = results.first { it.id == "shader_dynamic_patching" }
            assertTrue(patchingResult.logs.isNotEmpty())

            val matrixResult = results.first { it.id == "shader_pipeline_matrix" }
            assertTrue(matrixResult.logs.isNotEmpty())
        }
}
