package com.pilldev.zenith.navigation.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.feature.settings.ui.categories.providers.ProviderStoreView
import com.pilldev.zenith.ui.components.ZenithScaffold
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalBlurSettings
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.LocalHazeState
import com.pilldev.zenith.ui.theme.zenithMotion
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.material3.Material3
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.back_content_description
import zenith.core.ui.generated.resources.store_title

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProviderStoreRouteScreen(
    component: SettingsComponent,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hazeState = LocalHazeState.current
    val isBlurEnabled = LocalBlurSettings.current.panels
    val isHazeApplied = isBlurEnabled && hazeState != null
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val isScrolled = scrollBehavior.state.overlappedFraction > 0.01f
    val barSurfaceColor by animateColorAsState(
        targetValue =
            if (isScrolled) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
        animationSpec = MaterialTheme.zenithMotion.fastEffects(),
        label = "StoreRouteTopBarColor",
    )
    val backInteraction = remember { MutableInteractionSource() }

    ZenithScaffold(
        modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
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
                            text = stringResource(Res.string.store_title),
                            style = LocalEmphasizedTypography.current.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        val backDescription = stringResource(Res.string.back_content_description)
                        ZenithTooltip(text = backDescription) {
                            IconButton(
                                onClick = onBack,
                                interactionSource = backInteraction,
                                modifier =
                                    Modifier
                                        .minimumInteractiveComponentSize()
                                        .zenithPointerHand()
                                        .zenithFocusRing(
                                            shape = CircleShape,
                                            interactionSource = backInteraction,
                                            focusable = false,
                                        ),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = backDescription,
                                )
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior,
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent,
                        ),
                )
            }
        },
    ) { padding ->
        ProviderStoreView(
            component = component,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        )
    }
}
