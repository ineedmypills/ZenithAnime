package com.pilldev.zenith.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.material3.Material3
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.tab_bookmarks
import zenith.core.ui.generated.resources.tab_home
import zenith.core.ui.generated.resources.tab_search
import zenith.core.ui.generated.resources.tab_settings

internal data class BottomBarTabItem(
    val tab: MainComponent.Tab,
    val unselectedIcon: ImageVector,
    val selectedIcon: ImageVector,
    val labelRes: StringResource,
)

internal val TAB_ITEMS: List<BottomBarTabItem> =
    listOf(
        BottomBarTabItem(MainComponent.Tab.HOME, Icons.Outlined.Home, Icons.Filled.Home, Res.string.tab_home),
        BottomBarTabItem(MainComponent.Tab.SEARCH, Icons.Outlined.Search, Icons.Filled.Search, Res.string.tab_search),
        BottomBarTabItem(
            MainComponent.Tab.BOOKMARKS,
            Icons.Outlined.FavoriteBorder,
            Icons.Filled.Favorite,
            Res.string.tab_bookmarks,
        ),
        BottomBarTabItem(
            MainComponent.Tab.SETTINGS,
            Icons.Outlined.Settings,
            Icons.Filled.Settings,
            Res.string.tab_settings,
        ),
    )

@Composable
internal fun RootMainBottomBar(
    selectedTab: MainComponent.Tab,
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
                        Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
                    },
                ),
    ) {
        TAB_ITEMS.forEach { item ->
            val isSelected = selectedTab == item.tab
            val label = stringResource(item.labelRes)
            val interactionSource = remember { MutableInteractionSource() }

            Box(modifier = Modifier.weight(1f)) {
                ZenithTooltip(
                    text = label,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { onTabSelect(item.tab) },
                            interactionSource = interactionSource,
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = label,
                                )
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
                                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                ),
                            modifier =
                                Modifier
                                    .semantics { role = Role.Tab }
                                    .zenithPointerHand(),
                        )
                    }
                }
            }
        }
    }
}
