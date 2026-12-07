package com.pilldev.zenith.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShaderAvailabilityValidatorTest {
    @Test
    fun engineOff_isAlwaysAvailable() {
        val availability = ShaderAvailabilityValidator.checkEngine(
            engine = EnhancerEngine.OFF,
            decoderType = "mediacodec",
            useGpuNext = false,
            useVulkan = false,
            isVulkanHardwareSupported = false,
        )
        assertTrue(availability.isAvailable)
        assertNull(availability.reason)
        assertEquals("off", EnhancerEngine.OFF.rawId)
    }

    @Test
    fun nonOffEngines_areUnavailableOnMediaCodec() {
        val nonOffEngines = listOf(
            EnhancerEngine.ANIME4K,
            EnhancerEngine.ANIME4K_ULTRA,
            EnhancerEngine.ART_CNN,
            EnhancerEngine.RAVU,
        )

        for (engine in nonOffEngines) {
            val availability = ShaderAvailabilityValidator.checkEngine(
                engine = engine,
                decoderType = "mediacodec",
                useGpuNext = true,
                useVulkan = true,
                isVulkanHardwareSupported = true,
            )
            assertFalse(availability.isAvailable, "Engine $engine should be unavailable on MediaCodec")
            assertEquals(ShaderUnavailabilityReason.MEDIACODEC_DIRECT_WITH_HINT, availability.reason)
        }
    }

    @Test
    fun anime4kEngine_isAvailableOnNonMediaCodec() {
        val availability = ShaderAvailabilityValidator.checkEngine(
            engine = EnhancerEngine.ANIME4K,
            decoderType = "mediacodec-copy",
            useGpuNext = false,
            useVulkan = false,
            isVulkanHardwareSupported = false,
        )
        assertTrue(availability.isAvailable)
        assertNull(availability.reason)
    }

    @Test
    fun artCnnEngine_requiresVulkanHardwareSupport() {
        val availability = ShaderAvailabilityValidator.checkEngine(
            engine = EnhancerEngine.ART_CNN,
            decoderType = "mediacodec-copy",
            useGpuNext = true,
            useVulkan = true,
            isVulkanHardwareSupported = false,
        )
        assertFalse(availability.isAvailable)
        assertEquals(ShaderUnavailabilityReason.VULKAN_HARDWARE_UNSUPPORTED, availability.reason)
    }

    @Test
    fun artCnnEngine_requiresVulkanSettingEnabled() {
        val availability = ShaderAvailabilityValidator.checkEngine(
            engine = EnhancerEngine.ART_CNN,
            decoderType = "mediacodec-copy",
            useGpuNext = true,
            useVulkan = false,
            isVulkanHardwareSupported = true,
        )
        assertFalse(availability.isAvailable)
        assertEquals(ShaderUnavailabilityReason.VULKAN_SETTING_DISABLED, availability.reason)
    }

    @Test
    fun artCnnEngine_requiresGpuNextRenderer() {
        val availability = ShaderAvailabilityValidator.checkEngine(
            engine = EnhancerEngine.ART_CNN,
            decoderType = "mediacodec-copy",
            useGpuNext = false,
            useVulkan = true,
            isVulkanHardwareSupported = true,
        )
        assertFalse(availability.isAvailable)
        assertEquals(ShaderUnavailabilityReason.GPU_NEXT_DISABLED, availability.reason)
    }

    @Test
    fun artCnnEngine_isAvailableWhenAllConditionsMet() {
        val availability = ShaderAvailabilityValidator.checkEngine(
            engine = EnhancerEngine.ART_CNN,
            decoderType = "mediacodec-copy",
            useGpuNext = true,
            useVulkan = true,
            isVulkanHardwareSupported = true,
        )
        assertTrue(availability.isAvailable)
        assertNull(availability.reason)
    }

    @Test
    fun checkArtCnnModel_delegatesToEngineValidation() {
        val fastAvailability = ShaderAvailabilityValidator.checkArtCnnModel(
            model = ArtCnnModel.C4F16_FAST,
            decoderType = "mediacodec-copy",
            useGpuNext = true,
            useVulkan = true,
            isVulkanHardwareSupported = true,
        )
        assertTrue(fastAvailability.isAvailable)

        val hqUnavailable = ShaderAvailabilityValidator.checkArtCnnModel(
            model = ArtCnnModel.C4F32_HQ,
            decoderType = "mediacodec-copy",
            useGpuNext = false,
            useVulkan = true,
            isVulkanHardwareSupported = true,
        )
        assertFalse(hqUnavailable.isAvailable)
        assertEquals(ShaderUnavailabilityReason.GPU_NEXT_DISABLED, hqUnavailable.reason)
    }

    @Test
    fun checkPreset_validatesCorrectly() {
        val offPreset = ShaderAvailabilityValidator.checkPreset(
            presetRawId = "off",
            decoderType = "mediacodec",
            useGpuNext = false,
            useVulkan = false,
            isVulkanHardwareSupported = false,
        )
        assertTrue(offPreset.isAvailable)

        val anime4kPresetOnHw = ShaderAvailabilityValidator.checkPreset(
            presetRawId = "Чёткость",
            decoderType = "mediacodec",
            useGpuNext = true,
            useVulkan = true,
            isVulkanHardwareSupported = true,
        )
        assertFalse(anime4kPresetOnHw.isAvailable)
        assertEquals(ShaderUnavailabilityReason.MEDIACODEC_DIRECT_WITH_HINT, anime4kPresetOnHw.reason)

        val artCnnPresetWithoutVulkan = ShaderAvailabilityValidator.checkPreset(
            presetRawId = "ArtCNN",
            decoderType = "mediacodec-copy",
            useGpuNext = true,
            useVulkan = false,
            isVulkanHardwareSupported = true,
        )
        assertFalse(artCnnPresetWithoutVulkan.isAvailable)
        assertEquals(ShaderUnavailabilityReason.VULKAN_SETTING_DISABLED, artCnnPresetWithoutVulkan.reason)
    }

    @Test
    fun checkShader_validatesShaderNames() {
        val shaderOnHw = ShaderAvailabilityValidator.checkShader(
            shaderName = "Anime4K_Restore_CNN_M",
            decoderType = "mediacodec",
            useGpuNext = true,
            useVulkan = true,
            isVulkanHardwareSupported = true,
        )
        assertFalse(shaderOnHw.isAvailable)
        assertEquals(ShaderUnavailabilityReason.MEDIACODEC_DIRECT, shaderOnHw.reason)

        val normalShader = ShaderAvailabilityValidator.checkShader(
            shaderName = "Anime4K_Restore_CNN_M",
            decoderType = "mediacodec-copy",
            useGpuNext = false,
            useVulkan = false,
            isVulkanHardwareSupported = false,
        )
        assertTrue(normalShader.isAvailable)

        val cmpShaderWithoutVulkan = ShaderAvailabilityValidator.checkShader(
            shaderName = "Ani4Kv2_ArtCNN_C4F16_i2_CMP",
            decoderType = "mediacodec-copy",
            useGpuNext = true,
            useVulkan = false,
            isVulkanHardwareSupported = true,
        )
        assertFalse(cmpShaderWithoutVulkan.isAvailable)
        assertEquals(ShaderUnavailabilityReason.VULKAN_SETTING_DISABLED, cmpShaderWithoutVulkan.reason)

        val cmpOnlyWithoutVulkan = ShaderAvailabilityValidator.checkShader(
            shaderName = "Custom_CMP",
            decoderType = "mediacodec-copy",
            useGpuNext = true,
            useVulkan = false,
            isVulkanHardwareSupported = true,
        )
        assertFalse(cmpOnlyWithoutVulkan.isAvailable)

        val artCnnOnlyWithoutVulkan = ShaderAvailabilityValidator.checkShader(
            shaderName = "Custom_ArtCNN",
            decoderType = "mediacodec-copy",
            useGpuNext = true,
            useVulkan = false,
            isVulkanHardwareSupported = true,
        )
        assertFalse(artCnnOnlyWithoutVulkan.isAvailable)
    }

    @Test
    fun vulkanWithoutGpuNextOnMobile_isBlockedWithClearResolution() {
        val backend = ShaderAvailabilityValidator.checkRenderBackend(
            useGpuNext = false,
            useVulkan = true,
            isVulkanHardwareSupported = true,
            isMobile = true,
        )
        assertFalse(backend.isAvailable)
        assertEquals(ShaderUnavailabilityReason.VULKAN_REQUIRES_GPU_NEXT, backend.reason)
        assertEquals(ShaderConflictResolution.ENABLE_GPU_NEXT, backend.resolution)

        val engine = ShaderAvailabilityValidator.checkEngine(
            engine = EnhancerEngine.ANIME4K,
            decoderType = "mediacodec-copy",
            useGpuNext = false,
            useVulkan = true,
            isVulkanHardwareSupported = true,
            isMobile = true,
        )
        assertFalse(engine.isAvailable)
        assertEquals(ShaderUnavailabilityReason.VULKAN_REQUIRES_GPU_NEXT, engine.reason)
        assertEquals(ShaderConflictResolution.ENABLE_GPU_NEXT, engine.resolution)
    }

    @Test
    fun softwareRenderTier_blocksAllShaders() {
        val result = ShaderAvailabilityValidator.checkPipeline(
            shaders = listOf("Anime4K_Restore_CNN_M"),
            decoderType = "auto",
            useGpuNext = true,
            useVulkan = true,
            isVulkanHardwareSupported = true,
            isMobile = false,
            isSoftwareRenderTier = true,
        )
        assertFalse(result.isAvailable)
        assertEquals(ShaderUnavailabilityReason.SOFTWARE_RENDERER_ACTIVE, result.reason)
        assertEquals(ShaderConflictResolution.CHECK_GPU_DRIVERS, result.resolution)
    }

    @Test
    fun highResolutionVideoOnMobile_blocksShaderPipeline() {
        val result1440p = ShaderAvailabilityValidator.checkPipeline(
            shaders = listOf("Anime4K_Restore_CNN_M"),
            decoderType = "mediacodec-copy",
            useGpuNext = true,
            useVulkan = true,
            isVulkanHardwareSupported = true,
            isMobile = true,
            videoWidth = 2560,
            videoHeight = 1440,
        )
        assertFalse(result1440p.isAvailable)
        assertEquals(ShaderUnavailabilityReason.VIDEO_RESOLUTION_TOO_HIGH_MOBILE, result1440p.reason)
        assertEquals(ShaderConflictResolution.LOWER_VIDEO_RESOLUTION, result1440p.resolution)
    }

    @Test
    fun artCnnOnMobile_requiresActiveVoGpuNext() {
        val result = ShaderAvailabilityValidator.checkEngine(
            engine = EnhancerEngine.ART_CNN,
            decoderType = "mediacodec-copy",
            useGpuNext = true,
            useVulkan = true,
            isVulkanHardwareSupported = true,
            isMobile = true,
            activeVo = "gpu",
        )
        assertFalse(result.isAvailable)
        assertEquals(ShaderUnavailabilityReason.BACKEND_RESTART_REQUIRED, result.reason)
        assertEquals(ShaderConflictResolution.RESTART_PLAYER, result.resolution)
    }
}
