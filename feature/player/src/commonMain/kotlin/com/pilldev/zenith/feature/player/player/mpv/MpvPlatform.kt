package com.pilldev.zenith.feature.player.player.mpv

import com.pilldev.zenith.domain.model.ShaderAvailability
import com.pilldev.zenith.domain.model.ShaderUnavailabilityReason

/** Platform facts the shared player needs. Everything else is shared code. */
internal interface MpvPlatform {
    val isMobile: Boolean

    /** Whether the active video output driver is gpu-next (libplacebo). */
    val isGpuNext: Boolean get() = false

    /** Whether Vulkan hardware acceleration is available on this device/host. */
    val isVulkanHardwareSupported: Boolean get() = !isMobile

    /** True when desktop Skiko renderer fell back to CPU software tier (GLSL & display-sync unavailable). */
    val isSoftwareRenderTier: Boolean get() = false

    /** mpv list-option separator for file lists (`glsl-shaders`): `:` on Unix, `;` on Windows. */
    val pathListSeparator: Char

    /** Options set before `mpv_initialize` that depend on the platform (video output, audio output, TLS...). */
    fun baseOptions(): List<Pair<String, String>>

    /** True when the shader pipeline must not run for this video on this device. */
    fun isShaderPipelineBlocked(
        shaders: List<String>,
        videoWidth: Int,
        videoHeight: Int,
    ): Boolean = false

    /**
     * Strict compatibility check for the requested shader chain.
     * Defaults to delegating to [isShaderPipelineBlocked] so test fakes remain compatible.
     */
    fun checkShaderPipeline(
        shaders: List<String>,
        videoWidth: Int,
        videoHeight: Int,
        activeVo: String? = null,
    ): ShaderAvailability =
        when {
            shaders.isEmpty() -> ShaderAvailability.AVAILABLE
            isSoftwareRenderTier -> ShaderAvailability.unavailable(ShaderUnavailabilityReason.SOFTWARE_RENDERER_ACTIVE)
            isShaderPipelineBlocked(shaders, videoWidth, videoHeight) ->
                ShaderAvailability.unavailable(ShaderUnavailabilityReason.VIDEO_RESOLUTION_TOO_HIGH_MOBILE)
            else -> ShaderAvailability.AVAILABLE
        }
}

/** Extracted GLSL shaders, addressable by name. */
public interface ShaderLibrary {
    public val names: List<String>

    /** Absolute path of the shader to feed to mpv, patched for [strength] when the shader is tunable. */
    public fun resolve(
        name: String,
        strength: Float,
    ): String?

    public fun getShaderMap(): Map<String, String> = emptyMap()
}
