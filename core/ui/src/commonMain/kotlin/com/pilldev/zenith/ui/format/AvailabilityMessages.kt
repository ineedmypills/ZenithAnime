package com.pilldev.zenith.ui.format

import androidx.compose.runtime.Composable
import com.pilldev.zenith.domain.model.EffectInteractionReason
import com.pilldev.zenith.domain.model.EffectInteractionResolution
import com.pilldev.zenith.domain.model.InterpolationConflictResolution
import com.pilldev.zenith.domain.model.InterpolationUnavailabilityReason
import com.pilldev.zenith.domain.model.ShaderConflictResolution
import com.pilldev.zenith.domain.model.ShaderUnavailabilityReason
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.interaction_action_disable_ambient
import zenith.core.ui.generated.resources.interaction_action_disable_antiringing
import zenith.core.ui.generated.resources.interaction_action_disable_cas
import zenith.core.ui.generated.resources.interaction_action_disable_debanding
import zenith.core.ui.generated.resources.interaction_action_disable_hq_scaling
import zenith.core.ui.generated.resources.interaction_action_disable_interpolation
import zenith.core.ui.generated.resources.interaction_action_disable_krig
import zenith.core.ui.generated.resources.interaction_action_reset_sharpness
import zenith.core.ui.generated.resources.interaction_action_switch_c4f16
import zenith.core.ui.generated.resources.interaction_action_switch_optimal
import zenith.core.ui.generated.resources.interaction_action_switch_ravu
import zenith.core.ui.generated.resources.interaction_ambient_heavy_upscaler_mobile
import zenith.core.ui.generated.resources.interaction_antiringing_redundant_shaders
import zenith.core.ui.generated.resources.interaction_artcnn_c4f32_mobile
import zenith.core.ui.generated.resources.interaction_cas_with_anime4k_sharp
import zenith.core.ui.generated.resources.interaction_cas_with_mpv_sharpen
import zenith.core.ui.generated.resources.interaction_cas_with_ultra_deblur
import zenith.core.ui.generated.resources.interaction_cas_with_ultra_fsr
import zenith.core.ui.generated.resources.interaction_deband_with_cas
import zenith.core.ui.generated.resources.interaction_heavy_anime4k_mobile
import zenith.core.ui.generated.resources.interaction_heavy_upscaler_with_rife
import zenith.core.ui.generated.resources.interaction_hq_scaling_with_upscaler
import zenith.core.ui.generated.resources.interaction_krig_overrides_cscale
import zenith.core.ui.generated.resources.interaction_krig_with_ultra_ssh
import zenith.core.ui.generated.resources.interaction_sharpen_ignored_gpu_next
import zenith.core.ui.generated.resources.interaction_solution_anime4k_optimal
import zenith.core.ui.generated.resources.interaction_solution_artcnn_c4f16
import zenith.core.ui.generated.resources.interaction_solution_disable_ambient
import zenith.core.ui.generated.resources.interaction_solution_disable_antiringing
import zenith.core.ui.generated.resources.interaction_solution_disable_cas
import zenith.core.ui.generated.resources.interaction_solution_disable_debanding
import zenith.core.ui.generated.resources.interaction_solution_disable_hq_scaling
import zenith.core.ui.generated.resources.interaction_solution_disable_interpolation
import zenith.core.ui.generated.resources.interaction_solution_disable_krig
import zenith.core.ui.generated.resources.interaction_solution_lighter_upscaler
import zenith.core.ui.generated.resources.interaction_solution_reset_sharpness
import zenith.core.ui.generated.resources.interaction_upscaler_with_interpolation
import zenith.core.ui.generated.resources.interpolation_solution_check_gpu_drivers
import zenith.core.ui.generated.resources.interpolation_solution_disable
import zenith.core.ui.generated.resources.interpolation_solution_install_mvtools
import zenith.core.ui.generated.resources.interpolation_solution_install_rife
import zenith.core.ui.generated.resources.interpolation_solution_install_vapoursynth
import zenith.core.ui.generated.resources.interpolation_solution_select_rife_model
import zenith.core.ui.generated.resources.interpolation_solution_switch_to_hw_copy
import zenith.core.ui.generated.resources.interpolation_solution_use_mpv_temporal
import zenith.core.ui.generated.resources.interpolation_solution_use_vapoursynth_or_disable
import zenith.core.ui.generated.resources.interpolation_unavailable_custom_vpy_missing
import zenith.core.ui.generated.resources.interpolation_unavailable_desktop_only
import zenith.core.ui.generated.resources.interpolation_unavailable_direct_hwdec
import zenith.core.ui.generated.resources.interpolation_unavailable_libmpv_no_display_sync
import zenith.core.ui.generated.resources.interpolation_unavailable_mediacodec_hint
import zenith.core.ui.generated.resources.interpolation_unavailable_mpv_apply_failed
import zenith.core.ui.generated.resources.interpolation_unavailable_mvtools_missing
import zenith.core.ui.generated.resources.interpolation_unavailable_rife_missing
import zenith.core.ui.generated.resources.interpolation_unavailable_software_renderer
import zenith.core.ui.generated.resources.interpolation_unavailable_vapoursynth_missing
import zenith.core.ui.generated.resources.interpolation_unavailable_vpy_write_failed
import zenith.core.ui.generated.resources.interpolation_unavailable_vulkan_hardware
import zenith.core.ui.generated.resources.shader_solution_check_gpu_drivers
import zenith.core.ui.generated.resources.shader_solution_choose_lighter_engine
import zenith.core.ui.generated.resources.shader_solution_disable_shader
import zenith.core.ui.generated.resources.shader_solution_disable_vulkan
import zenith.core.ui.generated.resources.shader_solution_enable_gpu_next
import zenith.core.ui.generated.resources.shader_solution_enable_gpu_next_and_vulkan
import zenith.core.ui.generated.resources.shader_solution_enable_vulkan
import zenith.core.ui.generated.resources.shader_solution_lower_resolution
import zenith.core.ui.generated.resources.shader_solution_restart_player
import zenith.core.ui.generated.resources.shader_solution_switch_to_hw_copy
import zenith.core.ui.generated.resources.shader_unavailable_backend_restart
import zenith.core.ui.generated.resources.shader_unavailable_file_missing
import zenith.core.ui.generated.resources.shader_unavailable_gpu_next_disabled
import zenith.core.ui.generated.resources.shader_unavailable_mediacodec
import zenith.core.ui.generated.resources.shader_unavailable_mediacodec_hint
import zenith.core.ui.generated.resources.shader_unavailable_mpv_apply_failed
import zenith.core.ui.generated.resources.shader_unavailable_resolution_mobile
import zenith.core.ui.generated.resources.shader_unavailable_software_renderer
import zenith.core.ui.generated.resources.shader_unavailable_vulkan_disabled
import zenith.core.ui.generated.resources.shader_unavailable_vulkan_hardware
import zenith.core.ui.generated.resources.shader_unavailable_vulkan_requires_gpu_next

@Composable
public fun ShaderUnavailabilityReason.localizedMessage(): String =
    when (this) {
        ShaderUnavailabilityReason.MEDIACODEC_DIRECT_WITH_HINT -> stringResource(Res.string.shader_unavailable_mediacodec_hint)
        ShaderUnavailabilityReason.MEDIACODEC_DIRECT -> stringResource(Res.string.shader_unavailable_mediacodec)
        ShaderUnavailabilityReason.VULKAN_HARDWARE_UNSUPPORTED -> stringResource(Res.string.shader_unavailable_vulkan_hardware)
        ShaderUnavailabilityReason.VULKAN_SETTING_DISABLED -> stringResource(Res.string.shader_unavailable_vulkan_disabled)
        ShaderUnavailabilityReason.GPU_NEXT_DISABLED -> stringResource(Res.string.shader_unavailable_gpu_next_disabled)
        ShaderUnavailabilityReason.VULKAN_REQUIRES_GPU_NEXT -> stringResource(Res.string.shader_unavailable_vulkan_requires_gpu_next)
        ShaderUnavailabilityReason.SOFTWARE_RENDERER_ACTIVE -> stringResource(Res.string.shader_unavailable_software_renderer)
        ShaderUnavailabilityReason.VIDEO_RESOLUTION_TOO_HIGH_MOBILE -> stringResource(Res.string.shader_unavailable_resolution_mobile)
        ShaderUnavailabilityReason.BACKEND_RESTART_REQUIRED -> stringResource(Res.string.shader_unavailable_backend_restart)
        ShaderUnavailabilityReason.SHADER_FILE_MISSING -> stringResource(Res.string.shader_unavailable_file_missing)
        ShaderUnavailabilityReason.MPV_APPLY_FAILED -> stringResource(Res.string.shader_unavailable_mpv_apply_failed)
    }

@Composable
public fun ShaderConflictResolution.localizedSolution(): String =
    when (this) {
        ShaderConflictResolution.SWITCH_TO_HW_COPY -> stringResource(Res.string.shader_solution_switch_to_hw_copy)
        ShaderConflictResolution.ENABLE_GPU_NEXT -> stringResource(Res.string.shader_solution_enable_gpu_next)
        ShaderConflictResolution.ENABLE_VULKAN -> stringResource(Res.string.shader_solution_enable_vulkan)
        ShaderConflictResolution.ENABLE_GPU_NEXT_AND_VULKAN -> stringResource(Res.string.shader_solution_enable_gpu_next_and_vulkan)
        ShaderConflictResolution.DISABLE_VULKAN -> stringResource(Res.string.shader_solution_disable_vulkan)
        ShaderConflictResolution.RESTART_PLAYER -> stringResource(Res.string.shader_solution_restart_player)
        ShaderConflictResolution.LOWER_VIDEO_RESOLUTION -> stringResource(Res.string.shader_solution_lower_resolution)
        ShaderConflictResolution.CHOOSE_LIGHTER_ENGINE -> stringResource(Res.string.shader_solution_choose_lighter_engine)
        ShaderConflictResolution.DISABLE_SHADER -> stringResource(Res.string.shader_solution_disable_shader)
        ShaderConflictResolution.CHECK_GPU_DRIVERS -> stringResource(Res.string.shader_solution_check_gpu_drivers)
    }

@Composable
public fun InterpolationUnavailabilityReason.localizedMessage(): String =
    when (this) {
        InterpolationUnavailabilityReason.MEDIACODEC_DIRECT -> stringResource(Res.string.interpolation_unavailable_mediacodec_hint)
        InterpolationUnavailabilityReason.DESKTOP_VAPOURSYNTH_ONLY -> stringResource(Res.string.interpolation_unavailable_desktop_only)
        InterpolationUnavailabilityReason.VAPOURSYNTH_NOT_INSTALLED -> stringResource(Res.string.interpolation_unavailable_vapoursynth_missing)
        InterpolationUnavailabilityReason.MVTOOLS_PLUGIN_MISSING -> stringResource(Res.string.interpolation_unavailable_mvtools_missing)
        InterpolationUnavailabilityReason.RIFE_PLUGIN_MISSING -> stringResource(Res.string.interpolation_unavailable_rife_missing)
        InterpolationUnavailabilityReason.DIRECT_HWDEC_INCOMPATIBLE_WITH_VAPOURSYNTH ->
            stringResource(Res.string.interpolation_unavailable_direct_hwdec)
        InterpolationUnavailabilityReason.SOFTWARE_RENDERER_ACTIVE ->
            stringResource(Res.string.interpolation_unavailable_software_renderer)
        InterpolationUnavailabilityReason.LIBMPV_NO_DISPLAY_SYNC ->
            stringResource(Res.string.interpolation_unavailable_libmpv_no_display_sync)
        InterpolationUnavailabilityReason.VULKAN_HARDWARE_UNSUPPORTED ->
            stringResource(Res.string.interpolation_unavailable_vulkan_hardware)
        InterpolationUnavailabilityReason.VPY_SCRIPT_WRITE_FAILED ->
            stringResource(Res.string.interpolation_unavailable_vpy_write_failed)
        InterpolationUnavailabilityReason.MPV_APPLY_FAILED ->
            stringResource(Res.string.interpolation_unavailable_mpv_apply_failed)
    }

@Composable
public fun InterpolationConflictResolution.localizedSolution(): String =
    when (this) {
        InterpolationConflictResolution.SWITCH_TO_HW_COPY -> stringResource(Res.string.interpolation_solution_switch_to_hw_copy)
        InterpolationConflictResolution.USE_MPV_TEMPORAL -> stringResource(Res.string.interpolation_solution_use_mpv_temporal)
        InterpolationConflictResolution.USE_VAPOURSYNTH_OR_DISABLE ->
            stringResource(Res.string.interpolation_solution_use_vapoursynth_or_disable)
        InterpolationConflictResolution.INSTALL_VAPOURSYNTH -> stringResource(Res.string.interpolation_solution_install_vapoursynth)
        InterpolationConflictResolution.INSTALL_MVTOOLS -> stringResource(Res.string.interpolation_solution_install_mvtools)
        InterpolationConflictResolution.INSTALL_RIFE -> stringResource(Res.string.interpolation_solution_install_rife)
        InterpolationConflictResolution.CHECK_GPU_DRIVERS -> stringResource(Res.string.interpolation_solution_check_gpu_drivers)
        InterpolationConflictResolution.DISABLE_INTERPOLATION -> stringResource(Res.string.interpolation_solution_disable)
    }

@Composable
public fun EffectInteractionReason.localizedMessage(): String =
    when (this) {
        EffectInteractionReason.CAS_REDUNDANT_WITH_ANIME4K_ULTRA_FSR ->
            stringResource(Res.string.interaction_cas_with_ultra_fsr)
        EffectInteractionReason.CAS_DOUBLE_SHARPEN_WITH_ULTRA_DEBLUR ->
            stringResource(Res.string.interaction_cas_with_ultra_deblur)
        EffectInteractionReason.CAS_CONFLICTS_WITH_MPV_SHARPEN ->
            stringResource(Res.string.interaction_cas_with_mpv_sharpen)
        EffectInteractionReason.CAS_WITH_ANIME4K_SHARP_RINGING ->
            stringResource(Res.string.interaction_cas_with_anime4k_sharp)
        EffectInteractionReason.DEBAND_GRAIN_AMPLIFIED_BY_CAS ->
            stringResource(Res.string.interaction_deband_with_cas)
        EffectInteractionReason.KRIG_OVERRIDES_MPV_CSCALE ->
            stringResource(Res.string.interaction_krig_overrides_cscale)
        EffectInteractionReason.KRIG_WITH_ULTRA_SSH_CHROMA_DEBLUR ->
            stringResource(Res.string.interaction_krig_with_ultra_ssh)
        EffectInteractionReason.HQ_SCALING_REDUNDANT_WITH_UPSCALER ->
            stringResource(Res.string.interaction_hq_scaling_with_upscaler)
        EffectInteractionReason.HEAVY_UPSCALER_WITH_RIFE_GPU_OVERLOAD ->
            stringResource(Res.string.interaction_heavy_upscaler_with_rife)
        EffectInteractionReason.UPSCALER_WITH_INTERPOLATION_HIGH_LOAD ->
            stringResource(Res.string.interaction_upscaler_with_interpolation)
        EffectInteractionReason.ARTCNN_C4F32_HEAVY_ON_MOBILE ->
            stringResource(Res.string.interaction_artcnn_c4f32_mobile)
        EffectInteractionReason.HEAVY_ANIME4K_ON_MOBILE ->
            stringResource(Res.string.interaction_heavy_anime4k_mobile)
        EffectInteractionReason.SHARPEN_IGNORED_ON_GPU_NEXT ->
            stringResource(Res.string.interaction_sharpen_ignored_gpu_next)
        EffectInteractionReason.ANTIRINGING_REDUNDANT_WITH_SHADERS ->
            stringResource(Res.string.interaction_antiringing_redundant_shaders)
        EffectInteractionReason.AMBIENT_WITH_HEAVY_UPSCALER_MOBILE ->
            stringResource(Res.string.interaction_ambient_heavy_upscaler_mobile)
    }

@Composable
public fun EffectInteractionResolution.localizedSolution(): String =
    when (this) {
        EffectInteractionResolution.DISABLE_AMD_CAS -> stringResource(Res.string.interaction_solution_disable_cas)
        EffectInteractionResolution.DISABLE_KRIG_BILATERAL -> stringResource(Res.string.interaction_solution_disable_krig)
        EffectInteractionResolution.DISABLE_HQ_SCALING -> stringResource(Res.string.interaction_solution_disable_hq_scaling)
        EffectInteractionResolution.DISABLE_ANTIRINGING -> stringResource(Res.string.interaction_solution_disable_antiringing)
        EffectInteractionResolution.DISABLE_DEBANDING -> stringResource(Res.string.interaction_solution_disable_debanding)
        EffectInteractionResolution.DISABLE_INTERPOLATION -> stringResource(Res.string.interaction_solution_disable_interpolation)
        EffectInteractionResolution.DISABLE_AMBIENT_MODE -> stringResource(Res.string.interaction_solution_disable_ambient)
        EffectInteractionResolution.SWITCH_TO_LIGHTER_UPSCALER -> stringResource(Res.string.interaction_solution_lighter_upscaler)
        EffectInteractionResolution.SWITCH_ARTCNN_TO_C4F16 -> stringResource(Res.string.interaction_solution_artcnn_c4f16)
        EffectInteractionResolution.SWITCH_ANIME4K_TO_OPTIMAL -> stringResource(Res.string.interaction_solution_anime4k_optimal)
        EffectInteractionResolution.RESET_MPV_SHARPNESS -> stringResource(Res.string.interaction_solution_reset_sharpness)
    }

@Composable
public fun EffectInteractionResolution.localizedActionLabel(): String =
    when (this) {
        EffectInteractionResolution.DISABLE_AMD_CAS -> stringResource(Res.string.interaction_action_disable_cas)
        EffectInteractionResolution.DISABLE_KRIG_BILATERAL -> stringResource(Res.string.interaction_action_disable_krig)
        EffectInteractionResolution.DISABLE_HQ_SCALING -> stringResource(Res.string.interaction_action_disable_hq_scaling)
        EffectInteractionResolution.DISABLE_ANTIRINGING -> stringResource(Res.string.interaction_action_disable_antiringing)
        EffectInteractionResolution.DISABLE_DEBANDING -> stringResource(Res.string.interaction_action_disable_debanding)
        EffectInteractionResolution.DISABLE_INTERPOLATION -> stringResource(Res.string.interaction_action_disable_interpolation)
        EffectInteractionResolution.DISABLE_AMBIENT_MODE -> stringResource(Res.string.interaction_action_disable_ambient)
        EffectInteractionResolution.SWITCH_TO_LIGHTER_UPSCALER -> stringResource(Res.string.interaction_action_switch_ravu)
        EffectInteractionResolution.SWITCH_ARTCNN_TO_C4F16 -> stringResource(Res.string.interaction_action_switch_c4f16)
        EffectInteractionResolution.SWITCH_ANIME4K_TO_OPTIMAL -> stringResource(Res.string.interaction_action_switch_optimal)
        EffectInteractionResolution.RESET_MPV_SHARPNESS -> stringResource(Res.string.interaction_action_reset_sharpness)
    }
