package com.pilldev.zenith.feature.settings.ui.categories

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.feature.settings.ui.SettingsGroupCard
import com.pilldev.zenith.feature.settings.ui.SettingsGroupDivider
import com.pilldev.zenith.feature.settings.ui.SettingsHeader
import com.pilldev.zenith.feature.settings.ui.SettingsSection
import com.pilldev.zenith.feature.settings.ui.SettingsSegmentedButtonGroup
import com.pilldev.zenith.feature.settings.ui.SettingsToggleRow
import com.pilldev.zenith.ui.LocalPlatformInfoProvider
import com.pilldev.zenith.ui.components.ZenithScaffold
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.NavigationSuiteType
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.rememberNavigationSuiteType
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.seconds_short_format
import zenith.core.ui.generated.resources.setting_auto_pip_desc
import zenith.core.ui.generated.resources.setting_auto_pip_title
import zenith.core.ui.generated.resources.setting_brightness_desc
import zenith.core.ui.generated.resources.setting_brightness_title
import zenith.core.ui.generated.resources.setting_gesture_hold_required_desc
import zenith.core.ui.generated.resources.setting_gesture_hold_required_title
import zenith.core.ui.generated.resources.setting_gesture_seek_double_tap_desc
import zenith.core.ui.generated.resources.setting_gesture_seek_double_tap_title
import zenith.core.ui.generated.resources.setting_gesture_seek_drag_desc
import zenith.core.ui.generated.resources.setting_gesture_seek_drag_title
import zenith.core.ui.generated.resources.setting_horizontal_only
import zenith.core.ui.generated.resources.setting_horizontal_only_desc
import zenith.core.ui.generated.resources.setting_preload_next_desc
import zenith.core.ui.generated.resources.setting_preload_next_title
import zenith.core.ui.generated.resources.setting_seek_step
import zenith.core.ui.generated.resources.setting_segments
import zenith.core.ui.generated.resources.setting_segments_desc
import zenith.core.ui.generated.resources.setting_skip_fixed_interval_title
import zenith.core.ui.generated.resources.setting_skip_mode_fixed
import zenith.core.ui.generated.resources.setting_skip_mode_smart
import zenith.core.ui.generated.resources.setting_skip_mode_title
import zenith.core.ui.generated.resources.setting_skip_sources_hint
import zenith.core.ui.generated.resources.setting_volume_desc
import zenith.core.ui.generated.resources.setting_volume_title
import zenith.core.ui.generated.resources.settings_section_gestures_title
import zenith.core.ui.generated.resources.skip_timings_provider_missing_action
import zenith.core.ui.generated.resources.skip_timings_provider_missing_desc
import zenith.core.ui.generated.resources.skip_timings_provider_missing_title

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun PlayerGesturesCategory(
    component: SettingsComponent,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playerSettingsManager = component.playerSettingsManager
    val systemStatusManager = component.systemStatusManager
    val autoPip by playerSettingsManager.autoPipEnabled.collectAsState()
    val horizontalOnly by playerSettingsManager.playerHorizontalOnly.collectAsState()
    val preloadNext by playerSettingsManager.preloadNextEpisode.collectAsState()
    val showSegments by playerSettingsManager.showSkipSegmentsOnTimeline.collectAsState()
    val gestureBrightness by playerSettingsManager.gestureBrightnessEnabled.collectAsState()
    val gestureVolume by playerSettingsManager.gestureVolumeEnabled.collectAsState()
    val gestureSeekDrag by playerSettingsManager.gestureSeekDragEnabled.collectAsState()
    val gestureSeekDoubleTap by playerSettingsManager.gestureSeekDoubleTapEnabled.collectAsState()
    val gestureHoldRequired by playerSettingsManager.gestureHoldRequired.collectAsState()
    val skipType by playerSettingsManager.skipType.collectAsState()
    val skipStep by playerSettingsManager.skipStep.collectAsState()
    val seekStep by playerSettingsManager.seekStep.collectAsState()
    val availability by component.providerRegistry.availability.collectAsState()
    val hasSkipTimings = availability.hasSkipTimings
    val effectiveSkipType = if (!hasSkipTimings && skipType == "smart") "fixed" else skipType
    val platform = LocalPlatformInfoProvider.current.platform
    val isDesktop = platform == AppPlatform.Desktop
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val isNavRail = rememberNavigationSuiteType() == NavigationSuiteType.NavigationRail
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val motion = MaterialTheme.zenithMotion
    val bottomSpacerHeight by animateDpAsState(
        targetValue = if (isNavRail) 24.dp else 100.dp,
        animationSpec = motion.defaultSpatial(),
        label = "gestures_bottom_spacer",
    )

    ZenithScaffold(
        modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            SettingsHeader(
                title = stringResource(Res.string.settings_section_gestures_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = widthSizeClass.horizontalMargin),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Spacer(modifier = Modifier.height(padding.calculateTopPadding() + 8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(Res.string.setting_skip_mode_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )

                        SettingsSegmentedButtonGroup(
                            options =
                                listOf(
                                    "smart" to stringResource(Res.string.setting_skip_mode_smart),
                                    "fixed" to stringResource(Res.string.setting_skip_mode_fixed),
                                ),
                            selectedOption = effectiveSkipType,
                            onOptionSelected = { playerSettingsManager.setSkipType(it) },
                            isOptionEnabled = { it != "smart" || hasSkipTimings },
                        )

                        AnimatedVisibility(
                            visible = !hasSkipTimings,
                            enter = fadeIn(motion.fastEffects()) + expandVertically(motion.defaultSpatial()),
                            exit = fadeOut(motion.fastEffects()) + shrinkVertically(motion.defaultSpatial()),
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Info,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(Res.string.skip_timings_provider_missing_title),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = stringResource(Res.string.skip_timings_provider_missing_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = { component.onSelectSection(SettingsSection.PROVIDERS_FILTRATION) },
                                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).zenithPointerHand(),
                                            shape = CircleShape,
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.skip_timings_provider_missing_action),
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = hasSkipTimings && effectiveSkipType == "smart",
                            enter = fadeIn(motion.fastEffects()) + expandVertically(motion.defaultSpatial()),
                            exit = fadeOut(motion.fastEffects()) + shrinkVertically(motion.defaultSpatial()),
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = stringResource(Res.string.setting_skip_sources_hint),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = effectiveSkipType == "fixed",
                            enter = fadeIn(motion.fastEffects()) + expandVertically(motion.defaultSpatial()),
                            exit = fadeOut(motion.fastEffects()) + shrinkVertically(motion.defaultSpatial()),
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = stringResource(Res.string.setting_skip_fixed_interval_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                                SettingsSegmentedButtonGroup(
                                    options =
                                        listOf(
                                            25 to stringResource(Res.string.seconds_short_format, 25),
                                            55 to stringResource(Res.string.seconds_short_format, 55),
                                            85 to stringResource(Res.string.seconds_short_format, 85),
                                        ),
                                    selectedOption = skipStep,
                                    onOptionSelected = { playerSettingsManager.setSkipStep(it) },
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        AnimatedContent(
                            targetState = seekStep,
                            transitionSpec = {
                                (
                                    fadeIn(motion.fastEffects()) +
                                        slideInVertically(motion.fastSpatial()) { -it / 4 }
                                ) togetherWith (
                                    fadeOut(motion.fastEffects()) +
                                        slideOutVertically(motion.fastSpatial()) { it / 4 }
                                ) using SizeTransform(clip = false)
                            },
                            label = "seek_step_label",
                            modifier = Modifier.padding(top = 8.dp),
                        ) { targetStep ->
                            Text(
                                text = stringResource(Res.string.setting_seek_step, targetStep),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = seekStep.toFloat(),
                            onValueChange = { playerSettingsManager.setSeekStep(it.toInt()) },
                            valueRange = 5f..30f,
                            steps = 4,
                        )
                    }
                }

                val toggleItems = buildList {
                    if (!isDesktop) {
                        add(
                            GestureToggleItem(
                                title = stringResource(Res.string.setting_auto_pip_title),
                                description = stringResource(Res.string.setting_auto_pip_desc),
                                checked = autoPip,
                                onCheckedChange = { playerSettingsManager.setAutoPipEnabled(it) },
                            ),
                        )
                        add(
                            GestureToggleItem(
                                title = stringResource(Res.string.setting_horizontal_only),
                                description = stringResource(Res.string.setting_horizontal_only_desc),
                                checked = horizontalOnly,
                                onCheckedChange = { playerSettingsManager.setPlayerHorizontalOnly(it) },
                            ),
                        )
                    }
                    add(
                        GestureToggleItem(
                            title = stringResource(Res.string.setting_preload_next_title),
                            description = stringResource(Res.string.setting_preload_next_desc),
                            checked = preloadNext,
                            onCheckedChange = { playerSettingsManager.setPreloadNextEpisode(it) },
                        ),
                    )
                    add(
                        GestureToggleItem(
                            title = stringResource(Res.string.setting_segments),
                            description = stringResource(Res.string.setting_segments_desc),
                            checked = showSegments,
                            onCheckedChange = { playerSettingsManager.setShowSkipSegmentsOnTimeline(it) },
                        ),
                    )
                    if (!isDesktop) {
                        add(
                            GestureToggleItem(
                                title = stringResource(Res.string.setting_brightness_title),
                                description = stringResource(Res.string.setting_brightness_desc),
                                checked = gestureBrightness,
                                onCheckedChange = { playerSettingsManager.setGestureBrightnessEnabled(it) },
                            ),
                        )
                    }
                    add(
                        GestureToggleItem(
                            title = stringResource(Res.string.setting_volume_title),
                            description = stringResource(Res.string.setting_volume_desc),
                            checked = gestureVolume,
                            onCheckedChange = { playerSettingsManager.setGestureVolumeEnabled(it) },
                        ),
                    )
                    add(
                        GestureToggleItem(
                            title = stringResource(Res.string.setting_gesture_seek_double_tap_title),
                            description = stringResource(Res.string.setting_gesture_seek_double_tap_desc),
                            checked = gestureSeekDoubleTap,
                            onCheckedChange = { playerSettingsManager.setGestureSeekDoubleTapEnabled(it) },
                        ),
                    )
                    add(
                        GestureToggleItem(
                            title = stringResource(Res.string.setting_gesture_seek_drag_title),
                            description = stringResource(Res.string.setting_gesture_seek_drag_desc),
                            checked = gestureSeekDrag,
                            onCheckedChange = { playerSettingsManager.setGestureSeekDragEnabled(it) },
                        ),
                    )
                    add(
                        GestureToggleItem(
                            title = stringResource(Res.string.setting_gesture_hold_required_title),
                            description = stringResource(Res.string.setting_gesture_hold_required_desc),
                            checked = gestureHoldRequired,
                            onCheckedChange = { playerSettingsManager.setGestureHoldRequired(it) },
                        ),
                    )
                }

                SettingsGroupCard {
                    toggleItems.forEachIndexed { index, item ->
                        if (index > 0) {
                            SettingsGroupDivider()
                        }
                        SettingsToggleRow(
                            title = item.title,
                            subtitle = item.description,
                            checked = item.checked,
                            onCheckedChange = item.onCheckedChange,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(bottomSpacerHeight + padding.calculateBottomPadding()))
            }
        }
    }
}

private data class GestureToggleItem(
    val title: String,
    val description: String,
    val checked: Boolean,
    val onCheckedChange: (Boolean) -> Unit,
)
