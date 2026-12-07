package com.pilldev.zenith.feature.settings.ui.categories

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.remember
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
import zenith.core.ui.generated.resources.setting_blur_panels
import zenith.core.ui.generated.resources.setting_blur_panels_desc
import zenith.core.ui.generated.resources.setting_blur_power_save
import zenith.core.ui.generated.resources.setting_color_scheme
import zenith.core.ui.generated.resources.settings_amoled_desc
import zenith.core.ui.generated.resources.settings_amoled_title
import zenith.core.ui.generated.resources.settings_amoled_zenith_recommended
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
    val isPowerSave by systemStatusManager.isPowerSaveMode.collectAsState()
    val isDarkThemeActive = LocalIsDarkTheme.current
    val baseCapabilities = com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities.current
    val deviceCapabilities = remember(baseCapabilities, isPowerSave) {
        baseCapabilities.copy(isPowerSaveMode = isPowerSave || baseCapabilities.isPowerSaveMode)
    }
    val compatInput = remember(
        currentThemeMode,
        currentDarkConfig,
        isDarkThemeActive,
        isAmoled,
        isImmersive,
        isBlurEnabled,
    ) {
        com.pilldev.zenith.domain.model.OptionCompatibilityInput(
            themeMode = currentThemeMode,
            darkModeConfig = currentDarkConfig,
            systemDarkTheme = isDarkThemeActive,
            isAmoledEnabled = isAmoled,
            isImmersiveEnabled = isImmersive,
            isBlurEnabled = isBlurEnabled,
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
            optionId = com.pilldev.zenith.domain.model.AppOptionId.THEME_EXPRESSIVE,
            capabilities = deviceCapabilities,
            providers = com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
            input = compatInput,
        )
    }
    val amoledAvailability = remember(deviceCapabilities, compatInput) {
        com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
            optionId = com.pilldev.zenith.domain.model.AppOptionId.AMOLED_DARK,
            capabilities = deviceCapabilities,
            providers = com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
            input = compatInput,
        )
    }
    val immersiveAvailability = remember(deviceCapabilities, compatInput) {
        com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
            optionId = com.pilldev.zenith.domain.model.AppOptionId.IMMERSIVE_THEME,
            capabilities = deviceCapabilities,
            providers = com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
            input = compatInput,
        )
    }
    val blurAvailability = remember(deviceCapabilities, compatInput) {
        com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
            optionId = com.pilldev.zenith.domain.model.AppOptionId.BLUR_GLASS,
            capabilities = deviceCapabilities,
            providers = com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
            input = compatInput,
        )
    }
    val handleResolution: (com.pilldev.zenith.domain.model.OptionResolution) -> Unit = { res ->
        if (res is com.pilldev.zenith.domain.model.OptionResolution.EnableDarkTheme) {
            themeManager.setDarkModeConfig(DarkModeConfig.DARK)
        }
    }
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val isNavRail = rememberNavigationSuiteType() == NavigationSuiteType.NavigationRail
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val bottomSpacerHeight by animateDpAsState(
        targetValue = com.pilldev.zenith.ui.layout.zenithBottomContentPadding(),
        animationSpec = MaterialTheme.zenithMotion.defaultSpatial(),
        label = "appearance_bottom_spacer",
    )

    val isZenithMode = currentThemeMode == ThemeMode.ZENITH
    val zenithName = stringResource(Res.string.theme_zenith)
    val materialName = stringResource(Res.string.theme_material)
    val standardName = stringResource(Res.string.theme_standard)

    val amoledEnabled = amoledAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Available
    val amoledAlpha by animateFloatAsState(
        targetValue = if (amoledEnabled) 1f else 0.38f,
        animationSpec = MaterialTheme.zenithMotion.fastEffects(),
        label = "amoled_alpha",
    )

    val immersiveEnabled = immersiveAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Available
    val immersiveAlpha by animateFloatAsState(
        targetValue = if (immersiveEnabled) 1f else 0.38f,
        animationSpec = MaterialTheme.zenithMotion.fastEffects(),
        label = "immersive_alpha",
    )

    val blurMasterEnabled = blurAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Available
    val blurChildrenEnabled = effectiveSettings.effectiveBlur && blurMasterEnabled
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
                                listOfNotNull(
                                    ThemeMode.ZENITH to zenithName,
                                    if (expressiveAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Available) {
                                        ThemeMode.EXPRESSIVE to materialName
                                    } else {
                                        null
                                    },
                                    ThemeMode.STANDARD to standardName,
                                ),
                            selectedOption = effectiveSettings.effectiveThemeMode,
                            onOptionSelected = { themeManager.setThemeMode(it) },
                        )
                        if (expressiveAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Blocked) {
                            Spacer(modifier = Modifier.height(8.dp))
                            com.pilldev.zenith.ui.compatibility.OptionBlockNotice(
                                availability = expressiveAvailability,
                                testTag = "notice_theme_expressive",
                            )
                        }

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
                        )
                    }
                }

                Column(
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
                                        .clip(amoledShape)
                                        .zenithPointerHand(enabled = amoledEnabled)
                                        .toggleable(
                                            value = effectiveSettings.effectiveAmoled,
                                            enabled = amoledEnabled,
                                            role = Role.Switch,
                                            onValueChange = { themeManager.setAmoledMode(it) },
                                        ),
                                trailingContent = {
                                    Switch(
                                        checked = effectiveSettings.effectiveAmoled,
                                        onCheckedChange = null,
                                        enabled = amoledEnabled,
                                    )
                                },
                                supportingContent = {
                                    val amoledDesc =
                                        if (isZenithMode) {
                                            stringResource(Res.string.settings_amoled_zenith_recommended)
                                        } else {
                                            stringResource(Res.string.settings_amoled_desc)
                                        }
                                    Text(
                                        text = amoledDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = {
                                    Text(stringResource(Res.string.settings_amoled_title))
                                },
                            )
                            if (amoledAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Blocked) {
                                com.pilldev.zenith.ui.compatibility.OptionBlockNotice(
                                    availability = amoledAvailability,
                                    onResolve = handleResolution,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                                    testTag = "notice_amoled",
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
                                        .clip(immersiveShape)
                                        .zenithPointerHand(enabled = immersiveEnabled)
                                        .toggleable(
                                            value = effectiveSettings.effectiveImmersive,
                                            enabled = immersiveEnabled,
                                            role = Role.Switch,
                                            onValueChange = { themeManager.setImmersiveModeEnabled(it) },
                                        ),
                                trailingContent = {
                                    Switch(
                                        checked = effectiveSettings.effectiveImmersive,
                                        onCheckedChange = null,
                                        enabled = immersiveEnabled,
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = stringResource(Res.string.settings_immersive_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = {
                                    Text(stringResource(Res.string.settings_immersive_title))
                                },
                            )
                            if (immersiveAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Blocked) {
                                com.pilldev.zenith.ui.compatibility.OptionBlockNotice(
                                    availability = immersiveAvailability,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                                    testTag = "notice_immersive",
                                )
                            }
                        }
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

                    if (blurAvailability is com.pilldev.zenith.domain.model.OptionAvailability.Blocked) {
                        com.pilldev.zenith.ui.compatibility.GroupBlockBanner(
                            availability = blurAvailability,
                            modifier = Modifier.padding(bottom = 8.dp),
                            testTag = "notice_blur",
                        )
                    }

                    SettingsGroupCard {
                        SettingsToggleRow(
                            title = stringResource(Res.string.setting_blur),
                            subtitle = stringResource(Res.string.setting_blur_desc),
                            icon = Icons.Outlined.BlurOn,
                            checked = effectiveSettings.effectiveBlur,
                            enabled = blurMasterEnabled,
                            onCheckedChange = { themeManager.setBlurEnabled(it) },
                        )
                        SettingsGroupDivider()
                        SettingsToggleRow(
                            title = stringResource(Res.string.setting_blur_panels),
                            subtitle = stringResource(Res.string.setting_blur_panels_desc),
                            checked = isBlurPanels,
                            enabled = blurChildrenEnabled,
                            onCheckedChange = { themeManager.setBlurPanelsEnabled(it) },
                            modifier = Modifier.alpha(blurChildrenAlpha),
                        )
                        SettingsGroupDivider()
                        SettingsToggleRow(
                            title = stringResource(Res.string.setting_blur_cards),
                            subtitle = stringResource(Res.string.setting_blur_cards_desc),
                            checked = isBlurCards,
                            enabled = blurChildrenEnabled,
                            onCheckedChange = { themeManager.setBlurCardsEnabled(it) },
                            modifier = Modifier.alpha(blurChildrenAlpha),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(bottomSpacerHeight + padding.calculateBottomPadding()))
            }
        }
    }
}
