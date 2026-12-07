package com.pilldev.zenith.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InterpolationAvailabilityValidatorTest {
    @Test
    fun offEngine_isAlwaysAvailable() {
        val result = InterpolationAvailabilityValidator.checkEngine(
            engine = InterpolationEngine.OFF,
            decoderType = "mediacodec",
            isMobile = true,
            vsStatus = VapourSynthStatus(),
        )
        assertTrue(result.isAvailable)
        assertNull(result.reason)
    }

    @Test
    fun directMediaCodec_blocksAllNonOffEngines() {
        val engines = listOf(
            InterpolationEngine.MPV_TEMPORAL,
            InterpolationEngine.MOTION_OPTICAL_FLOW,
            InterpolationEngine.AI_RIFE,
        )
        for (engine in engines) {
            val result = InterpolationAvailabilityValidator.checkEngine(
                engine = engine,
                decoderType = "mediacodec",
                isMobile = true,
                vsStatus = VapourSynthStatus(isVapourSynthInstalled = true, isRifePluginFound = true, isMvToolsFound = true),
            )
            assertFalse(result.isAvailable)
            assertEquals(InterpolationUnavailabilityReason.MEDIACODEC_DIRECT, result.reason)
        }
    }

    @Test
    fun mobile_blocksDesktopVapourSynthEngines() {
        val mvResult = InterpolationAvailabilityValidator.checkEngine(
            engine = InterpolationEngine.MOTION_OPTICAL_FLOW,
            decoderType = "mediacodec-copy",
            isMobile = true,
            vsStatus = VapourSynthStatus(isVapourSynthInstalled = true, isRifePluginFound = true, isMvToolsFound = true),
        )
        assertFalse(mvResult.isAvailable)
        assertEquals(InterpolationUnavailabilityReason.DESKTOP_VAPOURSYNTH_ONLY, mvResult.reason)

        val rifeResult = InterpolationAvailabilityValidator.checkEngine(
            engine = InterpolationEngine.AI_RIFE,
            decoderType = "mediacodec-copy",
            isMobile = true,
            vsStatus = VapourSynthStatus(isVapourSynthInstalled = true, isRifePluginFound = true, isMvToolsFound = true),
        )
        assertFalse(rifeResult.isAvailable)
        assertEquals(InterpolationUnavailabilityReason.DESKTOP_VAPOURSYNTH_ONLY, rifeResult.reason)

        val temporalResult = InterpolationAvailabilityValidator.checkEngine(
            engine = InterpolationEngine.MPV_TEMPORAL,
            decoderType = "mediacodec-copy",
            isMobile = true,
            vsStatus = VapourSynthStatus(),
        )
        assertTrue(temporalResult.isAvailable)
        assertNull(temporalResult.reason)
    }

    @Test
    fun desktop_mvToolsValidation() {
        val missingVs = InterpolationAvailabilityValidator.checkEngine(
            engine = InterpolationEngine.MOTION_OPTICAL_FLOW,
            decoderType = "auto-copy",
            isMobile = false,
            vsStatus = VapourSynthStatus(isVapourSynthInstalled = false, isMvToolsFound = false),
        )
        assertFalse(missingVs.isAvailable)
        assertEquals(InterpolationUnavailabilityReason.VAPOURSYNTH_NOT_INSTALLED, missingVs.reason)

        val missingPlugin = InterpolationAvailabilityValidator.checkEngine(
            engine = InterpolationEngine.MOTION_OPTICAL_FLOW,
            decoderType = "auto-copy",
            isMobile = false,
            vsStatus = VapourSynthStatus(isVapourSynthInstalled = true, isMvToolsFound = false),
        )
        assertFalse(missingPlugin.isAvailable)
        assertEquals(InterpolationUnavailabilityReason.MVTOOLS_PLUGIN_MISSING, missingPlugin.reason)

        val fullyAvailable = InterpolationAvailabilityValidator.checkEngine(
            engine = InterpolationEngine.MOTION_OPTICAL_FLOW,
            decoderType = "auto-copy",
            isMobile = false,
            vsStatus = VapourSynthStatus(isVapourSynthInstalled = true, isMvToolsFound = true),
        )
        assertTrue(fullyAvailable.isAvailable)
        assertNull(fullyAvailable.reason)
    }

    @Test
    fun desktop_rifeValidation() {
        val missingVs = InterpolationAvailabilityValidator.checkEngine(
            engine = InterpolationEngine.AI_RIFE,
            decoderType = "auto-copy",
            isMobile = false,
            vsStatus = VapourSynthStatus(isVapourSynthInstalled = false, isRifePluginFound = false),
        )
        assertFalse(missingVs.isAvailable)
        assertEquals(InterpolationUnavailabilityReason.VAPOURSYNTH_NOT_INSTALLED, missingVs.reason)

        val missingPlugin = InterpolationAvailabilityValidator.checkEngine(
            engine = InterpolationEngine.AI_RIFE,
            decoderType = "auto-copy",
            isMobile = false,
            vsStatus = VapourSynthStatus(isVapourSynthInstalled = true, isRifePluginFound = false),
        )
        assertFalse(missingPlugin.isAvailable)
        assertEquals(InterpolationUnavailabilityReason.RIFE_PLUGIN_MISSING, missingPlugin.reason)

        val fullyAvailable = InterpolationAvailabilityValidator.checkEngine(
            engine = InterpolationEngine.AI_RIFE,
            decoderType = "auto-copy",
            isMobile = false,
            vsStatus = VapourSynthStatus(isVapourSynthInstalled = true, isRifePluginFound = true),
        )
        assertTrue(fullyAvailable.isAvailable)
        assertNull(fullyAvailable.reason)
    }

    @Test
    fun desktop_vapourSynthBlocksDirectHardwareDecoders() {
        val directDecoders = listOf("auto", "auto-safe", "vaapi", "nvdec", "d3d11va", "vulkan")
        val vsInstalled = VapourSynthStatus(isVapourSynthInstalled = true, isMvToolsFound = true, isRifePluginFound = true)

        for (decoder in directDecoders) {
            val mv = InterpolationAvailabilityValidator.checkEngine(
                engine = InterpolationEngine.MOTION_OPTICAL_FLOW,
                decoderType = decoder,
                isMobile = false,
                vsStatus = vsInstalled,
            )
            assertFalse(mv.isAvailable, "MVTools should be blocked for direct decoder $decoder")
            assertEquals(InterpolationUnavailabilityReason.DIRECT_HWDEC_INCOMPATIBLE_WITH_VAPOURSYNTH, mv.reason)
            assertEquals(InterpolationConflictResolution.SWITCH_TO_HW_COPY, mv.resolution)
        }

        val swAllowed = InterpolationAvailabilityValidator.checkEngine(
            engine = InterpolationEngine.MOTION_OPTICAL_FLOW,
            decoderType = "no",
            isMobile = false,
            vsStatus = vsInstalled,
        )
        assertTrue(swAllowed.isAvailable)
    }

    @Test
    fun desktop_mpvTemporalBlockedOnSoftwareAndLibmpvVo() {
        val swResult = InterpolationAvailabilityValidator.checkEngine(
            engine = InterpolationEngine.MPV_TEMPORAL,
            decoderType = "auto-copy",
            isMobile = false,
            vsStatus = VapourSynthStatus(),
            isSoftwareRenderTier = true,
        )
        assertFalse(swResult.isAvailable)
        assertEquals(InterpolationUnavailabilityReason.SOFTWARE_RENDERER_ACTIVE, swResult.reason)

        val libmpvResult = InterpolationAvailabilityValidator.checkEngine(
            engine = InterpolationEngine.MPV_TEMPORAL,
            decoderType = "auto-copy",
            isMobile = false,
            vsStatus = VapourSynthStatus(),
            activeVo = "libmpv",
        )
        assertFalse(libmpvResult.isAvailable)
        assertEquals(InterpolationUnavailabilityReason.LIBMPV_NO_DISPLAY_SYNC, libmpvResult.reason)
    }

    @Test
    fun desktop_rifeRequiresVulkanHardwareSupport() {
        val vsInstalled = VapourSynthStatus(isVapourSynthInstalled = true, isRifePluginFound = true)

        val noVulkan = InterpolationAvailabilityValidator.checkEngine(
            engine = InterpolationEngine.AI_RIFE,
            decoderType = "auto-copy",
            isMobile = false,
            vsStatus = vsInstalled,
            isVulkanHardwareSupported = false,
        )
        assertFalse(noVulkan.isAvailable)
        assertEquals(InterpolationUnavailabilityReason.VULKAN_HARDWARE_UNSUPPORTED, noVulkan.reason)
    }
}
