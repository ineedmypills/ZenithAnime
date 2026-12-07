package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime4kPreset
import com.pilldev.zenith.domain.model.Anime4kUltraMode
import com.pilldev.zenith.domain.model.Anime4kUltraPreset
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.ArtCnnModel
import com.pilldev.zenith.domain.model.EffectInteractionResolution
import com.pilldev.zenith.domain.model.EnhancerEngine
import com.pilldev.zenith.domain.model.GpuProfile
import com.pilldev.zenith.domain.model.InterpolationEngine
import com.pilldev.zenith.domain.model.ShaderAvailabilityValidator
import com.pilldev.zenith.domain.model.VideoEffectInteractionValidator
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.LocalPlatformInfoProvider
import com.pilldev.zenith.ui.components.EffectInteractionBanner
import com.pilldev.zenith.ui.components.rememberVulkanSupported
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.format.localizedActionLabel
import com.pilldev.zenith.ui.format.localizedMessage
import com.pilldev.zenith.ui.format.localizedSolution
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.anime4k_ultra_chip_dbh
import zenith.core.ui.generated.resources.anime4k_ultra_chip_dbh_sharp
import zenith.core.ui.generated.resources.anime4k_ultra_chip_dbl
import zenith.core.ui.generated.resources.anime4k_ultra_chip_dbm
import zenith.core.ui.generated.resources.anime4k_ultra_chip_sh
import zenith.core.ui.generated.resources.anime4k_ultra_chip_ssh
import zenith.core.ui.generated.resources.anime4k_ultra_mode_base
import zenith.core.ui.generated.resources.anime4k_ultra_mode_base_desc
import zenith.core.ui.generated.resources.anime4k_ultra_mode_deblur
import zenith.core.ui.generated.resources.anime4k_ultra_mode_deblur_desc
import zenith.core.ui.generated.resources.anime4k_ultra_mode_sharp
import zenith.core.ui.generated.resources.anime4k_ultra_mode_sharp_desc
import zenith.core.ui.generated.resources.anime4k_ultra_preset_title
import zenith.core.ui.generated.resources.anime4k_ultra_sub_deblur_title
import zenith.core.ui.generated.resources.anime4k_ultra_sub_sharp_title
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_a
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_a_desc
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_aa
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_aa_desc
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_b
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_b_desc
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_bb
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_bb_desc
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_c
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_c_desc
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_ca
import zenith.core.ui.generated.resources.player_shader_anime4k_mode_ca_desc
import zenith.core.ui.generated.resources.player_shader_anime4k_preset_title
import zenith.core.ui.generated.resources.player_shader_artcnn_c4f16
import zenith.core.ui.generated.resources.player_shader_artcnn_c4f16_desc
import zenith.core.ui.generated.resources.player_shader_artcnn_c4f32
import zenith.core.ui.generated.resources.player_shader_artcnn_c4f32_desc
import zenith.core.ui.generated.resources.player_shader_artcnn_model_title
import zenith.core.ui.generated.resources.player_shader_gpu_profile_high
import zenith.core.ui.generated.resources.player_shader_gpu_profile_light
import zenith.core.ui.generated.resources.player_shader_gpu_profile_maximum
import zenith.core.ui.generated.resources.player_shader_gpu_profile_optimal
import zenith.core.ui.generated.resources.player_shader_gpu_profile_title

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayerShaderSettingsTab(
    component: PlayerComponent,
    state: PlayerStore.State,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val playerSettingsManager = component.playerSettingsManager

    val anime4kType by playerSettingsManager.anime4kType.collectAsState()
    val anime4kMode by playerSettingsManager.anime4kMode.collectAsState()
    val decoderType by playerSettingsManager.decoderType.collectAsState()
    val useGpuNext by playerSettingsManager.useGpuNext.collectAsState()
    val useVulkan by playerSettingsManager.useVulkan.collectAsState()
    val krigBilateralEnabled by playerSettingsManager.krigBilateralEnabled.collectAsState()
    val casSharpenEnabled by playerSettingsManager.casSharpenEnabled.collectAsState()
    val interpolationEngine by playerSettingsManager.activeInterpolationEngine.collectAsState()
    val mpvHqScaling by playerSettingsManager.mpvHighQualityScaling.collectAsState()
    val mpvAntiRinging by playerSettingsManager.mpvAntiRinging.collectAsState()
    val ambientModeEnabled by playerSettingsManager.ambientModeEnabled.collectAsState()
    val debandingEnabled by playerSettingsManager.debandingEnabled.collectAsState()
    val sharpnessVal by playerSettingsManager.sharpnessVal.collectAsState()
    val isVulkanHardwareSupported = rememberVulkanSupported()
    val isDesktop = LocalPlatformInfoProvider.current.platform == AppPlatform.Desktop
    val isHwDecoder = !isDesktop && decoderType == "mediacodec"
    val effectiveDecoderType = if (isDesktop && decoderType == "mediacodec") "auto" else decoderType

    val activeEngine = EnhancerEngine.fromRawId(anime4kType)
    val interactionIssues =
        VideoEffectInteractionValidator.analyze(
            anime4kType = anime4kType,
            anime4kMode = anime4kMode,
            krigBilateralEnabled = krigBilateralEnabled,
            casSharpenEnabled = casSharpenEnabled,
            interpolationEngine = interpolationEngine,
            mpvHighQualityScaling = mpvHqScaling,
            debandingEnabled = debandingEnabled,
            sharpnessVal = sharpnessVal,
            useGpuNext = useGpuNext,
            isMobile = !isDesktop,
            mpvAntiRinging = mpvAntiRinging,
            ambientModeEnabled = ambientModeEnabled,
        )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val deviceCapabilities = com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities.current
        val shaderCompat = remember(deviceCapabilities, effectiveDecoderType, activeEngine) {
            com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
                optionId = com.pilldev.zenith.domain.model.AppOptionId.ANIME4K_SHADERS,
                capabilities = deviceCapabilities,
                providers = com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
                input = com.pilldev.zenith.domain.model.OptionCompatibilityInput(
                    hwdec = effectiveDecoderType,
                    anime4kMode = anime4kMode,
                ),
            )
        }
        val ambientCompat = remember(deviceCapabilities, ambientModeEnabled) {
            com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
                optionId = com.pilldev.zenith.domain.model.AppOptionId.AMBIENT_ANAMORPHIC,
                capabilities = deviceCapabilities,
                providers = com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
                input = com.pilldev.zenith.domain.model.OptionCompatibilityInput(
                    ambientAnamorphicEnabled = ambientModeEnabled,
                ),
            )
        }
        val allAdvisories = buildList {
            if (activeEngine != EnhancerEngine.OFF) {
                addAll((shaderCompat as? com.pilldev.zenith.domain.model.OptionAvailability.Available)?.advisories.orEmpty())
            }
            addAll((ambientCompat as? com.pilldev.zenith.domain.model.OptionAvailability.Available)?.advisories.orEmpty())
        }
        if (allAdvisories.isNotEmpty()) {
            com.pilldev.zenith.ui.compatibility.OptionAdvisoryBanner(
                advisories = allAdvisories,
                testTag = "advisory_player_shaders",
            )
        }

        PlayerShaderEngineSection(component = component)

        if (activeEngine != EnhancerEngine.OFF && !isHwDecoder) {
            when (activeEngine) {
                EnhancerEngine.ANIME4K -> {
                    Text(
                        text = stringResource(Res.string.player_shader_anime4k_preset_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    val anime4kPresets = listOf(
                        Anime4kPreset.MODE_A to (stringResource(Res.string.player_shader_anime4k_mode_a) to stringResource(Res.string.player_shader_anime4k_mode_a_desc)),
                        Anime4kPreset.MODE_B to (stringResource(Res.string.player_shader_anime4k_mode_b) to stringResource(Res.string.player_shader_anime4k_mode_b_desc)),
                        Anime4kPreset.MODE_C to (stringResource(Res.string.player_shader_anime4k_mode_c) to stringResource(Res.string.player_shader_anime4k_mode_c_desc)),
                        Anime4kPreset.MODE_A_A to (stringResource(Res.string.player_shader_anime4k_mode_aa) to stringResource(Res.string.player_shader_anime4k_mode_aa_desc)),
                        Anime4kPreset.MODE_B_B to (stringResource(Res.string.player_shader_anime4k_mode_bb) to stringResource(Res.string.player_shader_anime4k_mode_bb_desc)),
                        Anime4kPreset.MODE_C_A to (stringResource(Res.string.player_shader_anime4k_mode_ca) to stringResource(Res.string.player_shader_anime4k_mode_ca_desc)),
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(modifier = Modifier.padding(8.dp).selectableGroup()) {
                            anime4kPresets.forEach { (preset, texts) ->
                                val isSelected = anime4kType == preset.rawId
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false)
                                        .selectable(
                                            selected = isSelected,
                                            role = Role.RadioButton,
                                            onClick = {
                                                playerSettingsManager.setAnime4kType(preset.rawId)
                                                component.player.updateAnime4kPreset(preset.rawId, anime4kMode)
                                            },
                                        ).minimumInteractiveComponentSize()
                                        .padding(vertical = 6.dp, horizontal = 8.dp),
                                ) {
                                    RadioButton(selected = isSelected, onClick = null)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = texts.first,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = texts.second,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(Res.string.player_shader_gpu_profile_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    val gpuProfiles = listOf(
                        GpuProfile.LIGHT.rawId to stringResource(Res.string.player_shader_gpu_profile_light),
                        GpuProfile.OPTIMAL.rawId to stringResource(Res.string.player_shader_gpu_profile_optimal),
                        GpuProfile.HIGH.rawId to stringResource(Res.string.player_shader_gpu_profile_high),
                        GpuProfile.MAXIMUM.rawId to stringResource(Res.string.player_shader_gpu_profile_maximum),
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(modifier = Modifier.padding(8.dp).selectableGroup()) {
                            gpuProfiles.forEach { (profileId, title) ->
                                val isSelected = anime4kMode == profileId
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false)
                                        .selectable(
                                            selected = isSelected,
                                            role = Role.RadioButton,
                                            onClick = {
                                                playerSettingsManager.setAnime4kMode(profileId)
                                                component.player.updateAnime4kPreset(anime4kType, profileId)
                                            },
                                        ).minimumInteractiveComponentSize()
                                        .padding(vertical = 6.dp, horizontal = 8.dp),
                                ) {
                                    RadioButton(selected = isSelected, onClick = null)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
                EnhancerEngine.ANIME4K_ULTRA -> {
                    Text(
                        text = stringResource(Res.string.anime4k_ultra_preset_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    val selectedUltra = Anime4kUltraPreset.fromRawId(anime4kMode)
                    val ultraModes = listOf(
                        Anime4kUltraMode.BASE to (stringResource(Res.string.anime4k_ultra_mode_base) to stringResource(Res.string.anime4k_ultra_mode_base_desc)),
                        Anime4kUltraMode.DEBLUR to (stringResource(Res.string.anime4k_ultra_mode_deblur) to stringResource(Res.string.anime4k_ultra_mode_deblur_desc)),
                        Anime4kUltraMode.SHARP to (stringResource(Res.string.anime4k_ultra_mode_sharp) to stringResource(Res.string.anime4k_ultra_mode_sharp_desc)),
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(modifier = Modifier.padding(8.dp).selectableGroup()) {
                            ultraModes.forEach { (mode, texts) ->
                                val isSelected = selectedUltra.mode == mode
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false)
                                        .selectable(
                                            selected = isSelected,
                                            role = Role.RadioButton,
                                            onClick = {
                                                val target = if (selectedUltra.mode == mode) selectedUltra else Anime4kUltraPreset.defaultFor(mode)
                                                playerSettingsManager.setAnime4kMode(target.rawId)
                                                component.player.updateAnime4kPreset(EnhancerEngine.ANIME4K_ULTRA.rawId, target.rawId)
                                            },
                                        ).minimumInteractiveComponentSize()
                                        .padding(vertical = 6.dp, horizontal = 8.dp),
                                ) {
                                    RadioButton(selected = isSelected, onClick = null)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = texts.first,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = texts.second,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val subPresets = Anime4kUltraPreset.presetsFor(selectedUltra.mode)
                    if (subPresets.size > 1) {
                        val subTitle =
                            if (selectedUltra.mode == Anime4kUltraMode.DEBLUR) {
                                stringResource(Res.string.anime4k_ultra_sub_deblur_title)
                            } else {
                                stringResource(Res.string.anime4k_ultra_sub_sharp_title)
                            }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = subTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth().selectableGroup(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    subPresets.forEach { preset ->
                                        val label =
                                            when (preset) {
                                                Anime4kUltraPreset.DBL -> stringResource(Res.string.anime4k_ultra_chip_dbl)
                                                Anime4kUltraPreset.DBM -> stringResource(Res.string.anime4k_ultra_chip_dbm)
                                                Anime4kUltraPreset.DBH -> stringResource(Res.string.anime4k_ultra_chip_dbh)
                                                Anime4kUltraPreset.DBH_SHARP -> stringResource(Res.string.anime4k_ultra_chip_dbh_sharp)
                                                Anime4kUltraPreset.SH -> stringResource(Res.string.anime4k_ultra_chip_sh)
                                                Anime4kUltraPreset.SSH -> stringResource(Res.string.anime4k_ultra_chip_ssh)
                                                Anime4kUltraPreset.BASE -> stringResource(Res.string.anime4k_ultra_mode_base)
                                            }
                                        FilterChip(
                                            selected = selectedUltra == preset,
                                            onClick = {
                                                playerSettingsManager.setAnime4kMode(preset.rawId)
                                                component.player.updateAnime4kPreset(EnhancerEngine.ANIME4K_ULTRA.rawId, preset.rawId)
                                            },
                                            label = { Text(text = label, maxLines = 1, softWrap = false) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .zenithFocusRing(shape = MaterialTheme.shapes.small, focusable = false),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                EnhancerEngine.ART_CNN -> {
                    Text(
                        text = stringResource(Res.string.player_shader_artcnn_model_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    val artCnnModels = listOf(
                        ArtCnnModel.C4F16_FAST to (stringResource(Res.string.player_shader_artcnn_c4f16) to stringResource(Res.string.player_shader_artcnn_c4f16_desc)),
                        ArtCnnModel.C4F32_HQ to (stringResource(Res.string.player_shader_artcnn_c4f32) to stringResource(Res.string.player_shader_artcnn_c4f32_desc)),
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(modifier = Modifier.padding(8.dp).selectableGroup()) {
                            artCnnModels.forEach { (model, texts) ->
                                val availability = ShaderAvailabilityValidator.checkArtCnnModel(
                                    model = model,
                                    decoderType = effectiveDecoderType,
                                    useGpuNext = useGpuNext,
                                    useVulkan = useVulkan,
                                    isVulkanHardwareSupported = isVulkanHardwareSupported,
                                )
                                val isSelected = anime4kMode == model.rawId
                                val isEnabled = availability.isAvailable

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .zenithFocusRing(shape = MaterialTheme.shapes.small, enabled = isEnabled, focusable = false)
                                        .selectable(
                                            selected = isSelected,
                                            enabled = isEnabled,
                                            role = Role.RadioButton,
                                            onClick = {
                                                playerSettingsManager.setAnime4kMode(model.rawId)
                                                component.player.updateAnime4kPreset(EnhancerEngine.ART_CNN.rawId, model.rawId)
                                            },
                                        ).minimumInteractiveComponentSize()
                                        .padding(vertical = 6.dp, horizontal = 8.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        RadioButton(selected = isSelected, onClick = null, enabled = isEnabled)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = texts.first,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                color = when {
                                                    !isEnabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                            Text(
                                                text = texts.second,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isEnabled) 1.0f else 0.38f),
                                            )
                                        }
                                    }
                                    val reason = availability.reason?.localizedMessage()
                                    if (!isEnabled && reason != null) {
                                        Text(
                                            text = reason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.padding(start = 36.dp, top = 2.dp, bottom = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }
        }

        PlayerShaderPostProcessingSection(component = component)

        interactionIssues.forEach { issue ->
            EffectInteractionBanner(
                severity = issue.severity,
                reason = issue.reason.localizedMessage(),
                solution = issue.resolution.localizedSolution(),
                actionLabel = issue.resolution.localizedActionLabel(),
                onAction = {
                    when (issue.resolution) {
                        EffectInteractionResolution.DISABLE_AMD_CAS -> {
                            playerSettingsManager.setCasSharpenEnabled(false)
                            component.player.updateAnime4kPostFilters(darken = false, thin = false, deblur = false)
                        }
                        EffectInteractionResolution.DISABLE_KRIG_BILATERAL -> {
                            playerSettingsManager.setKrigBilateralEnabled(false)
                            component.player.updateAnime4kPostFilters(darken = false, thin = false, deblur = false)
                        }
                        EffectInteractionResolution.DISABLE_HQ_SCALING -> {
                            playerSettingsManager.setMpvHighQualityScaling(false)
                        }
                        EffectInteractionResolution.DISABLE_ANTIRINGING -> {
                            playerSettingsManager.setMpvAntiRinging(false)
                        }
                        EffectInteractionResolution.DISABLE_DEBANDING -> {
                            playerSettingsManager.setDebandingEnabled(false)
                        }
                        EffectInteractionResolution.DISABLE_INTERPOLATION -> {
                            playerSettingsManager.setInterpolationEngine(InterpolationEngine.OFF)
                        }
                        EffectInteractionResolution.DISABLE_AMBIENT_MODE -> {
                            playerSettingsManager.setAmbientModeEnabled(false)
                        }
                        EffectInteractionResolution.SWITCH_TO_LIGHTER_UPSCALER -> {
                            playerSettingsManager.setAnime4kType(EnhancerEngine.RAVU.rawId)
                            component.player.updateAnime4kPreset(EnhancerEngine.RAVU.rawId, anime4kMode)
                        }
                        EffectInteractionResolution.SWITCH_ARTCNN_TO_C4F16 -> {
                            playerSettingsManager.setAnime4kMode(ArtCnnModel.C4F16_FAST.rawId)
                            component.player.updateAnime4kPreset(EnhancerEngine.ART_CNN.rawId, ArtCnnModel.C4F16_FAST.rawId)
                        }
                        EffectInteractionResolution.SWITCH_ANIME4K_TO_OPTIMAL -> {
                            playerSettingsManager.setAnime4kMode(GpuProfile.OPTIMAL.rawId)
                            component.player.updateAnime4kPreset(anime4kType, GpuProfile.OPTIMAL.rawId)
                        }
                        EffectInteractionResolution.RESET_MPV_SHARPNESS -> {
                            playerSettingsManager.setSharpnessVal(0)
                        }
                    }
                },
            )
        }
    }
}
