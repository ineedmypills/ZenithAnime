package com.pilldev.zenith.feature.player.diagnostics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShaderPipelineMatrixTesterTest {
    private val allKnownShaderKeys = setOf(
        "AMD_CAS",
        "Ani4Kv2_ArtCNN_C4F16_i2_CMP",
        "Ani4Kv2_ArtCNN_C4F32_i2_CMP",
        "Ani4Kv2_ArtCNN_R8F64_i2_CMP",
        "Ani4Kv2_ArtCNN_R16F96_i2_CMP",
        "Anime4K-Ultra",
        "Anime4K-Ultra_DbH",
        "Anime4K-Ultra_DbH_Sharp",
        "Anime4K-Ultra_DbL",
        "Anime4K-Ultra_DbM",
        "Anime4K-Ultra_SSh",
        "Anime4K-Ultra_Sh",
        "Anime4K_3DGraphics_AA_Upscale_x2_US",
        "Anime4K_3DGraphics_Upscale_x2_US",
        "Anime4K_AutoDownscalePre_x2",
        "Anime4K_AutoDownscalePre_x4",
        "Anime4K_Clamp_Highlights",
        "Anime4K_Darken_Fast",
        "Anime4K_Darken_HQ",
        "Anime4K_Darken_VeryFast",
        "Anime4K_Deblur_DoG",
        "Anime4K_Deblur_Original",
        "Anime4K_Denoise_Bilateral_Mean",
        "Anime4K_Denoise_Bilateral_Median",
        "Anime4K_Denoise_Bilateral_Mode",
        "Anime4K_Restore_CNN_L",
        "Anime4K_Restore_CNN_M",
        "Anime4K_Restore_CNN_S",
        "Anime4K_Restore_CNN_Soft_L",
        "Anime4K_Restore_CNN_Soft_M",
        "Anime4K_Restore_CNN_Soft_S",
        "Anime4K_Restore_CNN_Soft_UL",
        "Anime4K_Restore_CNN_Soft_VL",
        "Anime4K_Restore_CNN_UL",
        "Anime4K_Restore_CNN_VL",
        "Anime4K_Restore_GAN_UL",
        "Anime4K_Restore_GAN_UUL",
        "Anime4K_Thin_Fast",
        "Anime4K_Thin_HQ",
        "Anime4K_Thin_VeryFast",
        "Anime4K_Upscale_CNN_x2_L",
        "Anime4K_Upscale_CNN_x2_M",
        "Anime4K_Upscale_CNN_x2_S",
        "Anime4K_Upscale_CNN_x2_UL",
        "Anime4K_Upscale_CNN_x2_VL",
        "Anime4K_Upscale_Deblur_DoG_x2",
        "Anime4K_Upscale_Deblur_Original_x2",
        "Anime4K_Upscale_Denoise_CNN_x2_L",
        "Anime4K_Upscale_Denoise_CNN_x2_M",
        "Anime4K_Upscale_Denoise_CNN_x2_S",
        "Anime4K_Upscale_Denoise_CNN_x2_UL",
        "Anime4K_Upscale_Denoise_CNN_x2_VL",
        "Anime4K_Upscale_DoG_x2",
        "Anime4K_Upscale_DTD_x2",
        "Anime4K_Upscale_GAN_x2_M",
        "Anime4K_Upscale_GAN_x2_S",
        "Anime4K_Upscale_GAN_x3_L",
        "Anime4K_Upscale_GAN_x3_VL",
        "Anime4K_Upscale_GAN_x4_UL",
        "Anime4K_Upscale_GAN_x4_UUL",
        "Anime4K_Upscale_Original_x2",
        "Compact_Pre_Upscale_2x",
        "Standard_Pre_Upscale_2x",
        "Ultra_Pre_Upscale_2x",
        "KrigBilateral",
        "RAVU_Lite_r3",
    )

    @Test
    fun `testPipelineMatrix passes all combinations when all shaders are present`() {
        val result = ShaderPipelineMatrixTester.testPipelineMatrix(
            availableShaderKeys = allKnownShaderKeys,
            isMobilePlatform = false,
        )

        assertTrue(result.totalCombinationsTested > 0)
        assertEquals(0, result.failedCombinations)
        assertEquals(result.totalCombinationsTested, result.successfulCombinations)
        assertTrue(result.errors.isEmpty())
        assertTrue(result.logs.isNotEmpty())
    }

    @Test
    fun `testPipelineMatrix detects missing shader keys in pipeline`() {
        val incompleteShaderKeys = setOf("Anime4K_Clamp_Highlights")
        val result = ShaderPipelineMatrixTester.testPipelineMatrix(
            availableShaderKeys = incompleteShaderKeys,
            isMobilePlatform = false,
        )

        assertTrue(result.failedCombinations > 0)
        assertTrue(result.errors.isNotEmpty())
    }
}
