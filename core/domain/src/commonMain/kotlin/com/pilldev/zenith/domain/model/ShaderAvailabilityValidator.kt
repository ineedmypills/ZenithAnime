package com.pilldev.zenith.domain.model

public enum class ShaderUnavailabilityReason {
    MEDIACODEC_DIRECT_WITH_HINT,
    MEDIACODEC_DIRECT,
    VULKAN_HARDWARE_UNSUPPORTED,
    VULKAN_SETTING_DISABLED,
    GPU_NEXT_DISABLED,
}

public data class ShaderAvailability(
    val isAvailable: Boolean,
    val reason: ShaderUnavailabilityReason? = null,
) {
    public companion object {
        public val AVAILABLE: ShaderAvailability = ShaderAvailability(isAvailable = true, reason = null)

        public fun unavailable(reason: ShaderUnavailabilityReason): ShaderAvailability = ShaderAvailability(isAvailable = false, reason = reason)
    }
}

public object ShaderAvailabilityValidator {
    public fun checkEngine(
        engine: EnhancerEngine,
        decoderType: String,
        useGpuNext: Boolean,
        useVulkan: Boolean,
        isVulkanHardwareSupported: Boolean,
    ): ShaderAvailability {
        if (engine == EnhancerEngine.OFF) {
            return ShaderAvailability.AVAILABLE
        }
        if (decoderType == "mediacodec") {
            return ShaderAvailability.unavailable(ShaderUnavailabilityReason.MEDIACODEC_DIRECT_WITH_HINT)
        }
        if (engine == EnhancerEngine.ART_CNN) {
            if (!isVulkanHardwareSupported) {
                return ShaderAvailability.unavailable(ShaderUnavailabilityReason.VULKAN_HARDWARE_UNSUPPORTED)
            }
            if (!useVulkan) {
                return ShaderAvailability.unavailable(ShaderUnavailabilityReason.VULKAN_SETTING_DISABLED)
            }
            if (!useGpuNext) {
                return ShaderAvailability.unavailable(ShaderUnavailabilityReason.GPU_NEXT_DISABLED)
            }
        }
        return ShaderAvailability.AVAILABLE
    }

    public fun checkArtCnnModel(
        model: ArtCnnModel,
        decoderType: String,
        useGpuNext: Boolean,
        useVulkan: Boolean,
        isVulkanHardwareSupported: Boolean,
    ): ShaderAvailability =
        checkEngine(
            engine = EnhancerEngine.ART_CNN,
            decoderType = decoderType,
            useGpuNext = useGpuNext,
            useVulkan = useVulkan,
            isVulkanHardwareSupported = isVulkanHardwareSupported,
        )

    public fun checkPreset(
        presetRawId: String,
        decoderType: String,
        useGpuNext: Boolean,
        useVulkan: Boolean,
        isVulkanHardwareSupported: Boolean,
    ): ShaderAvailability {
        val engine = EnhancerEngine.fromRawId(presetRawId)
        return checkEngine(
            engine = engine,
            decoderType = decoderType,
            useGpuNext = useGpuNext,
            useVulkan = useVulkan,
            isVulkanHardwareSupported = isVulkanHardwareSupported,
        )
    }

    public fun checkShader(
        shaderName: String,
        decoderType: String,
        useGpuNext: Boolean,
        useVulkan: Boolean,
        isVulkanHardwareSupported: Boolean,
    ): ShaderAvailability {
        if (decoderType == "mediacodec") {
            return ShaderAvailability.unavailable(ShaderUnavailabilityReason.MEDIACODEC_DIRECT)
        }
        if (shaderName.contains("CMP") || shaderName.contains("ArtCNN")) {
            if (!isVulkanHardwareSupported) {
                return ShaderAvailability.unavailable(ShaderUnavailabilityReason.VULKAN_HARDWARE_UNSUPPORTED)
            }
            if (!useVulkan) {
                return ShaderAvailability.unavailable(ShaderUnavailabilityReason.VULKAN_SETTING_DISABLED)
            }
            if (!useGpuNext) {
                return ShaderAvailability.unavailable(ShaderUnavailabilityReason.GPU_NEXT_DISABLED)
            }
        }
        return ShaderAvailability.AVAILABLE
    }
}
