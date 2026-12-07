package com.pilldev.zenith.domain.model

public enum class ShaderUnavailabilityReason {
    MEDIACODEC_DIRECT_WITH_HINT,
    MEDIACODEC_DIRECT,
    VULKAN_HARDWARE_UNSUPPORTED,
    VULKAN_SETTING_DISABLED,
    GPU_NEXT_DISABLED,
    VULKAN_REQUIRES_GPU_NEXT,
    SOFTWARE_RENDERER_ACTIVE,
    VIDEO_RESOLUTION_TOO_HIGH_MOBILE,
    BACKEND_RESTART_REQUIRED,
    SHADER_FILE_MISSING,
    MPV_APPLY_FAILED,
}

public enum class ShaderConflictResolution {
    SWITCH_TO_HW_COPY,
    ENABLE_GPU_NEXT,
    ENABLE_VULKAN,
    ENABLE_GPU_NEXT_AND_VULKAN,
    DISABLE_VULKAN,
    RESTART_PLAYER,
    LOWER_VIDEO_RESOLUTION,
    CHOOSE_LIGHTER_ENGINE,
    DISABLE_SHADER,
    CHECK_GPU_DRIVERS,
}

public data class ShaderAvailability(
    val isAvailable: Boolean,
    val reason: ShaderUnavailabilityReason? = null,
    val resolution: ShaderConflictResolution? = null,
) {
    public companion object {
        public val AVAILABLE: ShaderAvailability =
            ShaderAvailability(isAvailable = true, reason = null, resolution = null)

        public fun unavailable(
            reason: ShaderUnavailabilityReason,
            resolution: ShaderConflictResolution = defaultResolutionFor(reason),
        ): ShaderAvailability =
            ShaderAvailability(
                isAvailable = false,
                reason = reason,
                resolution = resolution,
            )

        public fun defaultResolutionFor(reason: ShaderUnavailabilityReason): ShaderConflictResolution =
            when (reason) {
                ShaderUnavailabilityReason.MEDIACODEC_DIRECT_WITH_HINT,
                ShaderUnavailabilityReason.MEDIACODEC_DIRECT -> ShaderConflictResolution.SWITCH_TO_HW_COPY
                ShaderUnavailabilityReason.VULKAN_HARDWARE_UNSUPPORTED -> ShaderConflictResolution.CHOOSE_LIGHTER_ENGINE
                ShaderUnavailabilityReason.VULKAN_SETTING_DISABLED -> ShaderConflictResolution.ENABLE_VULKAN
                ShaderUnavailabilityReason.GPU_NEXT_DISABLED -> ShaderConflictResolution.ENABLE_GPU_NEXT
                ShaderUnavailabilityReason.VULKAN_REQUIRES_GPU_NEXT -> ShaderConflictResolution.ENABLE_GPU_NEXT
                ShaderUnavailabilityReason.SOFTWARE_RENDERER_ACTIVE -> ShaderConflictResolution.CHECK_GPU_DRIVERS
                ShaderUnavailabilityReason.VIDEO_RESOLUTION_TOO_HIGH_MOBILE -> ShaderConflictResolution.LOWER_VIDEO_RESOLUTION
                ShaderUnavailabilityReason.BACKEND_RESTART_REQUIRED -> ShaderConflictResolution.RESTART_PLAYER
                ShaderUnavailabilityReason.SHADER_FILE_MISSING -> ShaderConflictResolution.CHOOSE_LIGHTER_ENGINE
                ShaderUnavailabilityReason.MPV_APPLY_FAILED -> ShaderConflictResolution.DISABLE_SHADER
            }
    }
}

public object ShaderAvailabilityValidator {
    public fun checkRenderBackend(
        useGpuNext: Boolean,
        useVulkan: Boolean,
        isVulkanHardwareSupported: Boolean,
        isMobile: Boolean,
    ): ShaderAvailability {
        if (isMobile && useVulkan && !isVulkanHardwareSupported) {
            return ShaderAvailability.unavailable(
                reason = ShaderUnavailabilityReason.VULKAN_HARDWARE_UNSUPPORTED,
                resolution = ShaderConflictResolution.DISABLE_VULKAN,
            )
        }
        if (isMobile && useVulkan && !useGpuNext) {
            return ShaderAvailability.unavailable(
                reason = ShaderUnavailabilityReason.VULKAN_REQUIRES_GPU_NEXT,
                resolution = ShaderConflictResolution.ENABLE_GPU_NEXT,
            )
        }
        return ShaderAvailability.AVAILABLE
    }

    public fun checkEngine(
        engine: EnhancerEngine,
        decoderType: String,
        useGpuNext: Boolean,
        useVulkan: Boolean,
        isVulkanHardwareSupported: Boolean,
        isMobile: Boolean = true,
        isSoftwareRenderTier: Boolean = false,
        videoWidth: Int = 0,
        videoHeight: Int = 0,
        activeVo: String? = null,
    ): ShaderAvailability {
        if (engine == EnhancerEngine.OFF) {
            return ShaderAvailability.AVAILABLE
        }
        val commonFailure =
            checkCommonShaderPreconditions(
                decoderType = decoderType,
                useGpuNext = useGpuNext,
                useVulkan = useVulkan,
                isMobile = isMobile,
                isSoftwareRenderTier = isSoftwareRenderTier,
                videoWidth = videoWidth,
                videoHeight = videoHeight,
                withDecoderHint = true,
            )
        if (commonFailure != null) {
            return commonFailure
        }
        if (engine == EnhancerEngine.ART_CNN) {
            val computeFailure =
                checkComputeShaderRequirements(
                    useGpuNext = useGpuNext,
                    useVulkan = useVulkan,
                    isVulkanHardwareSupported = isVulkanHardwareSupported,
                    isMobile = isMobile,
                    activeVo = activeVo,
                )
            if (computeFailure != null) {
                return computeFailure
            }
        }
        if (isMobile && useVulkan && !useGpuNext) {
            return ShaderAvailability.unavailable(
                reason = ShaderUnavailabilityReason.VULKAN_REQUIRES_GPU_NEXT,
                resolution = ShaderConflictResolution.ENABLE_GPU_NEXT,
            )
        }
        return ShaderAvailability.AVAILABLE
    }

    public fun checkArtCnnModel(
        model: ArtCnnModel,
        decoderType: String,
        useGpuNext: Boolean,
        useVulkan: Boolean,
        isVulkanHardwareSupported: Boolean,
        isMobile: Boolean = true,
        isSoftwareRenderTier: Boolean = false,
        videoWidth: Int = 0,
        videoHeight: Int = 0,
        activeVo: String? = null,
    ): ShaderAvailability =
        checkEngine(
            engine = EnhancerEngine.ART_CNN,
            decoderType = decoderType,
            useGpuNext = useGpuNext,
            useVulkan = useVulkan,
            isVulkanHardwareSupported = isVulkanHardwareSupported,
            isMobile = isMobile,
            isSoftwareRenderTier = isSoftwareRenderTier,
            videoWidth = videoWidth,
            videoHeight = videoHeight,
            activeVo = activeVo,
        )

    public fun checkPreset(
        presetRawId: String,
        decoderType: String,
        useGpuNext: Boolean,
        useVulkan: Boolean,
        isVulkanHardwareSupported: Boolean,
        isMobile: Boolean = true,
        isSoftwareRenderTier: Boolean = false,
        videoWidth: Int = 0,
        videoHeight: Int = 0,
        activeVo: String? = null,
    ): ShaderAvailability {
        val engine = EnhancerEngine.fromRawId(presetRawId)
        return checkEngine(
            engine = engine,
            decoderType = decoderType,
            useGpuNext = useGpuNext,
            useVulkan = useVulkan,
            isVulkanHardwareSupported = isVulkanHardwareSupported,
            isMobile = isMobile,
            isSoftwareRenderTier = isSoftwareRenderTier,
            videoWidth = videoWidth,
            videoHeight = videoHeight,
            activeVo = activeVo,
        )
    }

    public fun checkShader(
        shaderName: String,
        decoderType: String,
        useGpuNext: Boolean,
        useVulkan: Boolean,
        isVulkanHardwareSupported: Boolean,
        isMobile: Boolean = true,
        isSoftwareRenderTier: Boolean = false,
        videoWidth: Int = 0,
        videoHeight: Int = 0,
        activeVo: String? = null,
    ): ShaderAvailability {
        val commonFailure =
            checkCommonShaderPreconditions(
                decoderType = decoderType,
                useGpuNext = useGpuNext,
                useVulkan = useVulkan,
                isMobile = isMobile,
                isSoftwareRenderTier = isSoftwareRenderTier,
                videoWidth = videoWidth,
                videoHeight = videoHeight,
                withDecoderHint = false,
            )
        if (commonFailure != null) {
            return commonFailure
        }
        if (isComputeShader(shaderName)) {
            val computeFailure =
                checkComputeShaderRequirements(
                    useGpuNext = useGpuNext,
                    useVulkan = useVulkan,
                    isVulkanHardwareSupported = isVulkanHardwareSupported,
                    isMobile = isMobile,
                    activeVo = activeVo,
                )
            if (computeFailure != null) {
                return computeFailure
            }
        }
        if (isMobile && useVulkan && !useGpuNext) {
            return ShaderAvailability.unavailable(
                reason = ShaderUnavailabilityReason.VULKAN_REQUIRES_GPU_NEXT,
                resolution = ShaderConflictResolution.ENABLE_GPU_NEXT,
            )
        }
        return ShaderAvailability.AVAILABLE
    }

    public fun checkPipeline(
        shaders: List<String>,
        decoderType: String,
        useGpuNext: Boolean,
        useVulkan: Boolean,
        isVulkanHardwareSupported: Boolean,
        isMobile: Boolean,
        isSoftwareRenderTier: Boolean = false,
        videoWidth: Int = 0,
        videoHeight: Int = 0,
        activeVo: String? = null,
    ): ShaderAvailability {
        if (shaders.isEmpty()) {
            return ShaderAvailability.AVAILABLE
        }
        val commonFailure =
            checkCommonShaderPreconditions(
                decoderType = decoderType,
                useGpuNext = useGpuNext,
                useVulkan = useVulkan,
                isMobile = isMobile,
                isSoftwareRenderTier = isSoftwareRenderTier,
                videoWidth = videoWidth,
                videoHeight = videoHeight,
                withDecoderHint = true,
            )
        if (commonFailure != null) {
            return commonFailure
        }
        if (shaders.any(::isComputeShader)) {
            val computeFailure =
                checkComputeShaderRequirements(
                    useGpuNext = useGpuNext,
                    useVulkan = useVulkan,
                    isVulkanHardwareSupported = isVulkanHardwareSupported,
                    isMobile = isMobile,
                    activeVo = activeVo,
                )
            if (computeFailure != null) {
                return computeFailure
            }
        }
        if (isMobile && useVulkan && !useGpuNext) {
            return ShaderAvailability.unavailable(
                reason = ShaderUnavailabilityReason.VULKAN_REQUIRES_GPU_NEXT,
                resolution = ShaderConflictResolution.ENABLE_GPU_NEXT,
            )
        }
        return ShaderAvailability.AVAILABLE
    }

    public fun isComputeShader(shaderName: String): Boolean =
        shaderName.contains("CMP", ignoreCase = true) || shaderName.contains("ArtCNN", ignoreCase = true)

    private fun checkCommonShaderPreconditions(
        decoderType: String,
        useGpuNext: Boolean,
        useVulkan: Boolean,
        isMobile: Boolean,
        isSoftwareRenderTier: Boolean,
        videoWidth: Int,
        videoHeight: Int,
        withDecoderHint: Boolean,
    ): ShaderAvailability? {
        if (decoderType == "mediacodec") {
            return ShaderAvailability.unavailable(
                if (withDecoderHint) {
                    ShaderUnavailabilityReason.MEDIACODEC_DIRECT_WITH_HINT
                } else {
                    ShaderUnavailabilityReason.MEDIACODEC_DIRECT
                },
            )
        }
        if (isSoftwareRenderTier) {
            return ShaderAvailability.unavailable(ShaderUnavailabilityReason.SOFTWARE_RENDERER_ACTIVE)
        }
        if (isMobile && isHighResolutionForMobileShaders(videoWidth, videoHeight)) {
            return ShaderAvailability.unavailable(ShaderUnavailabilityReason.VIDEO_RESOLUTION_TOO_HIGH_MOBILE)
        }
        return null
    }

    private fun checkComputeShaderRequirements(
        useGpuNext: Boolean,
        useVulkan: Boolean,
        isVulkanHardwareSupported: Boolean,
        isMobile: Boolean,
        activeVo: String?,
    ): ShaderAvailability? {
        if (!isVulkanHardwareSupported) {
            return ShaderAvailability.unavailable(ShaderUnavailabilityReason.VULKAN_HARDWARE_UNSUPPORTED)
        }
        if (!useVulkan && !useGpuNext) {
            return ShaderAvailability.unavailable(
                reason = ShaderUnavailabilityReason.VULKAN_SETTING_DISABLED,
                resolution = ShaderConflictResolution.ENABLE_GPU_NEXT_AND_VULKAN,
            )
        }
        if (!useVulkan) {
            return ShaderAvailability.unavailable(ShaderUnavailabilityReason.VULKAN_SETTING_DISABLED)
        }
        if (!useGpuNext) {
            return ShaderAvailability.unavailable(ShaderUnavailabilityReason.GPU_NEXT_DISABLED)
        }
        if (isMobile && activeVo != null && activeVo.isNotBlank() && activeVo != "gpu-next") {
            return ShaderAvailability.unavailable(ShaderUnavailabilityReason.BACKEND_RESTART_REQUIRED)
        }
        return null
    }

    private fun isHighResolutionForMobileShaders(
        videoWidth: Int,
        videoHeight: Int,
    ): Boolean =
        videoHeight > 1080 ||
            (videoWidth > 0 && videoHeight > 0 && videoWidth.toLong() * videoHeight.toLong() >= 3840L * 2160L)
}
