package com.pilldev.zenith.feature.onboarding.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.EnhancerEngine
import com.pilldev.zenith.feature.onboarding.store.normalizeOnboardingDecoderType
import com.pilldev.zenith.ui.components.rememberVulkanSupported
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.nestedCornerShape
import com.pilldev.zenith.ui.theme.zenithMotion
import com.pilldev.zenith.ui.theme.zenithShapes
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.onboarding_auto_skip_opening
import zenith.core.ui.generated.resources.onboarding_auto_skip_opening_desc
import zenith.core.ui.generated.resources.onboarding_debanding_desc
import zenith.core.ui.generated.resources.onboarding_debanding_title
import zenith.core.ui.generated.resources.onboarding_decoder_hw_desc
import zenith.core.ui.generated.resources.onboarding_decoder_hw_plus_desc
import zenith.core.ui.generated.resources.onboarding_decoder_sw_desc
import zenith.core.ui.generated.resources.onboarding_decoder_title
import zenith.core.ui.generated.resources.onboarding_playback_section_title
import zenith.core.ui.generated.resources.onboarding_player
import zenith.core.ui.generated.resources.onboarding_player_subtitle
import zenith.core.ui.generated.resources.onboarding_postprocessing_hw_disabled
import zenith.core.ui.generated.resources.onboarding_seek_step
import zenith.core.ui.generated.resources.onboarding_skip_duration
import zenith.core.ui.generated.resources.onboarding_upscaler_desc
import zenith.core.ui.generated.resources.onboarding_upscaler_title
import zenith.core.ui.generated.resources.onboarding_volume_norm_desc
import zenith.core.ui.generated.resources.onboarding_volume_norm_title
import zenith.core.ui.generated.resources.player_decoder_chip_hw
import zenith.core.ui.generated.resources.player_decoder_chip_hw_plus
import zenith.core.ui.generated.resources.player_decoder_chip_sw
import zenith.core.ui.generated.resources.post_cas_sharpen
import zenith.core.ui.generated.resources.post_cas_sharpen_desc
import zenith.core.ui.generated.resources.seconds_short_format
import zenith.core.ui.generated.resources.settings_mpv_gpu_next_desc
import zenith.core.ui.generated.resources.settings_mpv_gpu_next_title
import zenith.core.ui.generated.resources.settings_mpv_vulkan_desc
import zenith.core.ui.generated.resources.settings_mpv_vulkan_title
import zenith.core.ui.generated.resources.settings_mpv_vulkan_unsupported

@Composable
public fun PlayerStep(
    decoderType: String,
    anime4kType: String,
    debandingEnabled: Boolean,
    casSharpenEnabled: Boolean,
    volumeNormalization: Boolean,
    isAutoSkipOpening: Boolean,
    skipStep: Int,
    seekStep: Int,
    onDecoderTypeChange: (String) -> Unit,
    onAnime4kTypeChange: (String) -> Unit,
    onDebandingEnabledChange: (Boolean) -> Unit,
    onCasSharpenEnabledChange: (Boolean) -> Unit,
    onVolumeNormalizationChange: (Boolean) -> Unit,
    onAutoSkipOpeningChange: (Boolean) -> Unit,
    onSkipStepChange: (Int) -> Unit,
    onSeekStepChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    useGpuNext: Boolean = false,
    useVulkan: Boolean = false,
    onUseGpuNextChange: (Boolean) -> Unit = {},
    onUseVulkanChange: (Boolean) -> Unit = {},
) {
    val normalizedDecoder = normalizeOnboardingDecoderType(decoderType)
    val isHwDecoder = normalizedDecoder == "hw"
    val isVulkanSupported = rememberVulkanSupported()
    val activeEngine = EnhancerEngine.fromRawId(anime4kType)
    val cardShape = MaterialTheme.zenithShapes.extraLarge
    val itemShape = nestedCornerShape(outerRadius = 28.dp, padding = 12.dp)
    val motion = MaterialTheme.zenithMotion
    val reduceMotion = LocalIsLowPerf.current || motion.isReducedMotion
    val fastEffectsSpec = if (reduceMotion) snap() else motion.fastEffects<Float>()
    val fastSpatialOffsetSpec = if (reduceMotion) snap() else motion.fastSpatial<IntOffset>()
    val defaultSpatialSizeSpec = if (reduceMotion) snap() else motion.defaultSpatial<IntSize>()
    val gpuPostAlpha by animateFloatAsState(
        targetValue = if (!isHwDecoder) 1f else 0.38f,
        animationSpec = fastEffectsSpec,
        label = "onboarding_gpu_post_alpha",
    )

    val gpuNextInteraction = remember { MutableInteractionSource() }
    val vulkanInteraction = remember { MutableInteractionSource() }
    val debandInteraction = remember { MutableInteractionSource() }
    val casInteraction = remember { MutableInteractionSource() }
    val normInteraction = remember { MutableInteractionSource() }
    val autoSkipInteraction = remember { MutableInteractionSource() }
    val seekSliderInteraction = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(Res.string.onboarding_player),
            style = LocalEmphasizedTypography.current.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(Res.string.onboarding_player_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))

        // Card 1: Decoder & Renderer (SW -> HW -> HW+, gpu-next, Vulkan)
        Surface(
            modifier = Modifier.fillMaxWidth().animateContentSize(animationSpec = defaultSpatialSizeSpec),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PlayerSectionHeader(
                        icon = Icons.Outlined.Memory,
                        title = stringResource(Res.string.onboarding_decoder_title),
                    )

                    val decoderOptions =
                        listOf(
                            "no" to stringResource(Res.string.player_decoder_chip_sw),
                            "hw" to stringResource(Res.string.player_decoder_chip_hw),
                            "hw+" to stringResource(Res.string.player_decoder_chip_hw_plus),
                        )

                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        decoderOptions.forEachIndexed { index, (id, label) ->
                            val segmentShape = SegmentedButtonDefaults.itemShape(index = index, count = decoderOptions.size)
                            val segmentInteraction = remember { MutableInteractionSource() }
                            val isSelected = normalizedDecoder == id
                            SegmentedButton(
                                selected = isSelected,
                                onClick = { onDecoderTypeChange(id) },
                                shape = segmentShape,
                                interactionSource = segmentInteraction,
                                modifier =
                                    Modifier
                                        .minimumInteractiveComponentSize()
                                        .zenithPointerHand()
                                        .zenithFocusRing(
                                            shape = segmentShape,
                                            interactionSource = segmentInteraction,
                                            focusable = false,
                                        ),
                                colors =
                                    SegmentedButtonDefaults.colors(
                                        activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                            ) {
                                Text(
                                    text = label,
                                    style =
                                        if (isSelected) {
                                            LocalEmphasizedTypography.current.labelMedium
                                        } else {
                                            MaterialTheme.typography.labelMedium
                                        },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = normalizedDecoder,
                        transitionSpec = { fadeIn(fastEffectsSpec) togetherWith fadeOut(fastEffectsSpec) },
                        label = "OnboardingDecoderDesc",
                    ) { targetDecoder ->
                        Text(
                            text =
                                when (targetDecoder) {
                                    "no" -> stringResource(Res.string.onboarding_decoder_sw_desc)
                                    "hw" -> stringResource(Res.string.onboarding_decoder_hw_desc)
                                    else -> stringResource(Res.string.onboarding_decoder_hw_plus_desc)
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )

                ListItem(
                    modifier =
                        Modifier
                            .heightIn(min = 52.dp)
                            .clip(itemShape)
                            .zenithPointerHand()
                            .zenithFocusRing(
                                shape = itemShape,
                                interactionSource = gpuNextInteraction,
                                focusable = false,
                            ).toggleable(
                                value = useGpuNext,
                                role = Role.Switch,
                                interactionSource = gpuNextInteraction,
                                indication = LocalIndication.current,
                                onValueChange = onUseGpuNextChange,
                            ),
                    content = {
                        Text(
                            text = stringResource(Res.string.settings_mpv_gpu_next_title),
                            style = LocalEmphasizedTypography.current.titleSmall,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(Res.string.settings_mpv_gpu_next_desc),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = useGpuNext,
                            onCheckedChange = null,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(vertical = 2.dp),
                )

                ListItem(
                    modifier =
                        Modifier
                            .alpha(if (isVulkanSupported) 1f else 0.38f)
                            .heightIn(min = 52.dp)
                            .clip(itemShape)
                            .zenithPointerHand(enabled = isVulkanSupported)
                            .zenithFocusRing(
                                shape = itemShape,
                                interactionSource = vulkanInteraction,
                                enabled = isVulkanSupported,
                                focusable = false,
                            ).toggleable(
                                value = useVulkan && isVulkanSupported,
                                enabled = isVulkanSupported,
                                role = Role.Switch,
                                interactionSource = vulkanInteraction,
                                indication = LocalIndication.current,
                                onValueChange = onUseVulkanChange,
                            ),
                    content = {
                        Text(
                            text = stringResource(Res.string.settings_mpv_vulkan_title),
                            style = LocalEmphasizedTypography.current.titleSmall,
                        )
                    },
                    supportingContent = {
                        Text(
                            text =
                                if (isVulkanSupported) {
                                    stringResource(Res.string.settings_mpv_vulkan_desc)
                                } else {
                                    stringResource(Res.string.settings_mpv_vulkan_unsupported)
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color =
                                if (isVulkanSupported) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = useVulkan && isVulkanSupported,
                            enabled = isVulkanSupported,
                            onCheckedChange = null,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Card 2: Graphics & Upscaling (Shaders, Debanding, CAS)
        Surface(
            modifier = Modifier.fillMaxWidth().animateContentSize(animationSpec = defaultSpatialSizeSpec),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                    PlayerSectionHeader(
                        icon = Icons.Outlined.HighQuality,
                        title = stringResource(Res.string.onboarding_upscaler_title),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(Res.string.onboarding_upscaler_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    PlayerStepEnhancerSection(
                        activeEngine = activeEngine,
                        isHwDecoder = isHwDecoder,
                        onEngineSelected = onAnime4kTypeChange,
                        onSwitchToHwPlus = { onDecoderTypeChange("hw+") },
                        useGpuNext = useGpuNext,
                        useVulkan = useVulkan && isVulkanSupported,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier.padding(vertical = 10.dp),
                )

                val hwDisabledHint = stringResource(Res.string.onboarding_postprocessing_hw_disabled)

                ListItem(
                    modifier =
                        Modifier
                            .alpha(gpuPostAlpha)
                            .heightIn(min = 52.dp)
                            .clip(itemShape)
                            .zenithPointerHand(enabled = !isHwDecoder)
                            .zenithFocusRing(
                                shape = itemShape,
                                interactionSource = debandInteraction,
                                enabled = !isHwDecoder,
                                focusable = false,
                            ).toggleable(
                                value = debandingEnabled && !isHwDecoder,
                                enabled = !isHwDecoder,
                                role = Role.Switch,
                                interactionSource = debandInteraction,
                                indication = LocalIndication.current,
                                onValueChange = onDebandingEnabledChange,
                            ),
                    content = {
                        Text(
                            text = stringResource(Res.string.onboarding_debanding_title),
                            style = LocalEmphasizedTypography.current.titleSmall,
                        )
                    },
                    supportingContent = {
                        AnimatedContent(
                            targetState = isHwDecoder,
                            transitionSpec = { fadeIn(fastEffectsSpec) togetherWith fadeOut(fastEffectsSpec) },
                            label = "OnboardingDebandDesc",
                        ) { targetIsHw ->
                            Text(
                                text =
                                    if (targetIsHw) {
                                        hwDisabledHint
                                    } else {
                                        stringResource(Res.string.onboarding_debanding_desc)
                                    },
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    },
                    trailingContent = {
                        Switch(
                            checked = debandingEnabled && !isHwDecoder,
                            enabled = !isHwDecoder,
                            onCheckedChange = null,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(vertical = 2.dp),
                )

                ListItem(
                    modifier =
                        Modifier
                            .alpha(gpuPostAlpha)
                            .heightIn(min = 52.dp)
                            .clip(itemShape)
                            .zenithPointerHand(enabled = !isHwDecoder)
                            .zenithFocusRing(
                                shape = itemShape,
                                interactionSource = casInteraction,
                                enabled = !isHwDecoder,
                                focusable = false,
                            ).toggleable(
                                value = casSharpenEnabled && !isHwDecoder,
                                enabled = !isHwDecoder,
                                role = Role.Switch,
                                interactionSource = casInteraction,
                                indication = LocalIndication.current,
                                onValueChange = onCasSharpenEnabledChange,
                            ),
                    content = {
                        Text(
                            text = stringResource(Res.string.post_cas_sharpen),
                            style = LocalEmphasizedTypography.current.titleSmall,
                        )
                    },
                    supportingContent = {
                        AnimatedContent(
                            targetState = isHwDecoder,
                            transitionSpec = { fadeIn(fastEffectsSpec) togetherWith fadeOut(fastEffectsSpec) },
                            label = "OnboardingCasDesc",
                        ) { targetIsHw ->
                            Text(
                                text =
                                    if (targetIsHw) {
                                        hwDisabledHint
                                    } else {
                                        stringResource(Res.string.post_cas_sharpen_desc)
                                    },
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    },
                    trailingContent = {
                        Switch(
                            checked = casSharpenEnabled && !isHwDecoder,
                            enabled = !isHwDecoder,
                            onCheckedChange = null,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Card 3: Playback & Audio (Volume normalization, Auto-skip, Skip & Seek steps)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                    PlayerSectionHeader(
                        icon = Icons.Outlined.Tune,
                        title = stringResource(Res.string.onboarding_playback_section_title),
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                ListItem(
                    modifier =
                        Modifier
                            .heightIn(min = 52.dp)
                            .clip(itemShape)
                            .zenithPointerHand()
                            .zenithFocusRing(
                                shape = itemShape,
                                interactionSource = normInteraction,
                                focusable = false,
                            ).toggleable(
                                value = volumeNormalization,
                                role = Role.Switch,
                                interactionSource = normInteraction,
                                indication = LocalIndication.current,
                                onValueChange = onVolumeNormalizationChange,
                            ),
                    content = {
                        Text(
                            text = stringResource(Res.string.onboarding_volume_norm_title),
                            style = LocalEmphasizedTypography.current.titleSmall,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(Res.string.onboarding_volume_norm_desc),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = volumeNormalization,
                            onCheckedChange = null,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(vertical = 2.dp),
                )

                ListItem(
                    modifier =
                        Modifier
                            .heightIn(min = 52.dp)
                            .clip(itemShape)
                            .zenithPointerHand()
                            .zenithFocusRing(
                                shape = itemShape,
                                interactionSource = autoSkipInteraction,
                                focusable = false,
                            ).toggleable(
                                value = isAutoSkipOpening,
                                role = Role.Switch,
                                interactionSource = autoSkipInteraction,
                                indication = LocalIndication.current,
                                onValueChange = onAutoSkipOpeningChange,
                            ),
                    content = {
                        Text(
                            text = stringResource(Res.string.onboarding_auto_skip_opening),
                            style = LocalEmphasizedTypography.current.titleSmall,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(Res.string.onboarding_auto_skip_opening_desc),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = isAutoSkipOpening,
                            onCheckedChange = null,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier.padding(vertical = 10.dp),
                )

                Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                        text = stringResource(Res.string.onboarding_skip_duration, skipStep),
                        style = LocalEmphasizedTypography.current.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val skipStepOptions = listOf(75, 85, 90)
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        skipStepOptions.forEachIndexed { index, secs ->
                            val segmentShape =
                                SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = skipStepOptions.size,
                                )
                            val segmentInteraction = remember { MutableInteractionSource() }
                            val isSelected = skipStep == secs
                            SegmentedButton(
                                selected = isSelected,
                                onClick = { onSkipStepChange(secs) },
                                shape = segmentShape,
                                interactionSource = segmentInteraction,
                                modifier =
                                    Modifier
                                        .minimumInteractiveComponentSize()
                                        .zenithPointerHand()
                                        .zenithFocusRing(
                                            shape = segmentShape,
                                            interactionSource = segmentInteraction,
                                            focusable = false,
                                        ),
                                colors =
                                    SegmentedButtonDefaults.colors(
                                        activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                            ) {
                                Text(
                                    text = stringResource(Res.string.seconds_short_format, secs),
                                    style =
                                        if (isSelected) {
                                            LocalEmphasizedTypography.current.labelMedium
                                        } else {
                                            MaterialTheme.typography.labelMedium
                                        },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.onboarding_seek_step, seekStep),
                            style = LocalEmphasizedTypography.current.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            shape = MaterialTheme.zenithShapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            AnimatedContent(
                                targetState = seekStep,
                                transitionSpec = {
                                    if (reduceMotion) {
                                        fadeIn(fastEffectsSpec) togetherWith fadeOut(fastEffectsSpec)
                                    } else {
                                        val dir = if (targetState > initialState) 1 else -1
                                        (fadeIn(fastEffectsSpec) + slideInVertically(fastSpatialOffsetSpec) { dir * it / 2 })
                                            .togetherWith(
                                                fadeOut(fastEffectsSpec) +
                                                    slideOutVertically(fastSpatialOffsetSpec) { -dir * it / 2 },
                                            )
                                    }
                                },
                                label = "OnboardingSeekStepBadge",
                            ) { targetSeek ->
                                Text(
                                    text = stringResource(Res.string.seconds_short_format, targetSeek),
                                    style = LocalEmphasizedTypography.current.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    val seekSliderState = remember {
                        androidx.compose.material3.SliderState(
                            value = seekStep.toFloat(),
                            steps = 4,
                            trackRange = 5f..30f,
                        )
                    }
                    seekSliderState.value = seekStep.toFloat()
                    Slider(
                        state = seekSliderState,
                        onValueChange = { onSeekStepChange(it.toInt()) },
                        interactionSource = seekSliderInteraction,
                        modifier =
                            Modifier
                                .zenithPointerHand()
                                .zenithFocusRing(
                                    shape = MaterialTheme.shapes.medium,
                                    interactionSource = seekSliderInteraction,
                                    focusable = false,
                                ),
                        colors =
                            SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerSectionHeader(
    icon: ImageVector,
    title: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = title,
            style = LocalEmphasizedTypography.current.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
