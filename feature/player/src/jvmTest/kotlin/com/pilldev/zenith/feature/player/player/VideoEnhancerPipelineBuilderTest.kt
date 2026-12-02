package com.pilldev.zenith.feature.player.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VideoEnhancerPipelineBuilderTest {
    @Test
    fun testQualitySuffixMapping() {
        assertEquals("UL", VideoEnhancerPipelineBuilder.mapQualitySuffix("Энергосбережение"))
        assertEquals("UL", VideoEnhancerPipelineBuilder.mapQualitySuffix("UL"))
        assertEquals("VL", VideoEnhancerPipelineBuilder.mapQualitySuffix("Легко"))
        assertEquals("VL", VideoEnhancerPipelineBuilder.mapQualitySuffix("VL"))
        assertEquals("S", VideoEnhancerPipelineBuilder.mapQualitySuffix("Оптимально"))
        assertEquals("S", VideoEnhancerPipelineBuilder.mapQualitySuffix("S"))
        assertEquals("M", VideoEnhancerPipelineBuilder.mapQualitySuffix("Высокое"))
        assertEquals("M", VideoEnhancerPipelineBuilder.mapQualitySuffix("M"))
        assertEquals("L", VideoEnhancerPipelineBuilder.mapQualitySuffix("Максимум"))
        assertEquals("L", VideoEnhancerPipelineBuilder.mapQualitySuffix("HQ"))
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
                darken = true,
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

        val desktopShaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "ArtCNN",
                presetMode = "Оптимально",
                isMobilePlatform = false,
            )
        assertTrue(desktopShaders.contains("Ani4Kv2_ArtCNN_C4F32_i2_CMP"))
        assertFalse(desktopShaders.contains("Ani4Kv2_ArtCNN_C4F16_i2_CMP"))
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
    fun testPipelineLayerOrderInvariant() {
        val shaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "Чёткость",
                presetMode = "Максимум",
                krigBilateral = true,
                darken = true,
                thin = true,
                deblur = true,
                casSharpen = true,
            )

        assertEquals("KrigBilateral", shaders.first())
        assertEquals("Anime4K_Clamp_Highlights", shaders[1])
        assertEquals("Anime4K_Restore_CNN_L", shaders[2])
        assertTrue(shaders.contains("Anime4K_Darken_HQ"))
        assertTrue(shaders.contains("Anime4K_Thin_HQ"))
        assertTrue(shaders.contains("Anime4K_Deblur_DoG"))
        assertEquals("AMD_CAS", shaders.last())
    }

    @Test
    fun test4kVideoBypassEliminatesUpscalePasses() {
        val shaders4k =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "Чёткость",
                presetMode = "Максимум",
                is4kVideo = true,
            )
        assertTrue(shaders4k.contains("Anime4K_Restore_CNN_L"))
        assertFalse(shaders4k.contains("Anime4K_Upscale_CNN_x2_L"))
        assertFalse(shaders4k.contains("Anime4K_AutoDownscalePre_x2"))
        assertFalse(shaders4k.contains("Anime4K_AutoDownscalePre_x4"))
    }

    @Test
    fun testLightProfileUsesFastLinePostFilters() {
        val lightShaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "Выкл",
                presetMode = "Легко",
                darken = true,
                thin = true,
            )
        assertTrue(lightShaders.contains("Anime4K_Darken_Fast"))
        assertTrue(lightShaders.contains("Anime4K_Thin_Fast"))
        assertFalse(lightShaders.contains("Anime4K_Darken_HQ"))
        assertFalse(lightShaders.contains("Anime4K_Thin_HQ"))
    }

    @Test
    fun testHeavyProfileUsesHqLinePostFilters() {
        val heavyShaders =
            VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = "Выкл",
                presetMode = "Максимум",
                darken = true,
                thin = true,
            )
        assertTrue(heavyShaders.contains("Anime4K_Darken_HQ"))
        assertTrue(heavyShaders.contains("Anime4K_Thin_HQ"))
        assertFalse(heavyShaders.contains("Anime4K_Darken_Fast"))
        assertFalse(heavyShaders.contains("Anime4K_Thin_Fast"))
    }

    @Test
    fun testRavuAndGanAnd3dCgiPresets() {
        val ravu = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "RAVU", presetMode = "Оптимально")
        assertTrue(ravu.contains("RAVU_Lite_r3"))

        val gan = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "GAN", presetMode = "Оптимально")
        assertTrue(gan.contains("Anime4K_Restore_GAN_UL"))

        val cgi = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "3D CGI", presetMode = "Оптимально")
        assertTrue(cgi.contains("Anime4K_3DGraphics_AA_Upscale_x2_US"))
    }

    @Test
    fun testGanSubPresets() {
        val ganUul = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "GAN", presetMode = "GAN Restore (UUL)")
        assertTrue(ganUul.contains("Anime4K_Restore_GAN_UUL"))

        val ganX2 = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "GAN", presetMode = "GAN Upscale x2")
        assertTrue(ganX2.contains("Anime4K_Upscale_GAN_x2_S"))

        val ganX3 = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "GAN", presetMode = "GAN Upscale x3")
        assertTrue(ganX3.contains("Anime4K_Upscale_GAN_x3_VL"))

        val ganX4 = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "GAN", presetMode = "GAN Upscale x4")
        assertTrue(ganX4.contains("Anime4K_Upscale_GAN_x4_UL"))

        val ganX2Hq = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "GAN", presetMode = "GAN Upscale x2 (Высокое)")
        assertTrue(ganX2Hq.contains("Anime4K_Upscale_GAN_x2_M"))

        val ganX3Hq = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "GAN", presetMode = "GAN Upscale x3 (Максимум)")
        assertTrue(ganX3Hq.contains("Anime4K_Upscale_GAN_x3_L"))

        val ganX4Hq = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "GAN", presetMode = "GAN Upscale x4 (HQ)")
        assertTrue(ganX4Hq.contains("Anime4K_Upscale_GAN_x4_UUL"))
    }

    @Test
    fun test4kModeCDenoiseAndEnergySaverPostFilters() {
        val modeC4k = VideoEnhancerPipelineBuilder.buildPipeline(
            presetType = "Очистка",
            presetMode = "Оптимально",
            is4kVideo = true,
        )
        assertTrue(modeC4k.contains("Anime4K_Denoise_Bilateral_Mode"))
        assertFalse(modeC4k.contains("Anime4K_Upscale_Denoise_CNN_x2_S"))

        val energySaver = VideoEnhancerPipelineBuilder.buildPipeline(
            presetType = "Выкл",
            presetMode = "Энергосбережение",
            darken = true,
            thin = true,
        )
        assertTrue(energySaver.contains("Anime4K_Darken_VeryFast"))
        assertTrue(energySaver.contains("Anime4K_Thin_VeryFast"))
    }

    @Test
    fun testAnime4kComplexChainPresets() {
        val aPlusA = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "Чёткость+", presetMode = "Оптимально")
        assertEquals(2, aPlusA.count { it.startsWith("Anime4K_Restore_CNN_") })

        val bPlusB = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "Баланс+", presetMode = "Оптимально")
        assertEquals(2, bPlusB.count { it.startsWith("Anime4K_Restore_CNN_Soft_") })

        val restore = VideoEnhancerPipelineBuilder.buildPipeline(presetType = "Восстановление", presetMode = "Оптимально")
        assertTrue(restore.contains("Anime4K_Upscale_Denoise_CNN_x2_S"))
        assertTrue(restore.contains("Anime4K_Restore_CNN_S"))
    }
}
