package com.pilldev.zenith.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.tab_bookmarks
import zenith.core.ui.generated.resources.tab_home
import zenith.core.ui.generated.resources.tab_search
import zenith.core.ui.generated.resources.tab_settings

@Serializable
public enum class DesktopNavDestination(
    public val labelRes: StringResource,
    public val icon: ImageVector,
    public val selectedIcon: ImageVector = icon,
) {
    HOME(Res.string.tab_home, Icons.Outlined.Home, Icons.Filled.Home),
    SEARCH(Res.string.tab_search, Icons.Outlined.Search, Icons.Filled.Search),
    BOOKMARKS(Res.string.tab_bookmarks, Icons.Outlined.FavoriteBorder, Icons.Filled.Favorite),
    SETTINGS(Res.string.tab_settings, Icons.Outlined.Settings, Icons.Filled.Settings),
}

@Composable
public fun DesktopNavigationRail(
    selectedDestination: DesktopNavDestination,
    onDestinationSelected: (DesktopNavDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationRail(
        modifier =
            modifier
                .fillMaxHeight(),
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        header = {
            ZenithAppLogo(
                size = 36.dp,
                modifier = Modifier.padding(top = 16.dp, bottom = 16.dp),
            )
        },
    ) {
        DesktopNavDestination.entries.forEach { destination ->
            val isSelected = destination == selectedDestination
            val destLabel = stringResource(destination.labelRes)
            val interactionSource = remember { MutableInteractionSource() }

            ZenithTooltip(text = destLabel) {
                NavigationRailItem(
                    selected = isSelected,
                    onClick = { onDestinationSelected(destination) },
                    interactionSource = interactionSource,
                    icon = {
                        Icon(
                            imageVector = if (isSelected) destination.selectedIcon else destination.icon,
                            contentDescription = destLabel,
                        )
                    },
                    label = {
                        Text(
                            text = destLabel,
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
                    alwaysShowLabel = true,
                    colors =
                        NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    modifier =
                        Modifier
                            .testTag("nav_dest_${destination.name.lowercase()}")
                            .zenithPointerHand(),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
