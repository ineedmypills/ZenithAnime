package com.pilldev.zenith.feature.onboarding.ui

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.EnhancerEngine
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.nestedCornerShape
import com.pilldev.zenith.ui.theme.zenithShapes
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.onboarding_auto_skip_opening
import zenith.core.ui.generated.resources.onboarding_auto_skip_opening_desc
import zenith.core.ui.generated.resources.onboarding_debanding_desc
import zenith.core.ui.generated.resources.onboarding_debanding_title
import zenith.core.ui.generated.resources.onboarding_decoder_hw
import zenith.core.ui.generated.resources.onboarding_decoder_hw_desc
import zenith.core.ui.generated.resources.onboarding_decoder_hw_plus
import zenith.core.ui.generated.resources.onboarding_decoder_hw_plus_desc
import zenith.core.ui.generated.resources.onboarding_decoder_title
import zenith.core.ui.generated.resources.onboarding_player
import zenith.core.ui.generated.resources.onboarding_seek_step
import zenith.core.ui.generated.resources.onboarding_skip_duration
import zenith.core.ui.generated.resources.onboarding_upscaler_desc
import zenith.core.ui.generated.resources.onboarding_upscaler_title
import zenith.core.ui.generated.resources.onboarding_volume_norm_desc
import zenith.core.ui.generated.resources.onboarding_volume_norm_title
import zenith.core.ui.generated.resources.post_cas_sharpen
import zenith.core.ui.generated.resources.post_cas_sharpen_desc
import zenith.core.ui.generated.resources.seconds_short_format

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
) {
    val normalizedDecoder =
        if (decoderType.equals("hw", ignoreCase = true) ||
            decoderType.equals("mediacodec", ignoreCase = true)
        ) {
            "hw"
        } else {
            "hw+"
        }
    val isHwDecoder = normalizedDecoder == "hw"
    val activeEngine = EnhancerEngine.fromRawId(anime4kType)
    val cardShape = MaterialTheme.zenithShapes.largeIncreased
    val itemShape = nestedCornerShape(outerRadius = 20.dp, padding = 12.dp)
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
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(28.dp))

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(Res.string.onboarding_decoder_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(8.dp))

                val decoderOptions = listOf(
                    "hw+" to stringResource(Res.string.onboarding_decoder_hw_plus),
                    "hw" to stringResource(Res.string.onboarding_decoder_hw),
                )

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    decoderOptions.forEachIndexed { index, (id, label) ->
                        val segmentShape = SegmentedButtonDefaults.itemShape(index = index, count = decoderOptions.size)
                        val segmentInteraction = remember { MutableInteractionSource() }
                        SegmentedButton(
                            selected = normalizedDecoder == id,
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
                                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                                ),
                        ) {
                            Text(
                                text = label,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isHwDecoder) {
                        stringResource(Res.string.onboarding_decoder_hw_desc)
                    } else {
                        stringResource(Res.string.onboarding_decoder_hw_plus_desc)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Column(modifier = Modifier.padding(4.dp)) {
                    Text(
                        text = stringResource(Res.string.onboarding_upscaler_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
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
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )

                ListItem(
                    modifier =
                        Modifier
                            .heightIn(min = 48.dp)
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
                    headlineContent = {
                        Text(
                            text = stringResource(Res.string.onboarding_debanding_title),
                            fontWeight = FontWeight.SemiBold,
                            color = if (!isHwDecoder) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            },
                        )
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(Res.string.onboarding_debanding_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (!isHwDecoder) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            },
                        )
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
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                    modifier = Modifier.padding(vertical = 4.dp),
                )

                ListItem(
                    modifier =
                        Modifier
                            .heightIn(min = 48.dp)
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
                    headlineContent = {
                        Text(
                            text = stringResource(Res.string.post_cas_sharpen),
                            fontWeight = FontWeight.SemiBold,
                            color = if (!isHwDecoder) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            },
                        )
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(Res.string.post_cas_sharpen_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (!isHwDecoder) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            },
                        )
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

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                    modifier = Modifier.padding(vertical = 4.dp),
                )

                ListItem(
                    modifier =
                        Modifier
                            .heightIn(min = 48.dp)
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
                    headlineContent = {
                        Text(
                            text = stringResource(Res.string.onboarding_volume_norm_title),
                            fontWeight = FontWeight.SemiBold,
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
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                ListItem(
                    modifier =
                        Modifier
                            .heightIn(min = 48.dp)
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
                    headlineContent = {
                        Text(
                            text = stringResource(Res.string.onboarding_auto_skip_opening),
                            fontWeight = FontWeight.SemiBold,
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
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )

                Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                        text = stringResource(Res.string.onboarding_skip_duration, skipStep),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    val skipStepOptions = listOf(75, 85, 90)
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    ) {
                        skipStepOptions.forEachIndexed { index, secs ->
                            val segmentShape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = skipStepOptions.size,
                            )
                            val segmentInteraction = remember { MutableInteractionSource() }
                            SegmentedButton(
                                selected = skipStep == secs,
                                onClick = { onSkipStepChange(secs) },
                                shape = segmentShape,
                                interactionSource = segmentInteraction,
                                modifier =
                                    Modifier
                                        .minimumInteractiveComponentSize()
                                        .zenithFocusRing(
                                            shape = segmentShape,
                                            interactionSource = segmentInteraction,
                                            focusable = false,
                                        ),
                                colors =
                                    SegmentedButtonDefaults.colors(
                                        activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                        inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                            ) {
                                Text(
                                    text = stringResource(Res.string.seconds_short_format, secs),
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(Res.string.onboarding_seek_step, seekStep),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Slider(
                        value = seekStep.toFloat(),
                        onValueChange = { onSeekStepChange(it.toInt()) },
                        valueRange = 5f..30f,
                        steps = 4,
                        interactionSource = seekSliderInteraction,
                        modifier =
                            Modifier
                                .zenithPointerHand()
                                .zenithFocusRing(
                                    shape = MaterialTheme.shapes.medium,
                                    interactionSource = seekSliderInteraction,
                                    focusable = false,
                                ),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        ),
                    )
                }
            }
        }
    }
}
