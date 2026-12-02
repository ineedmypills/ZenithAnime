package com.pilldev.zenith.feature.settings.ui.categories

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.ThemeSettingsDelegate
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.ui.LocalPlatformInfoProvider
import com.pilldev.zenith.ui.components.AppIconVariant
import com.pilldev.zenith.ui.components.ZenithAppLogo
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.isAtLeastExpandedWidth
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.icon_primary
import zenith.core.ui.generated.resources.icon_primary_inverted
import zenith.core.ui.generated.resources.icon_secondary
import zenith.core.ui.generated.resources.icon_secondary_inverted
import zenith.core.ui.generated.resources.setting_app_icon
import zenith.core.ui.generated.resources.setting_default_bookmark_tab
import zenith.core.ui.generated.resources.setting_default_bookmark_tab_desc
import zenith.core.ui.generated.resources.setting_dynamic_icon
import zenith.core.ui.generated.resources.setting_dynamic_icon_desc
import zenith.core.ui.generated.resources.status_all
import zenith.core.ui.generated.resources.status_completed
import zenith.core.ui.generated.resources.status_dropped
import zenith.core.ui.generated.resources.status_on_hold
import zenith.core.ui.generated.resources.status_planned
import zenith.core.ui.generated.resources.status_watching

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DefaultBookmarkTabSelector(
    component: SettingsComponent,
    modifier: Modifier = Modifier,
) {
    val playerSettingsManager = component.playerSettingsManager
    val currentTab by playerSettingsManager.defaultBookmarkTab.collectAsState()
    val catAll = stringResource(Res.string.status_all)
    val catWatching = stringResource(Res.string.status_watching)
    val catPlanned = stringResource(Res.string.status_planned)
    val catCompleted = stringResource(Res.string.status_completed)
    val catOnHold = stringResource(Res.string.status_on_hold)
    val catDropped = stringResource(Res.string.status_dropped)

    val options =
        remember(catAll, catWatching, catPlanned, catCompleted, catOnHold, catDropped) {
            listOf(
                "all" to catAll,
                "watching" to catWatching,
                "planned" to catPlanned,
                "completed" to catCompleted,
                "on_hold" to catOnHold,
                "dropped" to catDropped,
            )
        }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(Res.string.setting_default_bookmark_tab),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(Res.string.setting_default_bookmark_tab_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                options.forEach { (code, name) ->
                    val isSelected = currentTab == code
                    FilterChip(
                        modifier = Modifier.zenithPointerHand(),
                        selected = isSelected,
                        onClick = { playerSettingsManager.setDefaultBookmarkTab(code) },
                        shape = CircleShape,
                        border = null,
                        label = {
                            Text(
                                text = name,
                                style = if (isSelected) {
                                    LocalEmphasizedTypography.current.labelMedium
                                } else {
                                    MaterialTheme.typography.labelMedium
                                },
                            )
                        },
                        colors =
                            FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
internal fun AppIconSelector(
    themeManager: ThemeSettingsDelegate,
    modifier: Modifier = Modifier,
) {
    val currentAppIcon by themeManager.appIcon.collectAsState()
    val isDynamicIcon by themeManager.isDynamicIconColorEnabled.collectAsState()

    val icons =
        remember {
            listOf(
                AppIconVariant.PRIMARY to Res.string.icon_primary,
                AppIconVariant.PRIMARY_INVERTED to Res.string.icon_primary_inverted,
                AppIconVariant.SECONDARY to Res.string.icon_secondary,
                AppIconVariant.SECONDARY_INVERTED to Res.string.icon_secondary_inverted,
            )
        }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(Res.string.setting_app_icon),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            val platform = LocalPlatformInfoProvider.current.platform
            if (platform != AppPlatform.Desktop) {
                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    ListItem(
                        modifier =
                            Modifier
                                .clip(MaterialTheme.shapes.large)
                                .toggleable(
                                    value = isDynamicIcon,
                                    role = Role.Switch,
                                    onValueChange = { themeManager.setDynamicIconColorEnabled(it) },
                                ),
                        trailingContent = {
                            Switch(
                                checked = isDynamicIcon,
                                onCheckedChange = null,
                            )
                        },
                        supportingContent = {
                            Text(
                                text = stringResource(Res.string.setting_dynamic_icon_desc),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = {
                            Text(text = stringResource(Res.string.setting_dynamic_icon))
                        },
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            } else {
                Spacer(modifier = Modifier.height(12.dp))
            }

            val isExpanded = LocalZenithWidthSizeClass.current.isAtLeastExpandedWidth
            if (isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth().selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    icons.forEach { (variant, titleRes) ->
                        AppIconCard(
                            variant = variant,
                            title = stringResource(titleRes),
                            isSelected = currentAppIcon == variant.id,
                            onClick = { themeManager.setAppIcon(variant.id) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val (primaryVariant, primaryTitleRes) = icons[0]
                        val (primaryInvVariant, primaryInvTitleRes) = icons[1]

                        AppIconCard(
                            variant = primaryVariant,
                            title = stringResource(primaryTitleRes),
                            isSelected = currentAppIcon == primaryVariant.id,
                            onClick = { themeManager.setAppIcon(primaryVariant.id) },
                            modifier = Modifier.weight(1f),
                        )

                        AppIconCard(
                            variant = primaryInvVariant,
                            title = stringResource(primaryInvTitleRes),
                            isSelected = currentAppIcon == primaryInvVariant.id,
                            onClick = { themeManager.setAppIcon(primaryInvVariant.id) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val (secondaryVariant, secondaryTitleRes) = icons[2]
                        val (secondaryInvVariant, secondaryInvTitleRes) = icons[3]

                        AppIconCard(
                            variant = secondaryVariant,
                            title = stringResource(secondaryTitleRes),
                            isSelected = currentAppIcon == secondaryVariant.id,
                            onClick = { themeManager.setAppIcon(secondaryVariant.id) },
                            modifier = Modifier.weight(1f),
                        )

                        AppIconCard(
                            variant = secondaryInvVariant,
                            title = stringResource(secondaryInvTitleRes),
                            isSelected = currentAppIcon == secondaryInvVariant.id,
                            onClick = { themeManager.setAppIcon(secondaryInvVariant.id) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIconCard(
    variant: AppIconVariant,
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue =
            if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        animationSpec = MaterialTheme.zenithMotion.fastEffects(),
        label = "app_icon_card_container",
    )
    val labelColor by animateColorAsState(
        targetValue =
            if (isSelected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        animationSpec = MaterialTheme.zenithMotion.fastEffects(),
        label = "app_icon_card_label",
    )

    Card(
        modifier =
            modifier
                .clip(MaterialTheme.shapes.large)
                .zenithPointerHand()
                .selectable(
                    selected = isSelected,
                    role = Role.RadioButton,
                    onClick = onClick,
                ),
        shape = MaterialTheme.shapes.large,
        colors =
            CardDefaults.cardColors(
                containerColor = containerColor,
            ),
        border =
            if (isSelected) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
            } else {
                null
            },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            ZenithAppLogo(
                variant = variant,
                size = 44.dp,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = if (isSelected) {
                    LocalEmphasizedTypography.current.labelSmall
                } else {
                    MaterialTheme.typography.labelSmall
                },
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
