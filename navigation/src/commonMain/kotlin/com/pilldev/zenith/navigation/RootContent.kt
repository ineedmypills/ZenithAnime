package com.pilldev.zenith.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import com.arkivanov.decompose.ExperimentalDecomposeApi
import com.arkivanov.decompose.extensions.compose.experimental.stack.ChildStack
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.PredictiveBackParams
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.StackAnimator
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.plus
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.slide
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.stack.animation.predictiveback.androidPredictiveBackAnimatableV2
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.pilldev.zenith.feature.details.ui.character.CharacterScreen
import com.pilldev.zenith.feature.details.ui.manga.MangaScreen
import com.pilldev.zenith.feature.details.ui.person.PersonScreen
import com.pilldev.zenith.feature.search.ui.SearchContent
import com.pilldev.zenith.feature.settings.ui.BookmarkImportScreen
import com.pilldev.zenith.feature.settings.ui.MemoryManagementScreen
import com.pilldev.zenith.feature.settings.ui.categories.ProvidersCategory
import com.pilldev.zenith.feature.settings.ui.provider.ProviderSettingsScreen
import com.pilldev.zenith.navigation.ui.CommandPaletteDialog
import com.pilldev.zenith.navigation.ui.ProviderStoreRouteScreen
import com.pilldev.zenith.navigation.ui.ShortcutsDialog
import com.pilldev.zenith.ui.motion.LocalNavAnimatedContentScope
import com.pilldev.zenith.ui.motion.LocalNavAnimatedVisibilityScope
import com.pilldev.zenith.ui.motion.LocalSharedTransitionScope
import com.pilldev.zenith.ui.motion.LocalTransitioningAnimeId
import com.pilldev.zenith.ui.theme.LocalHazeState
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.zenithMotion
import dev.chrisbanes.haze.rememberHazeState

/**
 * Unified RootContent Composable displaying navigation screens using Decompose child stack and overlay slots.
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalDecomposeApi::class)
@Composable
public fun RootContent(
    component: RootComponent,
    modifier: Modifier = Modifier,
    isTv: Boolean = false,
    onToggleFullscreen: () -> Unit = {},
    onToggleTheme: () -> Unit = {},
) {
    val rootHazeState = rememberHazeState()
    val motionScheme = MaterialTheme.zenithMotion
    val isLowPerf = LocalIsLowPerf.current
    val reduceMotion = isLowPerf || motionScheme.isReducedMotion
    val effectsFadeSpec = if (reduceMotion) motionScheme.defaultEffects<Float>() else motionScheme.slowEffects<Float>()
    val spatialSlideSpec = motionScheme.screenTransitionSpatial<Float>()

    SharedTransitionLayout(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        val childStackState by component.childStack.subscribeAsState()
        val activeInstance = childStackState.active.instance

        ChildStack(
            stack = component.childStack,
            modifier = Modifier.fillMaxSize(),
            animation =
                stackAnimation(
                    disableInputDuringAnimation = false,
                    predictiveBackParams = { stack ->
                        if (stack.backStack.isNotEmpty()) {
                            PredictiveBackParams(
                                backHandler = component.backHandler,
                                onBack = { component.onBack() },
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
                    selector = { child, otherChild, _, _ ->
                        getRootStackAnimator(
                            childConfig = child.configuration,
                            otherConfig = otherChild.configuration,
                            reduceMotion = reduceMotion,
                            effectsFadeSpec = effectsFadeSpec,
                            spatialSlideSpec = spatialSlideSpec,
                        )
                    },
                ),
        ) { targetChild ->
            val targetInstance = targetChild.instance
            val isActiveChild = targetInstance === activeInstance
            val transitioningDetails =
                (activeInstance as? RootComponent.Child.Details)
                    ?: (targetInstance as? RootComponent.Child.Details)
            val transitioningAnimeId = transitioningDetails?.animeId

            CompositionLocalProvider(
                LocalSharedTransitionScope provides this@SharedTransitionLayout,
                LocalNavAnimatedVisibilityScope provides this,
                LocalNavAnimatedContentScope provides this,
                LocalTransitioningAnimeId provides transitioningAnimeId,
                LocalHazeState provides (LocalHazeState.current ?: rootHazeState),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .zIndex(if (isActiveChild) 1f else 0f),
                ) {
                    RootChild(targetChild.instance, component, isTv)
                }
            }
        }
    }

    val overlaySlot by component.overlaySlot.subscribeAsState()
    val activeOverlay = overlaySlot.child?.instance
    var cachedOverlayChild by remember { mutableStateOf<OverlayChild?>(null) }
    if (activeOverlay != null) {
        cachedOverlayChild = activeOverlay
    }

    val overlayScaleSpec = motionScheme.fastSpatial<Float>()
    AnimatedVisibility(
        visible = activeOverlay != null,
        enter =
            if (reduceMotion) {
                fadeIn(effectsFadeSpec)
            } else {
                fadeIn(effectsFadeSpec) + androidx.compose.animation.scaleIn(overlayScaleSpec, initialScale = 0.96f)
            },
        exit =
            if (reduceMotion) {
                fadeOut(effectsFadeSpec)
            } else {
                fadeOut(effectsFadeSpec) + androidx.compose.animation.scaleOut(overlayScaleSpec, targetScale = 0.96f)
            },
    ) {
        cachedOverlayChild?.let { overlayChild ->
            when (overlayChild) {
                OverlayChild.CommandPalette -> {
                    CommandPaletteDialog(
                        rootComponent = component,
                        onDismiss = { component.dismissOverlay() },
                        onToggleFullscreen = onToggleFullscreen,
                        onToggleTheme = onToggleTheme,
                    )
                }
                OverlayChild.ShortcutsCheatsheet -> {
                    ShortcutsDialog(
                        onDismiss = { component.dismissOverlay() },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalDecomposeApi::class)
private fun getRootStackAnimator(
    childConfig: Any,
    otherConfig: Any,
    reduceMotion: Boolean,
    effectsFadeSpec: FiniteAnimationSpec<Float>,
    spatialSlideSpec: FiniteAnimationSpec<Float>,
): StackAnimator {
    val isSplash =
        childConfig == RootComponent.Config.Splash ||
            otherConfig == RootComponent.Config.Splash
    val isDetails =
        childConfig is RootComponent.Config.Details ||
            otherConfig is RootComponent.Config.Details
    val isPlayer =
        childConfig is RootComponent.Config.Player ||
            otherConfig is RootComponent.Config.Player

    return if (reduceMotion || isSplash || isDetails || isPlayer) {
        fade(animationSpec = effectsFadeSpec)
    } else {
        slide(animationSpec = spatialSlideSpec) + fade(animationSpec = effectsFadeSpec)
    }
}

@Composable
private fun RootChild(
    child: RootComponent.Child,
    component: RootComponent,
    isTv: Boolean,
) {
    when (child) {
        is RootComponent.Child.Splash ->
            RootSplashContent()
        is RootComponent.Child.Onboarding ->
            RootOnboardingContent(child = child, component = component)
        is RootComponent.Child.Main ->
            RootMainContent(child = child, component = component, isTv = isTv)
        is RootComponent.Child.Details ->
            RootDetailsContent(child = child, component = component)
        is RootComponent.Child.Player ->
            RootPlayerContent(child = child, component = component)
        is RootComponent.Child.WebAuth ->
            WebAuthContent(
                component = child.component,
                onBack = { component.onBack() },
                onAuthSuccess = { component.onBack() },
            )
        is RootComponent.Child.ProviderSettings -> {
            val settingsComponent = child.settingsComponent
            val destination = resolveProviderRouteDestination(child.providerId)
            when {
                settingsComponent != null && destination == ProviderRouteDestination.STORE -> {
                    ProviderStoreRouteScreen(
                        component = settingsComponent,
                        onBack = { component.onBack() },
                    )
                }
                settingsComponent != null && destination == ProviderRouteDestination.INSTALLED -> {
                    val settingsState by settingsComponent.models.subscribeAsState()
                    ProvidersCategory(
                        component = settingsComponent,
                        onNavigateToProviderSettings = { pId -> component.navigateToProviderSettings(pId) },
                        onBack = { component.onBack() },
                        state = settingsState,
                    )
                }
                else -> {
                    ProviderSettingsScreen(
                        component = child.component,
                        onBack = { component.onBack() },
                        onNavigateToProviderSettings = { pId -> component.navigateToProviderSettings(pId) },
                        onNavigateToWebAuth = { url, pId -> component.navigateToWebAuth(url, pId) },
                    )
                }
            }
        }
        is RootComponent.Child.Search ->
            SearchContent(component = child.component)
        is RootComponent.Child.BookmarkImport ->
            BookmarkImportScreen(
                component = child.component,
                onBack = { component.onBack() },
            )
        is RootComponent.Child.MemoryManagement ->
            MemoryManagementScreen(
                component = child.component,
                onBack = { component.onBack() },
            )
        is RootComponent.Child.Character ->
            CharacterScreen(
                component = child.component,
                modifier = Modifier.fillMaxSize(),
            )
        is RootComponent.Child.Person ->
            PersonScreen(
                component = child.component,
                modifier = Modifier.fillMaxSize(),
            )
        is RootComponent.Child.Manga ->
            MangaScreen(
                component = child.component,
                modifier = Modifier.fillMaxSize(),
            )
    }
}
