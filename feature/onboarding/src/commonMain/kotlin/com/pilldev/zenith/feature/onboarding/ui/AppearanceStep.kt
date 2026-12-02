package com.pilldev.zenith.feature.onboarding.ui

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.DarkModeConfig
import com.pilldev.zenith.domain.model.ThemeMode
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.SegmentedListGap
import com.pilldev.zenith.ui.theme.segmentedItemShape
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.onboarding_amoled
import zenith.core.ui.generated.resources.onboarding_amoled_desc
import zenith.core.ui.generated.resources.onboarding_appearance
import zenith.core.ui.generated.resources.onboarding_color_scheme
import zenith.core.ui.generated.resources.onboarding_immersive
import zenith.core.ui.generated.resources.onboarding_immersive_desc
import zenith.core.ui.generated.resources.onboarding_scheme_auto
import zenith.core.ui.generated.resources.onboarding_scheme_dark
import zenith.core.ui.generated.resources.onboarding_scheme_light
import zenith.core.ui.generated.resources.onboarding_theme_material
import zenith.core.ui.generated.resources.onboarding_theme_material_desc
import zenith.core.ui.generated.resources.onboarding_theme_standard
import zenith.core.ui.generated.resources.onboarding_theme_standard_desc
import zenith.core.ui.generated.resources.onboarding_theme_zenith
import zenith.core.ui.generated.resources.onboarding_theme_zenith_desc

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

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(Res.string.onboarding_appearance),
            style = LocalEmphasizedTypography.current.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(24.dp))

        val themes = listOf(
            ThemeMode.ZENITH to (
                stringResource(Res.string.onboarding_theme_zenith) to
                    stringResource(Res.string.onboarding_theme_zenith_desc)
            ),
            ThemeMode.EXPRESSIVE to (
                stringResource(Res.string.onboarding_theme_material) to
                    stringResource(Res.string.onboarding_theme_material_desc)
            ),
            ThemeMode.STANDARD to (
                stringResource(Res.string.onboarding_theme_standard) to
                    stringResource(Res.string.onboarding_theme_standard_desc)
            ),
        )

        Column(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(SegmentedListGap),
        ) {
            themes.forEachIndexed { index, (mode, info) ->
                val isSelected = currentMode == mode
                ThemeOption(
                    title = info.first,
                    description = info.second,
                    selected = isSelected,
                    shape = segmentedItemShape(index, themes.size, selected = isSelected),
                    onClick = { onThemeModeChange(mode) },
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(Res.string.onboarding_color_scheme),
            style = LocalEmphasizedTypography.current.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(8.dp))

        val schemes = listOf(
            DarkModeConfig.LIGHT to stringResource(Res.string.onboarding_scheme_light),
            DarkModeConfig.DARK to stringResource(Res.string.onboarding_scheme_dark),
            DarkModeConfig.SYSTEM to stringResource(Res.string.onboarding_scheme_auto),
        )

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        ) {
            schemes.forEachIndexed { index, (config, label) ->
                val segmentShape = SegmentedButtonDefaults.itemShape(index = index, count = schemes.size)
                val segmentInteraction = remember { MutableInteractionSource() }
                SegmentedButton(
                    selected = currentDarkConfig == config,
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
                            inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                ) {
                    val isSelected = currentDarkConfig == config
                    Text(
                        text = label,
                        style = if (isSelected) {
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

        Spacer(modifier = Modifier.height(20.dp))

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
                ListItem(
                    modifier =
                        Modifier
                            .heightIn(min = 48.dp)
                            .clip(amoledShape)
                            .zenithPointerHand()
                            .zenithFocusRing(
                                shape = amoledShape,
                                interactionSource = amoledInteraction,
                                focusable = false,
                            ).toggleable(
                                value = isAmoled,
                                role = Role.Switch,
                                interactionSource = amoledInteraction,
                                indication = LocalIndication.current,
                                onValueChange = onAmoledModeChange,
                            ),
                    headlineContent = {
                        Text(text = stringResource(Res.string.onboarding_amoled))
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(Res.string.onboarding_amoled_desc),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = isAmoled,
                            onCheckedChange = null,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }

            val immersiveShape = segmentedItemShape(1, 2)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = immersiveShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                ListItem(
                    modifier =
                        Modifier
                            .heightIn(min = 48.dp)
                            .clip(immersiveShape)
                            .zenithPointerHand()
                            .zenithFocusRing(
                                shape = immersiveShape,
                                interactionSource = immersiveInteraction,
                                focusable = false,
                            ).toggleable(
                                value = isImmersiveMode,
                                role = Role.Switch,
                                interactionSource = immersiveInteraction,
                                indication = LocalIndication.current,
                                onValueChange = onImmersiveModeChange,
                            ),
                    headlineContent = {
                        Text(text = stringResource(Res.string.onboarding_immersive))
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(Res.string.onboarding_immersive_desc),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = isImmersiveMode,
                            onCheckedChange = null,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }
    }
}
