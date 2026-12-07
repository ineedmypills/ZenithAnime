package com.pilldev.zenith.feature.player.player.mpv

import android.content.Context
import com.pilldev.zenith.domain.model.ShaderAvailability
import com.pilldev.zenith.domain.model.ShaderAvailabilityValidator
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.feature.player.player.VulkanShaderCapabilities

internal class AndroidMpvPlatform(
    private val context: Context,
    private val playerSettings: PlayerSettingsRepository,
) : MpvPlatform {
    override val isMobile: Boolean = true
    override val isGpuNext: Boolean get() = playerSettings.useGpuNext.value
    override val pathListSeparator: Char = ':'

    private val isHardwareVulkanSupported: Boolean by lazy {
        VulkanShaderCapabilities.isVulkanSupported(context)
    }

    override val isVulkanHardwareSupported: Boolean
        get() = isHardwareVulkanSupported

    // On Android, gpu-context=androidvk requires vo=gpu-next; never pass androidvk with legacy vo=gpu.
    val isVulkanActive: Boolean
        get() = playerSettings.useVulkan.value && playerSettings.useGpuNext.value && isHardwareVulkanSupported

    override fun baseOptions(): List<Pair<String, String>> {
        val useGpuNext = playerSettings.useGpuNext.value
        val vo = if (useGpuNext) "gpu-next" else "gpu"
        val gpuApi = if (isVulkanActive) "vulkan" else "opengl"
        val gpuContext = if (isVulkanActive) "androidvk" else "android"

        val options =
            mutableListOf(
                "vo" to vo,
                "gpu-api" to gpuApi,
                "gpu-context" to gpuContext,
                "ao" to "audiotrack,opensles",
                "tls-verify" to "no",
                "vd-lavc-dr" to "yes",
                "fbo-format" to "auto",
            )
        if (!isVulkanActive && !useGpuNext) {
            options += "opengl-early-flush" to "no"
        }
        return options
    }

    override fun isShaderPipelineBlocked(
        shaders: List<String>,
        videoWidth: Int,
        videoHeight: Int,
    ): Boolean = !checkShaderPipeline(shaders, videoWidth, videoHeight, activeVo = null).isAvailable

    override fun checkShaderPipeline(
        shaders: List<String>,
        videoWidth: Int,
        videoHeight: Int,
        activeVo: String?,
    ): ShaderAvailability =
        ShaderAvailabilityValidator.checkPipeline(
            shaders = shaders,
            decoderType = playerSettings.decoderType.value,
            useGpuNext = playerSettings.useGpuNext.value,
            useVulkan = playerSettings.useVulkan.value,
            isVulkanHardwareSupported = isHardwareVulkanSupported,
            isMobile = true,
            isSoftwareRenderTier = false,
            videoWidth = videoWidth,
            videoHeight = videoHeight,
            activeVo = activeVo,
        )
}
