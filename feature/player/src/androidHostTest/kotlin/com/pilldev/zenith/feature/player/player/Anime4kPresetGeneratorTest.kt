package com.pilldev.zenith.feature.player.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Anime4kPresetGeneratorTest {
    @Test
    fun generateShaders_whenPresetDisabledOrMediacodec_returnsEmptyList() {
        val disabledShaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "Выкл",
                presetMode = "Легко",
                darken = false,
                thin = false,
                deblur = false,
                isDirectMediaCodec = true,
            )
        assertTrue(disabledShaders.isEmpty())

        val hwDirectShaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "Чёткость",
                presetMode = "Легко",
                darken = false,
                thin = false,
                deblur = false,
                isDirectMediaCodec = true,
            )
        assertTrue(hwDirectShaders.isEmpty())
    }

    @Test
    fun generateShaders_whenClarityPresetWithCopyDecoder_generatesAnime4kPipeline() {
        val shaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "Чёткость",
                presetMode = "Оптимально",
                darken = true,
                thin = true,
                deblur = true,
                isDirectMediaCodec = false,
            )

        assertEquals("Anime4K_Clamp_Highlights", shaders[0])
        assertTrue(shaders.contains("Anime4K_Restore_CNN_S"))
        assertTrue(shaders.contains("Anime4K_Upscale_CNN_x2_S"))
        assertTrue(shaders.contains("Anime4K_AutoDownscalePre_x2"))
        assertTrue(shaders.contains("Anime4K_Deblur_DoG"))
        assertTrue(shaders.contains("Anime4K_Darken_Fast"))
        assertTrue(shaders.contains("Anime4K_Thin_Fast"))
    }

    @Test
    fun generateShaders_whenArtCNNPreset_generatesArtCnnShader() {
        val shaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "ArtCNN",
                presetMode = "Оптимально",
                darken = false,
                thin = false,
                deblur = false,
                isDirectMediaCodec = false,
            )

        assertTrue(shaders.contains("Anime4K_Clamp_Highlights"))
        assertTrue(shaders.contains("Ani4Kv2_ArtCNN_C4F16_i2_CMP") || shaders.contains("Ani4Kv2_ArtCNN_C4F32_i2_CMP"))
    }

    @Test
    fun thermalMonitor_shouldThrottleAnime4K_whenHeadroomExceedsThreshold() {
        assertFalse(ThermalMonitor.shouldThrottleAnime4K(0.50f))
        assertFalse(ThermalMonitor.shouldThrottleAnime4K(0.80f))
        assertTrue(ThermalMonitor.shouldThrottleAnime4K(0.85f))
        assertTrue(ThermalMonitor.shouldThrottleAnime4K(1.00f))
    }
}
