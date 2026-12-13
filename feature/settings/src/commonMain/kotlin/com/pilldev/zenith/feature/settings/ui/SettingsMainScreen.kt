package com.pilldev.zenith.feature.settings.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.ExperimentalDecomposeApi
import com.arkivanov.decompose.extensions.compose.experimental.stack.ChildStack
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.PredictiveBackParams
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.plus
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.slide
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.stack.animation.predictiveback.androidPredictiveBackAnimatableV2
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.feature.settings.store.SettingsStore
import com.pilldev.zenith.feature.settings.ui.categories.AboutFeedbackCategory
import com.pilldev.zenith.feature.settings.ui.categories.AccountCategory
import com.pilldev.zenith.feature.settings.ui.categories.AppearanceCategory
import com.pilldev.zenith.feature.settings.ui.categories.DebugDiagnosticsCategory
import com.pilldev.zenith.feature.settings.ui.categories.NotificationsCategory
import com.pilldev.zenith.feature.settings.ui.categories.PlayerCategory
import com.pilldev.zenith.feature.settings.ui.categories.PlayerGesturesCategory
import com.pilldev.zenith.feature.settings.ui.categories.ProvidersCategory
import com.pilldev.zenith.ui.components.ZenithScaffold
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.NavigationSuiteType
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.isAtLeastExpandedWidth
import com.pilldev.zenith.ui.layout.rememberNavigationSuiteType
import com.pilldev.zenith.ui.preview.FormFactorPreviews
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.SegmentedListGap
import com.pilldev.zenith.ui.theme.ZenithTheme
import com.pilldev.zenith.ui.theme.segmentedItemShape
import com.pilldev.zenith.ui.theme.zenithMotion
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.material3.Material3
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.settings_title

@OptIn(ExperimentalMaterial3Api::class, ExperimentalDecomposeApi::class)
@Composable
public fun SettingsMainScreen(
    component: SettingsComponent,
    onNavigateToBookmarkImport: () -> Unit,
    onNavigateToMemoryManagement: () -> Unit,
    onNavigateToProviderSettings: (String) -> Unit,
    onNavigateToWebAuth: (String, String) -> Unit = { _, _ -> },
    onNavigateToPlayerTest: () -> Unit = {},
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val state by component.models.subscribeAsState()
    val isDebug = component.systemStatusManager.isDebug
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val visibleSections =
        remember(isDebug) {
            if (isDebug) {
                SettingsSection.entries
            } else {
                SettingsSection.entries.filter { it != SettingsSection.DEBUG_DIAGNOSTICS }
            }
        }

    val deviceCapabilities = com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities.current
    val showNotificationsSection = remember(deviceCapabilities) {
        com.pilldev.zenith.domain.model.OptionCompatibilityValidator.evaluate(
            optionId = com.pilldev.zenith.domain.model.AppOptionId.NOTIFICATIONS_SECTION,
            capabilities = deviceCapabilities,
            providers = com.pilldev.zenith.domain.model.ProviderAvailability.NONE,
            input = com.pilldev.zenith.domain.model
                .OptionCompatibilityInput(),
        ) !is com.pilldev.zenith.domain.model.OptionAvailability.Hidden
    }
    val childStackState by component.childStack.subscribeAsState()
    val sectionGroups = remember(visibleSections, showNotificationsSection) {
        groupSettingsSections(visibleSections, showNotifications = showNotificationsSection)
    }
    var masterSelectedSection by rememberSaveable { mutableStateOf(SettingsSection.APPEARANCE) }
    val activeSectionChild = childStackState.active.instance as? SettingsComponent.Child.Section
    androidx.compose.runtime.LaunchedEffect(activeSectionChild) {
        if (activeSectionChild != null) {
            masterSelectedSection = activeSectionChild.section
        }
    }
    val fastEffectsSpec = MaterialTheme.zenithMotion.fastEffects<Float>()
    val defaultSpatialSpec = MaterialTheme.zenithMotion.defaultSpatial<Float>()

    AnimatedContent(
        targetState = widthSizeClass.isAtLeastExpandedWidth,
        transitionSpec = {
            (fadeIn(animationSpec = fastEffectsSpec) + scaleIn(initialScale = 0.985f, animationSpec = defaultSpatialSpec)) togetherWith
                (fadeOut(animationSpec = fastEffectsSpec) + scaleOut(targetScale = 0.985f, animationSpec = defaultSpatialSpec))
        },
        label = "settings_ui_mode_transition",
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) { isExpanded ->
        if (isExpanded) {
            val activeChild = childStackState.active.instance
            val displayedSection = (activeChild as? SettingsComponent.Child.Section)?.section ?: masterSelectedSection
            SettingsExpandedLayout(
                component = component,
                state = state,
                isDebug = isDebug,
                sectionGroups = sectionGroups,
                displayedSection = displayedSection,
                onSelectSection = { item ->
                    masterSelectedSection = item
                    if (activeChild is SettingsComponent.Child.Section) {
                        component.onBack()
                    }
                },
                onNavigateToBookmarkImport = onNavigateToBookmarkImport,
                onNavigateToMemoryManagement = onNavigateToMemoryManagement,
                onNavigateToProviderSettings = onNavigateToProviderSettings,
                onNavigateToPlayerTest = onNavigateToPlayerTest,
            )
        } else {
            SettingsCompactLayout(
                component = component,
                state = state,
                isDebug = isDebug,
                sectionGroups = sectionGroups,
                widthSizeClass = widthSizeClass,
                onNavigateToBookmarkImport = onNavigateToBookmarkImport,
                onNavigateToMemoryManagement = onNavigateToMemoryManagement,
                onNavigateToProviderSettings = onNavigateToProviderSettings,
                onNavigateToWebAuth = onNavigateToWebAuth,
                onNavigateToPlayerTest = onNavigateToPlayerTest,
                onBack = onBack,
            )
        }
    }
}

@Composable
private fun SettingsExpandedLayout(
    component: SettingsComponent,
    state: SettingsStore.State,
    isDebug: Boolean,
    sectionGroups: List<List<SettingsSection>>,
    displayedSection: SettingsSection,
    onSelectSection: (SettingsSection) -> Unit,
    onNavigateToBookmarkImport: () -> Unit,
    onNavigateToMemoryManagement: () -> Unit,
    onNavigateToProviderSettings: (String) -> Unit,
    onNavigateToPlayerTest: () -> Unit,
) {
    val isNavRail = rememberNavigationSuiteType() == NavigationSuiteType.NavigationRail
    val bottomPadding by animateDpAsState(
        targetValue = com.pilldev.zenith.ui.layout
            .zenithBottomContentPadding(),
        animationSpec = MaterialTheme.zenithMotion.defaultSpatial(),
        label = "settings_master_bottom_padding",
    )
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        SettingsMainListScaffold(
            sectionGroups = sectionGroups,
            selectedSection = displayedSection,
            horizontalPadding = 12.dp,
            bottomPadding = bottomPadding,
            compactDrawerStyle = true,
            onSelectSection = onSelectSection,
            modifier = Modifier.width(288.dp).fillMaxHeight(),
        )
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(top = 12.dp, bottom = 12.dp, end = 16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.background,
        ) {
            val fastEffectsSpec = MaterialTheme.zenithMotion.fastEffects<Float>()
            val spatialSlideSpec = MaterialTheme.zenithMotion.defaultSpatial<IntOffset>()
            CompositionLocalProvider(LocalSettingsShowBack provides false) {
                AnimatedContent(
                    targetState = displayedSection,
                    transitionSpec = {
                        (
                            slideInVertically(animationSpec = spatialSlideSpec) { it / 28 } +
                                fadeIn(animationSpec = fastEffectsSpec)
                        ) togetherWith
                            (
                                slideOutVertically(animationSpec = spatialSlideSpec) { -it / 28 } +
                                    fadeOut(animationSpec = fastEffectsSpec)
                            )
                    },
                    label = "settings_master_detail_pane",
                    modifier = Modifier.fillMaxSize(),
                ) { section ->
                    SettingsSectionDetailContent(
                        section = section,
                        component = component,
                        state = state,
                        isDebug = isDebug,
                        onNavigateToBookmarkImport = onNavigateToBookmarkImport,
                        onNavigateToMemoryManagement = onNavigateToMemoryManagement,
                        onNavigateToProviderSettings = onNavigateToProviderSettings,
                        onNavigateToPlayerTest = onNavigateToPlayerTest,
                        onBack = component::onBack,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalDecomposeApi::class)
@Composable
private fun SettingsCompactLayout(
    component: SettingsComponent,
    state: SettingsStore.State,
    isDebug: Boolean,
    sectionGroups: List<List<SettingsSection>>,
    widthSizeClass: com.pilldev.zenith.ui.layout.ZenithWidthSizeClass,
    onNavigateToBookmarkImport: () -> Unit,
    onNavigateToMemoryManagement: () -> Unit,
    onNavigateToProviderSettings: (String) -> Unit,
    onNavigateToWebAuth: (String, String) -> Unit,
    onNavigateToPlayerTest: () -> Unit,
    onBack: (() -> Unit)?,
) {
    val settingsMotion = MaterialTheme.zenithMotion
    val settingsReduceMotion = com.pilldev.zenith.ui.theme.LocalIsLowPerf.current || settingsMotion.isReducedMotion
    val stackSlideSpec = settingsMotion.screenTransitionSpatial<Float>()
    val stackFadeSpec = if (settingsReduceMotion) settingsMotion.defaultEffects<Float>() else settingsMotion.slowEffects<Float>()

    ChildStack(
        stack = component.childStack,
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        animation =
            stackAnimation(
                disableInputDuringAnimation = false,
                predictiveBackParams = { stack ->
                    if (stack.backStack.isNotEmpty()) {
                        PredictiveBackParams(
                            backHandler = component.backHandler,
                            onBack = component::onBack,
                            animatable = { initialBackEvent ->
                                androidPredictiveBackAnimatableV2(
                                    initialBackEvent = initialBackEvent,
                                )
                            },
                        )
                    } else {
                        null
                    }
                },
                selector = { _, _, _, _ ->
                    if (settingsReduceMotion) {
                        fade(animationSpec = stackFadeSpec)
                    } else {
                        slide(animationSpec = stackSlideSpec) +
                            fade(animationSpec = stackFadeSpec)
                    }
                },
            ),
    ) { targetChild ->
        Box(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier.fillMaxHeight().widthIn(max = 840.dp).background(MaterialTheme.colorScheme.background),
            ) {
                when (val child = targetChild.instance) {
                    is SettingsComponent.Child.Main -> {
                        val isNavRail = rememberNavigationSuiteType() == NavigationSuiteType.NavigationRail
                        val bottomPadding by animateDpAsState(
                            targetValue = com.pilldev.zenith.ui.layout
                                .zenithBottomContentPadding(),
                            animationSpec = MaterialTheme.zenithMotion.defaultSpatial(),
                            label = "settings_bottom_padding",
                        )
                        val horizontalPadding by animateDpAsState(
                            targetValue = widthSizeClass.horizontalMargin,
                            animationSpec = MaterialTheme.zenithMotion.defaultSpatial(),
                            label = "settings_horizontal_padding",
                        )
                        SettingsMainListScaffold(
                            sectionGroups = sectionGroups,
                            selectedSection = null,
                            horizontalPadding = horizontalPadding.coerceAtLeast(0.dp),
                            bottomPadding = bottomPadding,
                            onSelectSection = component::onSelectSection,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    is SettingsComponent.Child.Section -> {
                        SettingsSectionDetailContent(
                            section = child.section,
                            component = component,
                            state = state,
                            isDebug = isDebug,
                            onNavigateToBookmarkImport = onNavigateToBookmarkImport,
                            onNavigateToMemoryManagement = onNavigateToMemoryManagement,
                            onNavigateToProviderSettings = onNavigateToProviderSettings,
                            onNavigateToPlayerTest = onNavigateToPlayerTest,
                            onBack = component::onBack,
                        )
                    }
                }
            }
        }
    }
}

private fun groupSettingsSections(
    visibleSections: List<SettingsSection>,
    showNotifications: Boolean = true,
): List<List<SettingsSection>> =
    listOf(
        visibleSections.filter {
            it in
                listOfNotNull(
                    SettingsSection.APPEARANCE,
                    SettingsSection.PLAYER,
                    SettingsSection.GESTURES,
                    if (showNotifications) SettingsSection.NOTIFICATIONS else null,
                )
        },
        visibleSections.filter {
            it in
                listOf(
                    SettingsSection.PROVIDERS_FILTRATION,
                    SettingsSection.ACCOUNT_STORAGE,
                )
        },
        visibleSections.filter {
            it in
                listOf(
                    SettingsSection.ABOUT,
                    SettingsSection.DEBUG_DIAGNOSTICS,
                )
        },
    ).filter { it.isNotEmpty() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsMainListScaffold(
    sectionGroups: List<List<SettingsSection>>,
    selectedSection: SettingsSection?,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onSelectSection: (SettingsSection) -> Unit,
    modifier: Modifier = Modifier,
    compactDrawerStyle: Boolean = false,
) {
    val blurSettings = com.pilldev.zenith.ui.theme.LocalBlurSettings.current
    val isBlurEnabled = blurSettings.panels
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val isScrolled = scrollBehavior.state.overlappedFraction > 0.01f
    val barSurfaceColor by animateColorAsState(
        targetValue =
            when {
                compactDrawerStyle -> MaterialTheme.colorScheme.surfaceContainerLow
                isScrolled -> MaterialTheme.colorScheme.surfaceContainer
                else -> MaterialTheme.colorScheme.surface
            },
        animationSpec = MaterialTheme.zenithMotion.fastEffects(),
        label = "settings_topbar_color",
    )
    ZenithScaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            val hazeState = com.pilldev.zenith.ui.theme.LocalHazeState.current
            val isHazeApplied = isBlurEnabled && hazeState != null && !compactDrawerStyle
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (isHazeApplied) {
                                Modifier.hazeBlur(
                                    input = HazeInput.Backdrop(hazeState),
                                    style = HazeBlurStyle.Material3(containerColor = barSurfaceColor),
                                )
                            } else {
                                Modifier.background(barSurfaceColor)
                            },
                        ),
            ) {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(Res.string.settings_title),
                            style = LocalEmphasizedTypography.current.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    scrollBehavior = scrollBehavior,
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = androidx.compose.ui.graphics.Color.Transparent,
                            scrolledContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                        ),
                )
            }
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .then(
                        if (compactDrawerStyle) {
                            Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)
                        } else {
                            Modifier
                        },
                    ).verticalScroll(rememberScrollState())
                    .padding(horizontal = horizontalPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(modifier = Modifier.height((padding.calculateTopPadding() + 4.dp).coerceAtLeast(0.dp)))
            sectionGroups.forEachIndexed { groupIndex, group ->
                if (compactDrawerStyle && groupIndex > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                    )
                }
                val (avatarBg, avatarFg) =
                    when (groupIndex) {
                        0 ->
                            MaterialTheme.colorScheme.secondaryContainer to
                                MaterialTheme.colorScheme.onSecondaryContainer
                        1 ->
                            MaterialTheme.colorScheme.surfaceContainerHighest to
                                MaterialTheme.colorScheme.onSurfaceVariant
                        else ->
                            MaterialTheme.colorScheme.surfaceContainerHighest to
                                MaterialTheme.colorScheme.onSurfaceVariant
                    }
                Column(verticalArrangement = Arrangement.spacedBy(if (compactDrawerStyle) 4.dp else SegmentedListGap)) {
                    group.forEachIndexed { itemIndex, item ->
                        SettingsSectionCard(
                            section = item,
                            onClick = { onSelectSection(item) },
                            shape = segmentedItemShape(itemIndex, group.size),
                            selected = item == selectedSection,
                            avatarContainerColor = avatarBg,
                            avatarContentColor = avatarFg,
                            compactDrawerStyle = compactDrawerStyle,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height((bottomPadding + padding.calculateBottomPadding()).coerceAtLeast(0.dp)))
        }
    }
}

@Composable
private fun SettingsSectionDetailContent(
    section: SettingsSection,
    component: SettingsComponent,
    state: SettingsStore.State,
    isDebug: Boolean,
    onNavigateToBookmarkImport: () -> Unit,
    onNavigateToMemoryManagement: () -> Unit,
    onNavigateToProviderSettings: (String) -> Unit,
    onNavigateToPlayerTest: () -> Unit,
    onBack: () -> Unit,
) {
    when (section) {
        SettingsSection.APPEARANCE -> {
            AppearanceCategory(
                component = component,
                onBack = onBack,
            )
        }

        SettingsSection.PLAYER -> {
            PlayerCategory(
                component = component,
                onBack = onBack,
            )
        }

        SettingsSection.GESTURES -> {
            PlayerGesturesCategory(
                component = component,
                onBack = onBack,
            )
        }

        SettingsSection.NOTIFICATIONS -> {
            NotificationsCategory(
                component = component,
                onBack = onBack,
            )
        }

        SettingsSection.PROVIDERS_FILTRATION -> {
            ProvidersCategory(
                component = component,
                onNavigateToProviderSettings = onNavigateToProviderSettings,
                onBack = onBack,
                state = state,
            )
        }

        SettingsSection.ACCOUNT_STORAGE -> {
            AccountCategory(
                component = component,
                onNavigateToBookmarkImport = onNavigateToBookmarkImport,
                onNavigateToMemoryManagement = onNavigateToMemoryManagement,
                onBack = onBack,
                state = state,
            )
        }

        SettingsSection.ABOUT -> {
            AboutFeedbackCategory(
                onBack = onBack,
                systemStatusManager = component.systemStatusManager,
                onCopyDiagnosticReport = {
                    component.copyToClipboard(
                        text = component.buildSessionDiagnosticReport(),
                        label = "Zenith Diagnostics",
                    )
                },
                onExportDiagnosticReport = component::exportSessionDiagnosticReport,
            )
        }

        SettingsSection.DEBUG_DIAGNOSTICS -> {
            if (isDebug) {
                DebugDiagnosticsCategory(
                    component = component,
                    onBack = onBack,
                    onNavigateToPlayerTest = onNavigateToPlayerTest,
                )
            }
        }
    }
}

@FormFactorPreviews
@Composable
private fun SettingsMainListPreview() {
    ZenithTheme {
        val groups = remember {
            groupSettingsSections(
                SettingsSection.entries.filter { it != SettingsSection.DEBUG_DIAGNOSTICS },
            )
        }
        SettingsMainListScaffold(
            sectionGroups = groups,
            selectedSection = SettingsSection.APPEARANCE,
            horizontalPadding = 16.dp,
            bottomPadding = 24.dp,
            onSelectSection = {},
        )
    }
}
