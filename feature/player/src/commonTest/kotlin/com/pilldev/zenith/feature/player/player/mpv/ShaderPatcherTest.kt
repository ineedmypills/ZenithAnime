package com.pilldev.zenith.feature.player.player.mpv

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShaderPatcherTest {
    @Test
    fun isTunable_identifiesTunableShadersCorrectly() {
        assertTrue(ShaderPatcher.isTunable("AMD_CAS"))
        assertTrue(ShaderPatcher.isTunable("Anime4K_Darken_HQ"))
        assertTrue(ShaderPatcher.isTunable("Anime4K_Thin_Fast"))
        assertTrue(ShaderPatcher.isTunable("Anime4K_Deblur_DoG"))
        assertFalse(ShaderPatcher.isTunable("Anime4K_Clamp_Highlights"))
        assertFalse(ShaderPatcher.isTunable("Ani4Kv2_ArtCNN_C4F32_i2_CMP"))
    }

    @Test
    fun patch_amdCas_replacesSharpeningDefine() {
        val input = "#define SHARPENING 0.5\n//!HOOK MAIN"
        val patched = ShaderPatcher.patch("AMD_CAS", input, strength = 1.5f)
        assertNotNull(patched)
        assertTrue(patched.contains("#define SHARPENING 0.5"))
    }

    @Test
    fun patch_darken_replacesStrengthDefine() {
        val input = "#define STRENGTH 1.0\n//!HOOK MAIN"
        val patched = ShaderPatcher.patch("Anime4K_Darken_HQ", input, strength = 2.0f)
        assertNotNull(patched)
        assertTrue(patched.contains("#define STRENGTH 2.0"))
    }

    @Test
    fun patch_nonTunable_returnsNull() {
        assertNull(ShaderPatcher.patch("Anime4K_Clamp_Highlights", "some content", 1.0f))
    }
}
