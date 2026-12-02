package com.pilldev.zenith.feature.settings.ui.categories

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.DarkModeConfig
import com.pilldev.zenith.domain.model.ThemeMode
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.feature.settings.ui.SettingsCategoryTitle
import com.pilldev.zenith.feature.settings.ui.SettingsGroupCard
import com.pilldev.zenith.feature.settings.ui.SettingsGroupDivider
import com.pilldev.zenith.feature.settings.ui.SettingsHeader
import com.pilldev.zenith.feature.settings.ui.SettingsSegmentedButtonGroup
import com.pilldev.zenith.feature.settings.ui.SettingsToggleRow
import com.pilldev.zenith.ui.components.ZenithScaffold
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.NavigationSuiteType
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.rememberNavigationSuiteType
import com.pilldev.zenith.ui.theme.LocalIsDarkTheme
import com.pilldev.zenith.ui.theme.SegmentedListGap
import com.pilldev.zenith.ui.theme.segmentedItemShape
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.color_dark
import zenith.core.ui.generated.resources.color_light
import zenith.core.ui.generated.resources.color_system
import zenith.core.ui.generated.resources.disabled_because_format
import zenith.core.ui.generated.resources.section_appearance
import zenith.core.ui.generated.resources.setting_blur
import zenith.core.ui.generated.resources.setting_blur_cards
import zenith.core.ui.generated.resources.setting_blur_cards_desc
import zenith.core.ui.generated.resources.setting_blur_desc
import zenith.core.ui.generated.resources.setting_blur_details
import zenith.core.ui.generated.resources.setting_blur_details_desc
import zenith.core.ui.generated.resources.setting_blur_panels
import zenith.core.ui.generated.resources.setting_blur_panels_desc
import zenith.core.ui.generated.resources.setting_blur_power_save
import zenith.core.ui.generated.resources.setting_color_scheme
import zenith.core.ui.generated.resources.settings_amoled_desc
import zenith.core.ui.generated.resources.settings_amoled_title
import zenith.core.ui.generated.resources.settings_immersive_desc
import zenith.core.ui.generated.resources.settings_immersive_title
import zenith.core.ui.generated.resources.settings_theme_mode
import zenith.core.ui.generated.resources.theme_material
import zenith.core.ui.generated.resources.theme_standard
import zenith.core.ui.generated.resources.theme_zenith

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun AppearanceCategory(
    component: SettingsComponent,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val themeManager = component.themeManager
    val playerSettingsManager = component.playerSettingsManager
    val systemStatusManager = component.systemStatusManager
    val currentThemeMode by themeManager.themeMode.collectAsState()
    val currentDarkConfig by themeManager.darkModeConfig.collectAsState()
    val isAmoled by themeManager.isAmoledMode.collectAsState()
    val isImmersive by themeManager.isImmersiveModeEnabled.collectAsState()
    val isBlurEnabled by themeManager.isBlurEnabled.collectAsState()
    val isBlurPanels by themeManager.isBlurPanelsEnabled.collectAsState()
    val isBlurCards by themeManager.isBlurCardsEnabled.collectAsState()
    val isBlurDetails by themeManager.isBlurDetailsEnabled.collectAsState()
    val isPowerSave by systemStatusManager.isPowerSaveMode.collectAsState()
    val isDarkThemeActive = LocalIsDarkTheme.current
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val isNavRail = rememberNavigationSuiteType() == NavigationSuiteType.NavigationRail
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val bottomSpacerHeight by animateDpAsState(
        targetValue = if (isNavRail) 24.dp else 100.dp,
        animationSpec = MaterialTheme.zenithMotion.defaultSpatial(),
        label = "appearance_bottom_spacer",
    )

    val isZenithMode = currentThemeMode == ThemeMode.ZENITH
    val isExpressiveMode = currentThemeMode == ThemeMode.EXPRESSIVE
    val zenithName = stringResource(Res.string.theme_zenith)
    val materialName = stringResource(Res.string.theme_material)
    val standardName = stringResource(Res.string.theme_standard)
    val currentThemeName =
        when (currentThemeMode) {
            ThemeMode.ZENITH -> zenithName
            ThemeMode.EXPRESSIVE -> materialName
            ThemeMode.STANDARD -> standardName
        }

    val darkConfigEnabled = !isZenithMode
    val darkConfigAlpha by animateFloatAsState(
        targetValue = if (darkConfigEnabled) 1f else 0.38f,
        animationSpec = MaterialTheme.zenithMotion.fastEffects(),
        label = "dark_config_alpha",
    )

    val amoledEnabled = !isZenithMode && isDarkThemeActive
    val amoledAlpha by animateFloatAsState(
        targetValue = if (amoledEnabled) 1f else 0.38f,
        animationSpec = MaterialTheme.zenithMotion.fastEffects(),
        label = "amoled_alpha",
    )

    val immersiveEnabled = isExpressiveMode
    val immersiveAlpha by animateFloatAsState(
        targetValue = if (immersiveEnabled) 1f else 0.38f,
        animationSpec = MaterialTheme.zenithMotion.fastEffects(),
        label = "immersive_alpha",
    )

    val blurChildrenEnabled = isBlurEnabled && !isPowerSave
    val blurChildrenAlpha by animateFloatAsState(
        targetValue = if (blurChildrenEnabled) 1f else 0.38f,
        animationSpec = MaterialTheme.zenithMotion.fastEffects(),
        label = "blur_children_alpha",
    )

    val motion = MaterialTheme.zenithMotion

    ZenithScaffold(
        modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            SettingsHeader(
                title = stringResource(Res.string.section_appearance),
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(animationSpec = motion.defaultSpatial()),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(Res.string.settings_theme_mode),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary,
                                    MaterialTheme.colorScheme.tertiary,
                                ).forEach { swatchColor ->
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor),
                                    )
                                }
                            }
                        }

                        SettingsSegmentedButtonGroup(
                            options =
                                listOf(
                                    ThemeMode.ZENITH to zenithName,
                                    ThemeMode.EXPRESSIVE to materialName,
                                    ThemeMode.STANDARD to standardName,
                                ),
                            selectedOption = currentThemeMode,
                            onOptionSelected = { themeManager.setThemeMode(it) },
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = stringResource(Res.string.setting_color_scheme),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
                        )

                        val darkName = stringResource(Res.string.color_dark)
                        val lightName = stringResource(Res.string.color_light)
                        val autoName = stringResource(Res.string.color_system)

                        SettingsSegmentedButtonGroup(
                            options =
                                listOf(
                                    DarkModeConfig.DARK to darkName,
                                    DarkModeConfig.LIGHT to lightName,
                                    DarkModeConfig.SYSTEM to autoName,
                                ),
                            selectedOption = currentDarkConfig,
                            onOptionSelected = { themeManager.setDarkModeConfig(it) },
                            isOptionEnabled = { darkConfigEnabled },
                            modifier = Modifier.alpha(darkConfigAlpha),
                        )

                        AnimatedVisibility(
                            visible = !darkConfigEnabled,
                            enter = fadeIn(motion.fastEffects()) + expandVertically(motion.defaultSpatial()),
                            exit = fadeOut(motion.fastEffects()) + shrinkVertically(motion.defaultSpatial()),
                        ) {
                            Text(
                                text = stringResource(Res.string.disabled_because_format, zenithName),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(SegmentedListGap),
                ) {
                    val amoledShape = segmentedItemShape(0, 2)
                    Surface(
                        modifier = Modifier.fillMaxWidth().alpha(amoledAlpha),
                        shape = amoledShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        ListItem(
                            modifier =
                                Modifier
                                    .clip(amoledShape)
                                    .zenithPointerHand(enabled = amoledEnabled)
                                    .toggleable(
                                        value = isAmoled,
                                        enabled = amoledEnabled,
                                        role = Role.Switch,
                                        onValueChange = { themeManager.setAmoledMode(it) },
                                    ),
                            trailingContent = {
                                Switch(
                                    checked = isAmoled,
                                    onCheckedChange = null,
                                    enabled = amoledEnabled,
                                )
                            },
                            supportingContent = {
                                val amoledReason =
                                    when {
                                        isZenithMode -> stringResource(Res.string.disabled_because_format, zenithName)
                                        !isDarkThemeActive ->
                                            stringResource(
                                                Res.string.disabled_because_format,
                                                stringResource(Res.string.color_light),
                                            )
                                        else -> stringResource(Res.string.settings_amoled_desc)
                                    }
                                Text(
                                    text = amoledReason,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = {
                                Text(stringResource(Res.string.settings_amoled_title))
                            },
                        )
                    }

                    val immersiveShape = segmentedItemShape(1, 2)
                    Surface(
                        modifier = Modifier.fillMaxWidth().alpha(immersiveAlpha),
                        shape = immersiveShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        ListItem(
                            modifier =
                                Modifier
                                    .clip(immersiveShape)
                                    .zenithPointerHand(enabled = immersiveEnabled)
                                    .toggleable(
                                        value = isImmersive,
                                        enabled = immersiveEnabled,
                                        role = Role.Switch,
                                        onValueChange = { themeManager.setImmersiveModeEnabled(it) },
                                    ),
                            trailingContent = {
                                Switch(
                                    checked = isImmersive,
                                    onCheckedChange = null,
                                    enabled = immersiveEnabled,
                                )
                            },
                            supportingContent = {
                                Text(
                                    text =
                                        if (immersiveEnabled) {
                                            stringResource(Res.string.settings_immersive_desc)
                                        } else {
                                            stringResource(Res.string.disabled_because_format, currentThemeName)
                                        },
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = {
                                Text(stringResource(Res.string.settings_immersive_title))
                            },
                        )
                    }
                }

                AppIconSelector(
                    themeManager = themeManager,
                )

                DefaultBookmarkTabSelector(
                    component = component,
                )

                Column {
                    SettingsCategoryTitle(
                        text = stringResource(Res.string.setting_blur),
                    )

                    val disabledReasonText =
                        when {
                            isPowerSave ->
                                stringResource(
                                    Res.string.disabled_because_format,
                                    stringResource(Res.string.setting_blur_power_save),
                                )
                            !isBlurEnabled ->
                                stringResource(
                                    Res.string.disabled_because_format,
                                    stringResource(Res.string.setting_blur),
                                )
                            else -> null
                        }

                    SettingsGroupCard {
                        SettingsToggleRow(
                            title = stringResource(Res.string.setting_blur),
                            subtitle =
                                if (isPowerSave) {
                                    stringResource(Res.string.setting_blur_power_save)
                                } else {
                                    stringResource(Res.string.setting_blur_desc)
                                },
                            icon = Icons.Outlined.BlurOn,
                            checked = isBlurEnabled && !isPowerSave,
                            enabled = !isPowerSave,
                            onCheckedChange = { themeManager.setBlurEnabled(it) },
                        )
                        SettingsGroupDivider()
                        SettingsToggleRow(
                            title = stringResource(Res.string.setting_blur_panels),
                            subtitle = disabledReasonText ?: stringResource(Res.string.setting_blur_panels_desc),
                            checked = isBlurPanels,
                            enabled = blurChildrenEnabled,
                            onCheckedChange = { themeManager.setBlurPanelsEnabled(it) },
                            modifier = Modifier.alpha(blurChildrenAlpha),
                        )
                        SettingsGroupDivider()
                        SettingsToggleRow(
                            title = stringResource(Res.string.setting_blur_cards),
                            subtitle = disabledReasonText ?: stringResource(Res.string.setting_blur_cards_desc),
                            checked = isBlurCards,
                            enabled = blurChildrenEnabled,
                            onCheckedChange = { themeManager.setBlurCardsEnabled(it) },
                            modifier = Modifier.alpha(blurChildrenAlpha),
                        )
                        SettingsGroupDivider()
                        SettingsToggleRow(
                            title = stringResource(Res.string.setting_blur_details),
                            subtitle = disabledReasonText ?: stringResource(Res.string.setting_blur_details_desc),
                            checked = isBlurDetails,
                            enabled = blurChildrenEnabled,
                            onCheckedChange = { themeManager.setBlurDetailsEnabled(it) },
                            modifier = Modifier.alpha(blurChildrenAlpha),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(bottomSpacerHeight + padding.calculateBottomPadding()))
            }
        }
    }
}
