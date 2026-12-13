package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.EffectInteractionReason
import com.pilldev.zenith.domain.model.EffectInteractionResolution
import com.pilldev.zenith.domain.model.EnhancerEngine
import com.pilldev.zenith.domain.model.InterpolationAvailabilityValidator
import com.pilldev.zenith.domain.model.InterpolationConflictResolution
import com.pilldev.zenith.domain.model.InterpolationEngine
import com.pilldev.zenith.domain.model.VideoEffectInteractionValidator
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.ui.LocalPlatformInfoProvider
import com.pilldev.zenith.ui.components.EffectConflictBanner
import com.pilldev.zenith.ui.components.EffectInteractionBanner
import com.pilldev.zenith.ui.components.ExpressiveSectionHeader
import com.pilldev.zenith.ui.components.rememberIsMobile
import com.pilldev.zenith.ui.components.rememberVulkanSupported
import com.pilldev.zenith.ui.format.localizedActionLabel
import com.pilldev.zenith.ui.format.localizedMessage
import com.pilldev.zenith.ui.format.localizedSolution
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.interpolation_action_disable
import zenith.core.ui.generated.resources.interpolation_action_switch_to_auto_copy
import zenith.core.ui.generated.resources.interpolation_engine_mpv
import zenith.core.ui.generated.resources.interpolation_engine_mpv_desc
import zenith.core.ui.generated.resources.interpolation_engine_mvtools
import zenith.core.ui.generated.resources.interpolation_engine_mvtools_desc
import zenith.core.ui.generated.resources.interpolation_engine_off
import zenith.core.ui.generated.resources.interpolation_engine_off_desc
import zenith.core.ui.generated.resources.interpolation_engine_rife
import zenith.core.ui.generated.resources.interpolation_engine_rife_desc
import zenith.core.ui.generated.resources.interpolation_switch_to_hw_plus
import zenith.core.ui.generated.resources.player_interpolation_engine_title

private data class EngineItem(
    val engine: InterpolationEngine,
    val title: String,
    val description: String,
)

@Composable
internal fun PlayerInterpolationEngineSection(
    component: PlayerComponent,
    modifier: Modifier = Modifier,
) {
    val settings = component.playerSettingsManager
    val activeEngine by settings.activeInterpolationEngine.collectAsState()
    val mpvConfig by settings.mpvTemporalConfig.collectAsState()
    val mvToolsConfig by settings.mvToolsConfig.collectAsState()
    val rifeConfig by settings.rifeConfig.collectAsState()
    val decoderType by settings.decoderType.collectAsState()
    val vsStatus by settings.vapourSynthStatus.collectAsState()
    val anime4kType by settings.anime4kType.collectAsState()
    val anime4kMode by settings.anime4kMode.collectAsState()
    val isMobile = rememberIsMobile()
    val isDesktop = LocalPlatformInfoProvider.current.platform == AppPlatform.Desktop
    val isVulkanSupported = rememberVulkanSupported()
    val effectiveDecoderType = if (isDesktop && decoderType == "mediacodec") "auto" else decoderType
    val isSoftwareRenderTier by component.player.isSoftwareRenderTier.collectAsState()
    val playbackStats by component.player.playbackStats.collectAsState()
    val runtimeConflict by component.player.interpolationConflict.collectAsState()
    val activeVo = playbackStats.vo.takeIf { it.isNotBlank() }

    val activeAvailability =
        InterpolationAvailabilityValidator.checkEngine(
            engine = activeEngine,
            decoderType = effectiveDecoderType,
            isMobile = isMobile,
            vsStatus = vsStatus,
            isVulkanHardwareSupported = isVulkanSupported,
            isSoftwareRenderTier = isSoftwareRenderTier,
            activeVo = activeVo,
            rifeModel = rifeConfig.model,
            rifeCustomVpyPath = rifeConfig.customVpyPath,
        )
    val effectiveConflict = runtimeConflict ?: activeAvailability.takeIf { !it.isAvailable }
    val isActiveEngineAvailable = effectiveConflict == null

    val deviceCapabilities = com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities.current
    val showVapourSynth = deviceCapabilities.platform == com.pilldev.zenith.domain.model.AppPlatform.Desktop
    val engines = buildList {
        add(
            EngineItem(
                InterpolationEngine.OFF,
                stringResource(Res.string.interpolation_engine_off),
                stringResource(Res.string.interpolation_engine_off_desc),
            ),
        )
        add(
            EngineItem(
                InterpolationEngine.MPV_TEMPORAL,
                stringResource(Res.string.interpolation_engine_mpv),
                stringResource(Res.string.interpolation_engine_mpv_desc),
            ),
        )
        if (showVapourSynth) {
            add(
                EngineItem(
                    InterpolationEngine.MOTION_OPTICAL_FLOW,
                    stringResource(Res.string.interpolation_engine_mvtools),
                    stringResource(Res.string.interpolation_engine_mvtools_desc),
                ),
            )
            add(
                EngineItem(
                    InterpolationEngine.AI_RIFE,
                    stringResource(Res.string.interpolation_engine_rife),
                    stringResource(Res.string.interpolation_engine_rife_desc),
                ),
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        ExpressiveSectionHeader(
            text = stringResource(Res.string.player_interpolation_engine_title),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            engines.forEachIndexed { index, item ->
                val availability = InterpolationAvailabilityValidator.checkEngine(
                    engine = item.engine,
                    decoderType = effectiveDecoderType,
                    isMobile = isMobile,
                    vsStatus = vsStatus,
                    isVulkanHardwareSupported = isVulkanSupported,
                    isSoftwareRenderTier = isSoftwareRenderTier,
                    activeVo = activeVo,
                    rifeModel = rifeConfig.model,
                    rifeCustomVpyPath = rifeConfig.customVpyPath,
                )
                val isSelected = activeEngine == item.engine
                val isEnabled = availability.isAvailable
                val disabledReason = availability.reason?.localizedMessage()
                val disabledSolution = availability.resolution?.localizedSolution()
                val errorText = if (!isEnabled && disabledReason != null) {
                    if (disabledSolution != null) "$disabledReason $disabledSolution" else disabledReason
                } else {
                    null
                }

                PlayerExpressiveOptionRow(
                    selected = isSelected,
                    enabled = isEnabled,
                    title = item.title,
                    subtitle = item.description,
                    errorText = errorText,
                    index = index,
                    count = engines.size,
                    onClick = { settings.setInterpolationEngine(item.engine) },
                )
            }
        }

        val conflictReason = effectiveConflict?.reason?.localizedMessage()
        if (conflictReason != null) {
            val conflictResolution = effectiveConflict.resolution
            val primaryAction: Pair<String, () -> Unit>? =
                when (conflictResolution) {
                    InterpolationConflictResolution.SWITCH_TO_HW_COPY -> {
                        val targetDecoder = if (isDesktop) "auto-copy" else "mediacodec-copy"
                        val label =
                            if (isDesktop) {
                                stringResource(Res.string.interpolation_action_switch_to_auto_copy)
                            } else {
                                stringResource(Res.string.interpolation_switch_to_hw_plus)
                            }
                        label to {
                            settings.setDecoderType(targetDecoder)
                            component.player.updateDecoder(targetDecoder)
                        }
                    }
                    InterpolationConflictResolution.USE_MPV_TEMPORAL ->
                        stringResource(Res.string.interpolation_engine_mpv) to {
                            settings.setInterpolationEngine(InterpolationEngine.MPV_TEMPORAL)
                        }
                    else -> null
                }
            val secondaryAction: Pair<String, () -> Unit>? =
                if (activeEngine != InterpolationEngine.OFF) {
                    stringResource(Res.string.interpolation_action_disable) to {
                        settings.setInterpolationEngine(InterpolationEngine.OFF)
                    }
                } else {
                    null
                }

            Spacer(modifier = Modifier.height(12.dp))
            EffectConflictBanner(
                reason = conflictReason,
                solution = conflictResolution?.localizedSolution(),
                primaryActionLabel = primaryAction?.first,
                onPrimaryAction = primaryAction?.second,
                secondaryActionLabel = secondaryAction?.first,
                onSecondaryAction = secondaryAction?.second,
            )
        }

        AnimatedVisibility(
            visible = activeEngine == InterpolationEngine.MPV_TEMPORAL && isActiveEngineAvailable,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            MpvTemporalOptionsCard(
                config = mpvConfig,
                onConfigChanged = { settings.setMpvTemporalConfig(it) },
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        AnimatedVisibility(
            visible = activeEngine == InterpolationEngine.MOTION_OPTICAL_FLOW && isActiveEngineAvailable,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            MvToolsOptionsCard(
                config = mvToolsConfig,
                onConfigChanged = { settings.setMvToolsConfig(it) },
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        AnimatedVisibility(
            visible = activeEngine == InterpolationEngine.AI_RIFE && isActiveEngineAvailable,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            RifeOptionsCard(
                config = rifeConfig,
                onConfigChanged = { settings.setRifeConfig(it) },
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        if (isActiveEngineAvailable && activeEngine != InterpolationEngine.OFF) {
            val interpolationIssues =
                VideoEffectInteractionValidator
                    .analyze(
                        anime4kType = anime4kType,
                        anime4kMode = anime4kMode,
                        krigBilateralEnabled = false,
                        casSharpenEnabled = false,
                        interpolationEngine = activeEngine,
                        mpvHighQualityScaling = false,
                        debandingEnabled = false,
                        isMobile = isMobile,
                    ).filter {
                        it.reason == EffectInteractionReason.HEAVY_UPSCALER_WITH_RIFE_GPU_OVERLOAD ||
                            it.reason == EffectInteractionReason.UPSCALER_WITH_INTERPOLATION_HIGH_LOAD
                    }
            interpolationIssues.forEach { issue ->
                Spacer(modifier = Modifier.height(12.dp))
                EffectInteractionBanner(
                    severity = issue.severity,
                    reason = issue.reason.localizedMessage(),
                    solution = issue.resolution.localizedSolution(),
                    actionLabel = issue.resolution.localizedActionLabel(),
                    onAction = {
                        when (issue.resolution) {
                            EffectInteractionResolution.SWITCH_TO_LIGHTER_UPSCALER -> {
                                settings.setAnime4kType(EnhancerEngine.RAVU.rawId)
                                component.player.updateAnime4kPreset(EnhancerEngine.RAVU.rawId, anime4kMode)
                            }
                            EffectInteractionResolution.DISABLE_INTERPOLATION -> {
                                settings.setInterpolationEngine(InterpolationEngine.OFF)
                            }
                            else -> Unit
                        }
                    },
                )
            }
        }
    }
}
