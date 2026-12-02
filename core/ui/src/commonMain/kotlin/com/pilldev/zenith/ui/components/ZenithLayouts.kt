package com.pilldev.zenith.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.pilldev.zenith.ui.system.SystemStatusManager
import com.pilldev.zenith.ui.theme.LocalBlurSettings
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.LocalHazeState
import com.pilldev.zenith.ui.theme.zenithMotion
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.material3.Material3
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZenithGlassTopBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    systemStatusManager: SystemStatusManager? = null,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val isLowPerf = systemStatusManager?.isPowerSaveMode?.collectAsState()?.value ?: false
    val blurEnabled = LocalBlurSettings.current.panels && !isLowPerf
    val hazeState = LocalHazeState.current
    val isHazeApplied = blurEnabled && hazeState != null
    val isScrolled = (scrollBehavior?.state?.overlappedFraction ?: 0f) > 0.01f

    val barColor by animateColorAsState(
        targetValue =
            if (isScrolled) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
        animationSpec = MaterialTheme.zenithMotion.fastEffects(),
        label = "TopBarContainerColor",
    )
    val hazeModifier =
        if (isHazeApplied) {
            Modifier.hazeBlur(
                input = HazeInput.Backdrop(hazeState),
                style = HazeBlurStyle.Material3(containerColor = barColor),
            )
        } else {
            Modifier.background(barColor)
        }

    Box(modifier = modifier.fillMaxWidth().then(hazeModifier)) {
        TopAppBar(
            title = {
                Text(
                    text = title,
                    style = LocalEmphasizedTypography.current.titleLarge,
                    color = titleColor,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            },
            navigationIcon = navigationIcon,
            actions = actions,
            scrollBehavior = scrollBehavior,
            colors =
                TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
        )
    }
}

@Composable
fun ZenithScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    content: @Composable (PaddingValues) -> Unit,
) {
    val isBlurEnabled = LocalBlurSettings.current.panels
    val currentHaze = LocalHazeState.current
    val fallbackHaze = rememberHazeState()
    val hazeState = currentHaze ?: fallbackHaze
    val navBars = WindowInsets.navigationBars
    val finalWindowInsets =
        remember(contentWindowInsets, navBars) {
            contentWindowInsets.exclude(navBars)
        }

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        Scaffold(
            modifier = modifier,
            topBar = topBar,
            bottomBar = bottomBar,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = finalWindowInsets,
        ) { paddingValues ->
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (isBlurEnabled) {
                                Modifier.hazeSource(state = hazeState)
                            } else {
                                Modifier
                            },
                        ),
            ) {
                content(paddingValues)
            }
        }
    }
}
