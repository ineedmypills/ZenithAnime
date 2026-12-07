package com.pilldev.zenith.feature.onboarding.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.DarkModeConfig
import com.pilldev.zenith.domain.model.ThemeMode
import com.pilldev.zenith.ui.components.ZenithAppLogo
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.LocalIsDarkTheme
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.Purple40
import com.pilldev.zenith.ui.theme.Purple80
import com.pilldev.zenith.ui.theme.SegmentedListGap
import com.pilldev.zenith.ui.theme.ZenithEmerald
import com.pilldev.zenith.ui.theme.ZenithPrimary
import com.pilldev.zenith.ui.theme.animateSegmentedItemShape
import com.pilldev.zenith.ui.theme.nestedCornerShape
import com.pilldev.zenith.ui.theme.rememberExpressivePreviewSwatches
import com.pilldev.zenith.ui.theme.segmentedItemShape
import com.pilldev.zenith.ui.theme.zenithExpressivePress
import com.pilldev.zenith.ui.theme.zenithMotion
import com.pilldev.zenith.ui.theme.zenithShapes
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.color_light
import zenith.core.ui.generated.resources.disabled_because_format
import zenith.core.ui.generated.resources.onboarding_amoled
import zenith.core.ui.generated.resources.onboarding_amoled_desc
import zenith.core.ui.generated.resources.onboarding_amoled_zenith_recommended
import zenith.core.ui.generated.resources.onboarding_appearance
import zenith.core.ui.generated.resources.onboarding_appearance_subtitle
import zenith.core.ui.generated.resources.onboarding_color_scheme
import zenith.core.ui.generated.resources.onboarding_immersive
import zenith.core.ui.generated.resources.onboarding_immersive_desc
import zenith.core.ui.generated.resources.onboarding_preview_sample_chip
import zenith.core.ui.generated.resources.onboarding_preview_sample_subtitle
import zenith.core.ui.generated.resources.onboarding_preview_sample_title
import zenith.core.ui.generated.resources.onboarding_preview_title
import zenith.core.ui.generated.resources.onboarding_scheme_auto
import zenith.core.ui.generated.resources.onboarding_scheme_dark
import zenith.core.ui.generated.resources.onboarding_scheme_light
import zenith.core.ui.generated.resources.onboarding_theme_material
import zenith.core.ui.generated.resources.onboarding_theme_material_desc
import zenith.core.ui.generated.resources.onboarding_theme_standard
import zenith.core.ui.generated.resources.onboarding_theme_standard_desc
import zenith.core.ui.generated.resources.onboarding_theme_zenith
import zenith.core.ui.generated.resources.onboarding_theme_zenith_desc

private data class ThemeCardSpec(
    val mode: ThemeMode,
    val title: String,
    val description: String,
    val swatches: List<Color>,
)

@Composable
public fun AppearanceStep(
    currentMode: ThemeMode,
    isAmoled: Boolean,
    currentDarkConfig: DarkModeConfig,
    isImmersiveMode: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDarkModeConfigChange: (DarkModeConfig) -> Unit,
    onAmoledModeChange: (Boolean) -> Unit,
    onImmersiveModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val amoledInteraction = remember { MutableInteractionSource() }
    val immersiveInteraction = remember { MutableInteractionSource() }
    val isDarkThemeActive = LocalIsDarkTheme.current
    val motion = MaterialTheme.zenithMotion
    val deviceCapabilities = com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities.current
    val compatInput = remember(currentMode, currentDarkConfig, isDarkThemeActive, isAmoled, isImmersiveMode) {
        com.pilldev.zenith.domain.model.OptionCompatibilityInput(
            themeMode = currentMode,
            darkModeConfig = currentDarkConfig,
            systemDarkTheme = isDarkThemeActive,
            isAmoledEnabled = isAmoled,
            isImmersiveEnabled = isImmersiveMode,
        )
    }
    val effectiveSettings = remember(deviceCapabilities, compatInput) {
        com.pilldev.zenith.domain.model.OptionCompatibilityValidator.computeEffectiveSettings(
            capabilities = deviceCapabilities,
            providers = com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
            input = compatInput,
        )
    }
    val expressiveAvailability = remember(deviceCapabilities, compatInput) {
        com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
            com.pilldev.zenith.domain.model.AppOptionId.THEME_EXPRESSIVE,
            deviceCapabilities,
            com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
            compatInput,
        )
    }
    val amoledAvailability = remember(deviceCapabilities, compatInput) {
        com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
            com.pilldev.zenith.domain.model.AppOptionId.AMOLED_DARK,
            deviceCapabilities,
            com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
            compatInput,
        )
    }
    val immersiveAvailability = remember(deviceCapabilities, compatInput) {
        com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
            com.pilldev.zenith.domain.model.AppOptionId.IMMERSIVE_THEME,
            deviceCapabilities,
            com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
            compatInput,
        )
    }

    val zenithTitle = stringResource(Res.string.onboarding_theme_zenith)
    val materialTitle = stringResource(Res.string.onboarding_theme_material)
    val standardTitle = stringResource(Res.string.onboarding_theme_standard)
    val expressiveSwatches = rememberExpressivePreviewSwatches(isDarkThemeActive)

    val amoledEnabled = amoledAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Available
    val amoledAlpha by animateFloatAsState(
        targetValue = if (amoledEnabled) 1f else 0.38f,
        animationSpec = motion.fastEffects(),
        label = "onboarding_amoled_alpha",
    )
    val immersiveEnabled = immersiveAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Available
    val immersiveAlpha by animateFloatAsState(
        targetValue = if (immersiveEnabled) 1f else 0.38f,
        animationSpec = motion.fastEffects(),
        label = "onboarding_immersive_alpha",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(Res.string.onboarding_appearance),
            style = LocalEmphasizedTypography.current.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(Res.string.onboarding_appearance_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(20.dp))

        ThemeLivePreviewCard()

        Spacer(modifier = Modifier.height(20.dp))

        val themes =
            listOfNotNull(
                ThemeCardSpec(
                    mode = ThemeMode.ZENITH,
                    title = zenithTitle,
                    description = stringResource(Res.string.onboarding_theme_zenith_desc),
                    swatches =
                        if (isDarkThemeActive) {
                            listOf(ZenithPrimary, ZenithEmerald, Color(0xFF141414))
                        } else {
                            listOf(Color(0xFF0C8233), Color(0xFF057A55), Color(0xFFF6F6F3))
                        },
                ),
                if (expressiveAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Available) {
                    ThemeCardSpec(
                        mode = ThemeMode.EXPRESSIVE,
                        title = materialTitle,
                        description = stringResource(Res.string.onboarding_theme_material_desc),
                        swatches = expressiveSwatches,
                    )
                } else {
                    null
                },
                ThemeCardSpec(
                    mode = ThemeMode.STANDARD,
                    title = standardTitle,
                    description = stringResource(Res.string.onboarding_theme_standard_desc),
                    swatches =
                        if (isDarkThemeActive) {
                            listOf(Purple80, Color(0xFFCCC2DC), Color(0xFF141218))
                        } else {
                            listOf(Purple40, Color(0xFF625B71), Color(0xFFFEF7FF))
                        },
                ),
            )

        Column(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(SegmentedListGap),
        ) {
            themes.forEachIndexed { index, spec ->
                val isSelected = currentMode == spec.mode
                val morphedShape = animateSegmentedItemShape(index, themes.size, selected = isSelected)
                OnboardingThemeCard(
                    title = spec.title,
                    description = spec.description,
                    swatches = spec.swatches,
                    selected = isSelected,
                    shape = morphedShape,
                    onClick = { onThemeModeChange(spec.mode) },
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.zenithShapes.largeIncreased,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(Res.string.onboarding_color_scheme),
                    style = LocalEmphasizedTypography.current.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                val schemes =
                    listOf(
                        DarkModeConfig.LIGHT to stringResource(Res.string.onboarding_scheme_light),
                        DarkModeConfig.DARK to stringResource(Res.string.onboarding_scheme_dark),
                        DarkModeConfig.SYSTEM to stringResource(Res.string.onboarding_scheme_auto),
                    )

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    schemes.forEachIndexed { index, (config, label) ->
                        val segmentShape = SegmentedButtonDefaults.itemShape(index = index, count = schemes.size)
                        val segmentInteraction = remember { MutableInteractionSource() }
                        val isSelected = currentDarkConfig == config
                        SegmentedButton(
                            selected = isSelected,
                            onClick = { onDarkModeConfigChange(config) },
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
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SegmentedListGap),
        ) {
            val amoledShape = segmentedItemShape(0, 2)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = amoledShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column {
                    ListItem(
                        modifier =
                            Modifier
                                .alpha(amoledAlpha)
                                .heightIn(min = 56.dp)
                                .clip(amoledShape)
                                .zenithPointerHand(enabled = amoledEnabled)
                                .zenithFocusRing(
                                    shape = amoledShape,
                                    interactionSource = amoledInteraction,
                                    enabled = amoledEnabled,
                                    focusable = false,
                                ).toggleable(
                                    value = effectiveSettings.effectiveAmoled,
                                    enabled = amoledEnabled,
                                    role = Role.Switch,
                                    interactionSource = amoledInteraction,
                                    indication = LocalIndication.current,
                                    onValueChange = onAmoledModeChange,
                                ),
                        headlineContent = {
                            Text(
                                text = stringResource(Res.string.onboarding_amoled),
                                style = LocalEmphasizedTypography.current.titleSmall,
                            )
                        },
                        supportingContent = {
                            val amoledReason =
                                if (currentMode == ThemeMode.ZENITH) {
                                    stringResource(Res.string.onboarding_amoled_zenith_recommended)
                                } else {
                                    stringResource(Res.string.onboarding_amoled_desc)
                                }
                            Text(
                                text = amoledReason,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                        trailingContent = {
                            Switch(
                                checked = effectiveSettings.effectiveAmoled,
                                enabled = amoledEnabled,
                                onCheckedChange = null,
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                    if (amoledAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Blocked) {
                        com.pilldev.zenith.ui.compatibility.OptionBlockNotice(
                            availability = amoledAvailability,
                            onResolve = { res ->
                                if (res is com.pilldev.zenith.domain.model.OptionResolution.EnableDarkTheme) {
                                    onDarkModeConfigChange(DarkModeConfig.DARK)
                                }
                            },
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                            testTag = "onboarding_notice_amoled",
                        )
                    }
                }
            }

            val immersiveShape = segmentedItemShape(1, 2)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = immersiveShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column {
                    ListItem(
                        modifier =
                            Modifier
                                .alpha(immersiveAlpha)
                                .heightIn(min = 56.dp)
                                .clip(immersiveShape)
                                .zenithPointerHand(enabled = immersiveEnabled)
                                .zenithFocusRing(
                                    shape = immersiveShape,
                                    interactionSource = immersiveInteraction,
                                    enabled = immersiveEnabled,
                                    focusable = false,
                                ).toggleable(
                                    value = effectiveSettings.effectiveImmersive,
                                    enabled = immersiveEnabled,
                                    role = Role.Switch,
                                    interactionSource = immersiveInteraction,
                                    indication = LocalIndication.current,
                                    onValueChange = onImmersiveModeChange,
                                ),
                        headlineContent = {
                            Text(
                                text = stringResource(Res.string.onboarding_immersive),
                                style = LocalEmphasizedTypography.current.titleSmall,
                            )
                        },
                        supportingContent = {
                            Text(
                                text = stringResource(Res.string.onboarding_immersive_desc),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                        trailingContent = {
                            Switch(
                                checked = effectiveSettings.effectiveImmersive,
                                enabled = immersiveEnabled,
                                onCheckedChange = null,
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                    if (immersiveAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Blocked) {
                        com.pilldev.zenith.ui.compatibility.OptionBlockNotice(
                            availability = immersiveAvailability,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                            testTag = "onboarding_notice_immersive",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeLivePreviewCard() {
    val outerShape = MaterialTheme.zenithShapes.extraLarge
    val posterShape = nestedCornerShape(outerRadius = 28.dp, padding = 16.dp)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = outerShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.onboarding_preview_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = posterShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(width = 56.dp, height = 74.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        ZenithAppLogo(
                            size = 28.dp,
                            containerColor = MaterialTheme.colorScheme.primary,
                            iconColor = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.onboarding_preview_sample_title),
                            style = LocalEmphasizedTypography.current.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = MaterialTheme.zenithShapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = stringResource(Res.string.onboarding_preview_sample_chip),
                                style = LocalEmphasizedTypography.current.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Text(
                        text = stringResource(Res.string.onboarding_preview_sample_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    LinearProgressIndicator(
                        progress = { 0.65f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingThemeCard(
    title: String,
    description: String,
    swatches: List<Color>,
    selected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val motion = MaterialTheme.zenithMotion
    val reduceMotion = LocalIsLowPerf.current || motion.isReducedMotion
    val colorAnimSpec = if (reduceMotion) snap() else motion.fastEffects<Color>()
    val transition = updateTransition(targetState = selected, label = "OnboardingThemeCardTransition")

    val containerColor by transition.animateColor(
        transitionSpec = { colorAnimSpec },
        label = "OnboardingThemeCardContainerColor",
    ) { isSelected ->
        if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    }
    val titleColor by transition.animateColor(
        transitionSpec = { colorAnimSpec },
        label = "OnboardingThemeCardTitleColor",
    ) { isSelected ->
        if (isSelected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    }
    val descColor by transition.animateColor(
        transitionSpec = { colorAnimSpec },
        label = "OnboardingThemeCardDescColor",
    ) { isSelected ->
        if (isSelected) {
            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    }

    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .zenithExpressivePress(interactionSource)
                .clip(shape)
                .zenithPointerHand()
                .zenithFocusRing(
                    shape = shape,
                    interactionSource = interactionSource,
                    focusable = false,
                ).selectable(
                    selected = selected,
                    role = Role.RadioButton,
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick,
                ),
        shape = shape,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
                colors =
                    RadioButtonDefaults.colors(
                        selectedColor = MaterialTheme.colorScheme.primary,
                        unselectedColor = MaterialTheme.colorScheme.outline,
                    ),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = LocalEmphasizedTypography.current.titleMedium,
                    color = titleColor,
                )
                if (description.isNotEmpty()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = descColor,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                swatches.forEach { swatchColor ->
                    Box(
                        modifier =
                            Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(swatchColor),
                    )
                }
            }
        }
    }
}
