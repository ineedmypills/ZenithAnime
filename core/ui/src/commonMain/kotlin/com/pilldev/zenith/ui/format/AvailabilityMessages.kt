package com.pilldev.zenith.ui.format

import androidx.compose.runtime.Composable
import com.pilldev.zenith.domain.model.InterpolationUnavailabilityReason
import com.pilldev.zenith.domain.model.ShaderUnavailabilityReason
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.interpolation_unavailable_desktop_only
import zenith.core.ui.generated.resources.interpolation_unavailable_mediacodec_hint
import zenith.core.ui.generated.resources.interpolation_unavailable_mvtools_missing
import zenith.core.ui.generated.resources.interpolation_unavailable_rife_missing
import zenith.core.ui.generated.resources.interpolation_unavailable_vapoursynth_missing
import zenith.core.ui.generated.resources.shader_unavailable_gpu_next_disabled
import zenith.core.ui.generated.resources.shader_unavailable_mediacodec
import zenith.core.ui.generated.resources.shader_unavailable_mediacodec_hint
import zenith.core.ui.generated.resources.shader_unavailable_vulkan_disabled
import zenith.core.ui.generated.resources.shader_unavailable_vulkan_hardware

@Composable
public fun ShaderUnavailabilityReason.localizedMessage(): String =
    when (this) {
        ShaderUnavailabilityReason.MEDIACODEC_DIRECT_WITH_HINT -> stringResource(Res.string.shader_unavailable_mediacodec_hint)
        ShaderUnavailabilityReason.MEDIACODEC_DIRECT -> stringResource(Res.string.shader_unavailable_mediacodec)
        ShaderUnavailabilityReason.VULKAN_HARDWARE_UNSUPPORTED -> stringResource(Res.string.shader_unavailable_vulkan_hardware)
        ShaderUnavailabilityReason.VULKAN_SETTING_DISABLED -> stringResource(Res.string.shader_unavailable_vulkan_disabled)
        ShaderUnavailabilityReason.GPU_NEXT_DISABLED -> stringResource(Res.string.shader_unavailable_gpu_next_disabled)
    }

@Composable
public fun InterpolationUnavailabilityReason.localizedMessage(): String =
    when (this) {
        InterpolationUnavailabilityReason.MEDIACODEC_DIRECT -> stringResource(Res.string.interpolation_unavailable_mediacodec_hint)
        InterpolationUnavailabilityReason.DESKTOP_VAPOURSYNTH_ONLY -> stringResource(Res.string.interpolation_unavailable_desktop_only)
        InterpolationUnavailabilityReason.VAPOURSYNTH_NOT_INSTALLED -> stringResource(Res.string.interpolation_unavailable_vapoursynth_missing)
        InterpolationUnavailabilityReason.MVTOOLS_PLUGIN_MISSING -> stringResource(Res.string.interpolation_unavailable_mvtools_missing)
        InterpolationUnavailabilityReason.RIFE_PLUGIN_MISSING -> stringResource(Res.string.interpolation_unavailable_rife_missing)
    }
