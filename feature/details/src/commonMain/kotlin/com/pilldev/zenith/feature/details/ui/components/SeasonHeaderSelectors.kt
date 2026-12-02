package com.pilldev.zenith.feature.details.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.DubbingStudio
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.ui.components.DubbingStudioLogo
import com.pilldev.zenith.ui.components.DubbingStudioLogos
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.season_selector_quality
import zenith.core.ui.generated.resources.season_selector_voiceover

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SeasonHeaderSelectors(
    sources: List<VideoSource>,
    isLoading: Boolean,
    selectedVoiceover: String?,
    onVoiceoverSelect: (String) -> Unit,
    selectedQuality: String?,
    onQualitySelect: (String) -> Unit,
    balancedStudios: Map<String, List<DubbingStudio>> = emptyMap(),
) {
    if (sources.isEmpty() || isLoading) return

    val selectedSource = sources.find { it.translationName == selectedVoiceover }
    val availableQualities =
        remember(selectedSource) {
            val sourceQualities = selectedSource?.qualities?.keys?.toList()
            if (!sourceQualities.isNullOrEmpty()) {
                sourceQualities
            } else {
                selectedSource
                    ?.episodes
                    ?.firstOrNull()
                    ?.quality
                    ?.keys
                    ?.toList()
                    ?: listOf("1080p", "720p", "480p", "360p")
            }
        }

    LaunchedEffect(availableQualities) {
        if (selectedQuality == null || !availableQualities.contains(selectedQuality)) {
            availableQualities.firstOrNull()?.let { onQualitySelect(it) }
        }
    }

    val selectorShape = MaterialTheme.shapes.small
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp),
    ) {
        var voiceoverExpanded by rememberSaveable { mutableStateOf(false) }
        val voiceoverInteraction = remember { MutableInteractionSource() }
        Box {
            Surface(
                onClick = { voiceoverExpanded = true },
                interactionSource = voiceoverInteraction,
                shape = selectorShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier =
                    Modifier
                        .minimumInteractiveComponentSize()
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = selectorShape,
                            interactionSource = voiceoverInteraction,
                            focusable = false,
                        ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    if (selectedVoiceover != null) {
                        TranslationLogo(
                            translationName = selectedVoiceover,
                            studios = balancedStudios[selectedVoiceover].orEmpty(),
                            size = 18.dp,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                    Text(
                        text = selectedVoiceover ?: stringResource(Res.string.season_selector_voiceover),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            DropdownMenu(
                expanded = voiceoverExpanded,
                onDismissRequest = { voiceoverExpanded = false },
            ) {
                sources.forEach { source ->
                    DropdownMenuItem(
                        leadingIcon = {
                            TranslationLogo(
                                translationName = source.translationName,
                                studios = balancedStudios[source.translationName].orEmpty(),
                                size = 20.dp,
                            )
                        },
                        text = { Text(source.translationName) },
                        onClick = {
                            onVoiceoverSelect(source.translationName)
                            voiceoverExpanded = false
                        },
                        modifier = Modifier.zenithPointerHand(),
                    )
                }
            }
        }

        if (availableQualities.isNotEmpty()) {
            var qualityExpanded by rememberSaveable { mutableStateOf(false) }
            val qualityInteraction = remember { MutableInteractionSource() }
            Box {
                Surface(
                    onClick = { qualityExpanded = true },
                    interactionSource = qualityInteraction,
                    shape = selectorShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier =
                        Modifier
                            .minimumInteractiveComponentSize()
                            .zenithPointerHand()
                            .zenithFocusRing(
                                shape = selectorShape,
                                interactionSource = qualityInteraction,
                                focusable = false,
                            ),
                ) {
                    Text(
                        text = selectedQuality ?: stringResource(Res.string.season_selector_quality),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                DropdownMenu(
                    expanded = qualityExpanded,
                    onDismissRequest = { qualityExpanded = false },
                ) {
                    availableQualities.forEach { qual ->
                        DropdownMenuItem(
                            text = { Text(qual) },
                            onClick = {
                                onQualitySelect(qual)
                                qualityExpanded = false
                            },
                            modifier = Modifier.zenithPointerHand(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TranslationLogo(
    translationName: String,
    studios: List<DubbingStudio>,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    if (studios.isNotEmpty()) {
        DubbingStudioLogos(
            studios = studios,
            size = size,
            modifier = modifier,
        )
    } else {
        DubbingStudioLogo(
            translationName = translationName,
            size = size,
            modifier = modifier,
        )
    }
}
