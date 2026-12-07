package com.pilldev.zenith.feature.player.player.mpv

import com.pilldev.zenith.domain.model.ShaderAvailability
import com.pilldev.zenith.domain.model.ShaderAvailabilityValidator
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository

internal class DesktopMpvPlatform(
    private val playerSettings: PlayerSettingsRepository? = null,
    private val softwareRenderTierProvider: () -> Boolean = { false },
) : MpvPlatform {
    override val isMobile: Boolean = false
    override val isGpuNext: Boolean get() = playerSettings?.useGpuNext?.value ?: true
    override val isVulkanHardwareSupported: Boolean = true
    override val isSoftwareRenderTier: Boolean get() = softwareRenderTierProvider()

    override val pathListSeparator: Char =
        if (System.getProperty("os.name", "").lowercase().contains("win")) ';' else ':'

    override fun baseOptions(): List<Pair<String, String>> {
        val isLinux = System.getProperty("os.name", "").lowercase().contains("linux")
        val useGpuNext = playerSettings?.useGpuNext?.value ?: true
        val vo = if (useGpuNext) "gpu-next,gpu,auto" else "gpu,auto"
        return listOf(
            "vo" to vo,
            "gpu-context" to if (isLinux) "x11egl,x11vk,x11,auto" else "auto",
        )
    }

    override fun checkShaderPipeline(
        shaders: List<String>,
        videoWidth: Int,
        videoHeight: Int,
        activeVo: String?,
    ): ShaderAvailability =
        ShaderAvailabilityValidator.checkPipeline(
            shaders = shaders,
            decoderType = playerSettings?.decoderType?.value ?: "auto",
            useGpuNext = playerSettings?.useGpuNext?.value ?: true,
            useVulkan = playerSettings?.useVulkan?.value ?: true,
            isVulkanHardwareSupported = isVulkanHardwareSupported,
            isMobile = false,
            isSoftwareRenderTier = isSoftwareRenderTier,
            videoWidth = videoWidth,
            videoHeight = videoHeight,
            activeVo = activeVo,
        )
}
