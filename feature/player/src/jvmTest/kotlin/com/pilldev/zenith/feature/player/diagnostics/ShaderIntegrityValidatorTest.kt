package com.pilldev.zenith.feature.player.diagnostics

import okio.FileSystem
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShaderIntegrityValidatorTest {
    private val fileSystem = FileSystem.SYSTEM
    private val tempDir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "zenith_shader_test_${kotlin.random.Random.nextLong()}"

    @BeforeTest
    fun setUp() {
        fileSystem.createDirectories(tempDir)
    }

    @AfterTest
    fun tearDown() {
        fileSystem.deleteRecursively(tempDir)
    }

    @Test
    fun `validateShader returns valid info for well-formed GLSL hook`() {
        val shaderPath = tempDir / "test_hook.glsl"
        val content =
            """
            //!DESC Test Upscaler Pass
            //!HOOK MAIN
            //!BIND HOOKED
            //!SAVE LUMA
            precision mediump float;
            vec4 hook() {
                return vec4(1.0);
            }
            """.trimIndent()
        fileSystem.write(shaderPath) {
            writeUtf8(content)
        }

        val info = ShaderIntegrityValidator.validateShader("test_hook", shaderPath.toString(), fileSystem)

        assertTrue(info.isValid)
        assertEquals("test_hook", info.name)
        assertEquals(listOf("MAIN"), info.hooks)
        assertEquals(listOf("HOOKED"), info.binds)
        assertEquals(listOf("LUMA"), info.saves)
        assertEquals(listOf("Test Upscaler Pass"), info.descriptions)
        assertTrue(info.hasHookFunction)
        assertTrue(info.isSyntaxBalanced)
        assertTrue(info.hasPrecisionSpecifier)
        assertTrue(info.sha256.isNotBlank())
        assertTrue(info.sizeBytes > 0)
        assertEquals(8, info.lineCount)
        assertTrue(info.errors.isEmpty())
    }

    @Test
    fun `validateShader catches missing file error`() {
        val info = ShaderIntegrityValidator.validateShader("missing", (tempDir / "non_existent.glsl").toString(), fileSystem)

        assertFalse(info.isValid)
        assertEquals("N/A", info.sha256)
        assertTrue(info.errors.any { it.contains("не найден") })
    }

    @Test
    fun `validateShader catches unbalanced braces and missing hooks`() {
        val shaderPath = tempDir / "invalid.glsl"
        val content =
            """
            vec4 hook() {
                if (true) {
                    return vec4(1.0);
            // Missing closing brace
            """.trimIndent()
        fileSystem.write(shaderPath) {
            writeUtf8(content)
        }

        val info = ShaderIntegrityValidator.validateShader("invalid", shaderPath.toString(), fileSystem)

        assertFalse(info.isValid)
        assertFalse(info.isSyntaxBalanced)
        assertTrue(info.errors.any { it.contains("фигурные скобки") })
        assertTrue(info.errors.any { it.contains("//!HOOK") })
    }
}
