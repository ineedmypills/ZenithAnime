package com.pilldev.zenith.feature.player.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VideoEnhancerPipelineBuilderTest {
    @Test
    fun testQualitySuffixMapping() {
        assertEquals(Anime4kPassSizes("S", "S"), VideoEnhancerPipelineBuilder.mapPassSizes("Энергосбережение"))
        assertEquals(Anime4kPassSizes("S", "S"), VideoEnhancerPipelineBuilder.mapPassSizes("Легко"))
        assertEquals(Anime4kPassSizes("M", "S"), VideoEnhancerPipelineBuilder.mapPassSizes("Оптимально"))
        assertEquals(Anime4kPassSizes("L", "M"), VideoEnhancerPipelineBuilder.mapPassSizes("Высокое"))
        assertEquals(Anime4kPassSizes("VL", "M"), VideoEnhancerPipelineBuilder.mapPassSizes("Максимум"))
        assertEquals(Anime4kPassSizes("VL", "M"), VideoEnhancerPipelineBuilder.mapPassSizes("HQ"))
        assertEquals("M", VideoEnhancerPipelineBuilder.mapQualitySuffix("Unknown"))
    }

    @Test
    fun testDirectMediaCodecReturnsEmptyPipeline() {
        val shaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "ArtCNN",
                presetMode = "Максимум",
                isDirectMediaCodec = true,
                krigBilateral = true,
                casSharpen = true,
            )
        assertTrue(shaders.isEmpty())
    }

    @Test
    fun testArtCnnMobileUsesC4F16ByDefault() {
        val mobileShaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "ArtCNN",
                presetMode = "Оптимально",
                isMobilePlatform = true,
            )
        assertTrue(mobileShaders.contains("Ani4Kv2_ArtCNN_C4F16_i2_CMP"))
        assertFalse(mobileShaders.contains("Ani4Kv2_ArtCNN_C4F32_i2_CMP"))

        val desktopHighShaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "ArtCNN",
                presetMode = "Высокое",
                isMobilePlatform = false,
            )
        assertTrue(desktopHighShaders.contains("Ani4Kv2_ArtCNN_C4F32_i2_CMP"))
        assertFalse(desktopHighShaders.contains("Ani4Kv2_ArtCNN_C4F16_i2_CMP"))
    }

    @Test
    fun testArtCnnExplicitModelSelection() {
        val c4f16Shaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "ArtCNN",
                presetMode = "C4F16 (Mobile Fast)",
                isMobilePlatform = false,
            )
        assertTrue(c4f16Shaders.contains("Ani4Kv2_ArtCNN_C4F16_i2_CMP"))
        assertFalse(c4f16Shaders.contains("Ani4Kv2_ArtCNN_C4F32_i2_CMP"))

        val c4f32Shaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "ArtCNN",
                presetMode = "C4F32 (HQ Master)",
                isMobilePlatform = true,
            )
        assertTrue(c4f32Shaders.contains("Ani4Kv2_ArtCNN_C4F32_i2_CMP"))
        assertFalse(c4f32Shaders.contains("Ani4Kv2_ArtCNN_C4F16_i2_CMP"))
    }

    @Test
    fun testPipelineLayerOrderAndCanonicalTwoStageChain() {
        val shaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "Чёткость",
                presetMode = "Максимум",
                krigBilateral = true,
                casSharpen = true,
            )

        assertEquals(
            listOf(
                "KrigBilateral",
                "Anime4K_Clamp_Highlights",
                "Anime4K_Restore_CNN_VL",
                "Anime4K_Upscale_CNN_x2_VL",
                "Anime4K_AutoDownscalePre_x2",
                "Anime4K_AutoDownscalePre_x4",
                "Anime4K_Upscale_CNN_x2_M",
                "AMD_CAS",
            ),
            shaders,
        )
    }

    @Test
    fun test4kVideoBypassEliminatesUpscalePasses() {
        val shaders4k =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "Чёткость",
                presetMode = "Максимум",
                is4kVideo = true,
            )
        assertTrue(shaders4k.contains("Anime4K_Restore_CNN_VL"))
        assertFalse(shaders4k.contains("Anime4K_Upscale_CNN_x2_VL"))
        assertFalse(shaders4k.contains("Anime4K_AutoDownscalePre_x2"))
        assertFalse(shaders4k.contains("Anime4K_AutoDownscalePre_x4"))
    }

    @Test
    fun testRavuAnd4kModeCDenoise() {
        val ravu = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "RAVU", presetMode = "Оптимально")
        assertEquals(listOf("RAVU_Lite_r3", "Anime4K_AutoDownscalePre_x2"), ravu)

        val modeC4k = VideoEnhancerPipelineBuilder.buildPipeline(
            presetType = "Очистка",
            presetMode = "Оптимально",
            is4kVideo = true,
        )
        assertTrue(modeC4k.contains("Anime4K_Denoise_Bilateral_Mode"))
        assertFalse(modeC4k.contains("Anime4K_Upscale_Denoise_CNN_x2_M"))
    }

    @Test
    fun testAnime4kComplexChainPresets() {
        val aPlusA = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "Чёткость+", presetMode = "Оптимально")
        assertEquals(2, aPlusA.count { it.startsWith("Anime4K_Restore_CNN_") })

        val bPlusB = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "Баланс+", presetMode = "Оптимально")
        assertEquals(2, bPlusB.count { it.startsWith("Anime4K_Restore_CNN_Soft_") })

        val restore = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "Восстановление", presetMode = "Оптимально")
        assertTrue(restore.contains("Anime4K_Upscale_Denoise_CNN_x2_M"))
        assertTrue(restore.contains("Anime4K_Restore_CNN_S"))
    }

    @Test
    fun testAnime4kUltraPresetsAndFallback() {
        val defaultUltra = VideoEnhancerPipelineBuilder.buildPipeline(
            presetType = "Anime4K-Ultra",
            presetMode = "Оптимально",
        )
        assertEquals(listOf("Anime4K-Ultra_DbM"), defaultUltra)

        val dbhSharp = VideoEnhancerPipelineBuilder.buildPipeline(
            presetType = "Anime4K-Ultra",
            presetMode = "Anime4K-Ultra DbH Sharp",
            krigBilateral = true,
            casSharpen = true,
        )
        assertEquals(listOf("KrigBilateral", "Anime4K-Ultra_DbH_Sharp", "AMD_CAS"), dbhSharp)

        val baseDirect = VideoEnhancerPipelineBuilder.buildPipeline(
            presetType = "Anime4K-Ultra Base",
            presetMode = "Легко",
        )
        assertEquals(listOf("Anime4K-Ultra"), baseDirect)
    }

    @Test
    fun testAnime4kUltraBundledShadersPassIntegrityValidator() {
        val shaderDir = java.io.File("src/commonMain/resources/shaders")
        assertTrue(shaderDir.isDirectory, "Expected shader directory at ${shaderDir.absolutePath}")
        for (preset in com.pilldev.zenith.domain.model.Anime4kUltraPreset.entries) {
            val file = java.io.File(shaderDir, "${preset.shaderKey}.glsl")
            val info = com.pilldev.zenith.feature.player.diagnostics.ShaderIntegrityValidator.validateShader(
                name = preset.shaderKey,
                filePath = file.absolutePath,
            )
            assertTrue(info.isValid, "Shader ${preset.shaderKey}.glsl failed integrity check: ${info.errors}")
        }
    }
}
