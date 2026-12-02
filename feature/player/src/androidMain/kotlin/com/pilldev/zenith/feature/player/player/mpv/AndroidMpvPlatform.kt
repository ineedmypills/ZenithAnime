package com.pilldev.zenith.feature.player.player.mpv

import android.content.Context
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

    val isVulkanActive: Boolean
        get() = playerSettings.useVulkan.value && isHardwareVulkanSupported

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
    ): Boolean {
        if (videoWidth > 0 && videoHeight > 0 && videoWidth * videoHeight >= 3840 * 2160) {
            return true
        }
        if (videoHeight > 1080) {
            return true
        }
        if ((!isVulkanActive || !playerSettings.useGpuNext.value) &&
            shaders.any { it.contains("CMP") || it.contains("ArtCNN") }
        ) {
            return true
        }
        return false
    }
}
