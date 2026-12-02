package com.pilldev.zenith.domain.model

public enum class InterpolationUnavailabilityReason {
    MEDIACODEC_DIRECT,
    DESKTOP_VAPOURSYNTH_ONLY,
    VAPOURSYNTH_NOT_INSTALLED,
    MVTOOLS_PLUGIN_MISSING,
    RIFE_PLUGIN_MISSING,
}

public data class InterpolationAvailability(
    val isAvailable: Boolean,
    val reason: InterpolationUnavailabilityReason? = null,
) {
    public companion object {
        public val AVAILABLE: InterpolationAvailability = InterpolationAvailability(isAvailable = true, reason = null)

        public fun unavailable(reason: InterpolationUnavailabilityReason): InterpolationAvailability = InterpolationAvailability(isAvailable = false, reason = reason)
    }
}

public object InterpolationAvailabilityValidator {
    public fun checkEngine(
        engine: InterpolationEngine,
        decoderType: String,
        isMobile: Boolean,
        vsStatus: VapourSynthStatus,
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
            InterpolationEngine.MPV_TEMPORAL -> InterpolationAvailability.AVAILABLE
            InterpolationEngine.MOTION_OPTICAL_FLOW -> {
                when {
                    !vsStatus.isVapourSynthInstalled ->
                        InterpolationAvailability.unavailable(InterpolationUnavailabilityReason.VAPOURSYNTH_NOT_INSTALLED)
                    !vsStatus.isMvToolsFound ->
                        InterpolationAvailability.unavailable(InterpolationUnavailabilityReason.MVTOOLS_PLUGIN_MISSING)
                    else -> InterpolationAvailability.AVAILABLE
                }
            }
            InterpolationEngine.AI_RIFE -> {
                when {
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
