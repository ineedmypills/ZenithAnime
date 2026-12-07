package com.pilldev.zenith.domain.model

public enum class InterpolationUnavailabilityReason {
    MEDIACODEC_DIRECT,
    DESKTOP_VAPOURSYNTH_ONLY,
    VAPOURSYNTH_NOT_INSTALLED,
    MVTOOLS_PLUGIN_MISSING,
    RIFE_PLUGIN_MISSING,
    DIRECT_HWDEC_INCOMPATIBLE_WITH_VAPOURSYNTH,
    SOFTWARE_RENDERER_ACTIVE,
    LIBMPV_NO_DISPLAY_SYNC,
    VULKAN_HARDWARE_UNSUPPORTED,
    VPY_SCRIPT_WRITE_FAILED,
    MPV_APPLY_FAILED,
}

public enum class InterpolationConflictResolution {
    SWITCH_TO_HW_COPY,
    USE_MPV_TEMPORAL,
    USE_VAPOURSYNTH_OR_DISABLE,
    INSTALL_VAPOURSYNTH,
    INSTALL_MVTOOLS,
    INSTALL_RIFE,
    CHECK_GPU_DRIVERS,
    DISABLE_INTERPOLATION,
}

public data class InterpolationAvailability(
    val isAvailable: Boolean,
    val reason: InterpolationUnavailabilityReason? = null,
    val resolution: InterpolationConflictResolution? = null,
) {
    public companion object {
        public val AVAILABLE: InterpolationAvailability =
            InterpolationAvailability(isAvailable = true, reason = null, resolution = null)

        public fun unavailable(
            reason: InterpolationUnavailabilityReason,
            resolution: InterpolationConflictResolution = defaultResolutionFor(reason),
        ): InterpolationAvailability =
            InterpolationAvailability(
                isAvailable = false,
                reason = reason,
                resolution = resolution,
            )

        public fun defaultResolutionFor(reason: InterpolationUnavailabilityReason): InterpolationConflictResolution =
            when (reason) {
                InterpolationUnavailabilityReason.MEDIACODEC_DIRECT,
                InterpolationUnavailabilityReason.DIRECT_HWDEC_INCOMPATIBLE_WITH_VAPOURSYNTH ->
                    InterpolationConflictResolution.SWITCH_TO_HW_COPY
                InterpolationUnavailabilityReason.DESKTOP_VAPOURSYNTH_ONLY ->
                    InterpolationConflictResolution.USE_MPV_TEMPORAL
                InterpolationUnavailabilityReason.VAPOURSYNTH_NOT_INSTALLED ->
                    InterpolationConflictResolution.INSTALL_VAPOURSYNTH
                InterpolationUnavailabilityReason.MVTOOLS_PLUGIN_MISSING ->
                    InterpolationConflictResolution.INSTALL_MVTOOLS
                InterpolationUnavailabilityReason.RIFE_PLUGIN_MISSING ->
                    InterpolationConflictResolution.INSTALL_RIFE
                InterpolationUnavailabilityReason.SOFTWARE_RENDERER_ACTIVE ->
                    InterpolationConflictResolution.CHECK_GPU_DRIVERS
                InterpolationUnavailabilityReason.LIBMPV_NO_DISPLAY_SYNC ->
                    InterpolationConflictResolution.USE_VAPOURSYNTH_OR_DISABLE
                InterpolationUnavailabilityReason.VULKAN_HARDWARE_UNSUPPORTED ->
                    InterpolationConflictResolution.USE_MPV_TEMPORAL
                InterpolationUnavailabilityReason.VPY_SCRIPT_WRITE_FAILED,
                InterpolationUnavailabilityReason.MPV_APPLY_FAILED ->
                    InterpolationConflictResolution.DISABLE_INTERPOLATION
            }
    }
}

public object InterpolationAvailabilityValidator {
    public fun isCopyOrSoftwareDecoder(decoderType: String): Boolean {
        val normalized = decoderType.trim().lowercase()
        return normalized == "no" ||
            normalized == "sw" ||
            normalized == "программный" ||
            normalized == "hw+" ||
            normalized == "аппаратный+" ||
            normalized.endsWith("-copy")
    }

    public fun checkEngine(
        engine: InterpolationEngine,
        decoderType: String,
        isMobile: Boolean,
        vsStatus: VapourSynthStatus,
        isVulkanHardwareSupported: Boolean = true,
        isSoftwareRenderTier: Boolean = false,
        activeVo: String? = null,
        rifeModel: RifeModel = RifeModel.RIFE_ANIME,
        rifeCustomVpyPath: String? = null,
    ): InterpolationAvailability {
        if (engine == InterpolationEngine.OFF) {
            return InterpolationAvailability.AVAILABLE
        }
        if (decoderType == "mediacodec") {
            return InterpolationAvailability.unavailable(
                InterpolationUnavailabilityReason.MEDIACODEC_DIRECT,
            )
        }
        if (isMobile) {
            return if (engine == InterpolationEngine.MOTION_OPTICAL_FLOW || engine == InterpolationEngine.AI_RIFE) {
                InterpolationAvailability.unavailable(InterpolationUnavailabilityReason.DESKTOP_VAPOURSYNTH_ONLY)
            } else {
                InterpolationAvailability.AVAILABLE
            }
        }
        return when (engine) {
            InterpolationEngine.OFF -> InterpolationAvailability.AVAILABLE
            InterpolationEngine.MPV_TEMPORAL -> {
                when {
                    isSoftwareRenderTier ->
                        InterpolationAvailability.unavailable(InterpolationUnavailabilityReason.SOFTWARE_RENDERER_ACTIVE)
                    activeVo == "libmpv" ->
                        InterpolationAvailability.unavailable(InterpolationUnavailabilityReason.LIBMPV_NO_DISPLAY_SYNC)
                    else -> InterpolationAvailability.AVAILABLE
                }
            }
            InterpolationEngine.MOTION_OPTICAL_FLOW -> {
                when {
                    !isCopyOrSoftwareDecoder(decoderType) ->
                        InterpolationAvailability.unavailable(
                            InterpolationUnavailabilityReason.DIRECT_HWDEC_INCOMPATIBLE_WITH_VAPOURSYNTH,
                        )
                    !vsStatus.isVapourSynthInstalled ->
                        InterpolationAvailability.unavailable(InterpolationUnavailabilityReason.VAPOURSYNTH_NOT_INSTALLED)
                    !vsStatus.isMvToolsFound ->
                        InterpolationAvailability.unavailable(InterpolationUnavailabilityReason.MVTOOLS_PLUGIN_MISSING)
                    else -> InterpolationAvailability.AVAILABLE
                }
            }
            InterpolationEngine.AI_RIFE -> {
                when {
                    !isCopyOrSoftwareDecoder(decoderType) ->
                        InterpolationAvailability.unavailable(
                            InterpolationUnavailabilityReason.DIRECT_HWDEC_INCOMPATIBLE_WITH_VAPOURSYNTH,
                        )
                    !isVulkanHardwareSupported ->
                        InterpolationAvailability.unavailable(InterpolationUnavailabilityReason.VULKAN_HARDWARE_UNSUPPORTED)
                    !vsStatus.isVapourSynthInstalled ->
                        InterpolationAvailability.unavailable(InterpolationUnavailabilityReason.VAPOURSYNTH_NOT_INSTALLED)
                    !vsStatus.isRifePluginFound ->
                        InterpolationAvailability.unavailable(InterpolationUnavailabilityReason.RIFE_PLUGIN_MISSING)
                    else -> InterpolationAvailability.AVAILABLE
                }
            }
        }
    }
}
