package com.pilldev.zenith.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pilldev.zenith.ui.components.DesktopNavDestination
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.material3.Material3
import org.jetbrains.compose.resources.stringResource

private fun DesktopNavDestination.toMainTab(): MainComponent.Tab =
    when (this) {
        DesktopNavDestination.HOME -> MainComponent.Tab.HOME
        DesktopNavDestination.SEARCH -> MainComponent.Tab.SEARCH
        DesktopNavDestination.BOOKMARKS -> MainComponent.Tab.BOOKMARKS
        DesktopNavDestination.SETTINGS -> MainComponent.Tab.SETTINGS
    }

@Composable
internal fun RootMainBottomBar(
    selectedTab: MainComponent.Tab,
    @Suppress("UNUSED_PARAMETER")
    isLowPerf: Boolean,
    isBlurEnabled: Boolean,
    mainHazeState: HazeState,
    onTabSelect: (MainComponent.Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val barSurfaceColor = MaterialTheme.colorScheme.surfaceContainer
    NavigationBar(
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        modifier =
            modifier
                .zIndex(10f)
                .then(
                    if (isBlurEnabled) {
                        Modifier.hazeBlur(
                            input = HazeInput.Backdrop(mainHazeState),
                            style = HazeBlurStyle.Material3(containerColor = barSurfaceColor),
                        )
                    } else {
                        Modifier.background(barSurfaceColor)
                    },
                ),
    ) {
        DesktopNavDestination.entries.forEach { destination ->
            val tab = destination.toMainTab()
            val isSelected = selectedTab == tab
            val label = stringResource(destination.labelRes)
            val interactionSource = remember { MutableInteractionSource() }

            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelect(tab) },
                interactionSource = interactionSource,
                icon = {
                    ZenithTooltip(text = label) {
                        Icon(
                            imageVector = if (isSelected) destination.selectedIcon else destination.icon,
                            contentDescription = label,
                        )
                    }
                },
                label = {
                    Text(
                        text = label,
                        style =
                            if (isSelected) {
                                LocalEmphasizedTypography.current.labelMedium
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors =
                    NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                modifier = Modifier.zenithPointerHand(),
            )
        }
    }
}
