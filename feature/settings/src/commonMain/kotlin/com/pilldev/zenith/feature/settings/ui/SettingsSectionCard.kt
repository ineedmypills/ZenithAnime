package com.pilldev.zenith.feature.settings.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.ExpressiveLeadingAvatar
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.CornerLarge
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.settings_section_about_subtitle
import zenith.core.ui.generated.resources.settings_section_about_title
import zenith.core.ui.generated.resources.settings_section_account_subtitle
import zenith.core.ui.generated.resources.settings_section_account_title
import zenith.core.ui.generated.resources.settings_section_appearance_subtitle
import zenith.core.ui.generated.resources.settings_section_appearance_title
import zenith.core.ui.generated.resources.settings_section_debug_subtitle
import zenith.core.ui.generated.resources.settings_section_debug_title
import zenith.core.ui.generated.resources.settings_section_gestures_subtitle
import zenith.core.ui.generated.resources.settings_section_gestures_title
import zenith.core.ui.generated.resources.settings_section_notifications_subtitle
import zenith.core.ui.generated.resources.settings_section_notifications_title
import zenith.core.ui.generated.resources.settings_section_player_subtitle
import zenith.core.ui.generated.resources.settings_section_player_title
import zenith.core.ui.generated.resources.settings_section_providers_subtitle
import zenith.core.ui.generated.resources.settings_section_providers_title

@Serializable
public enum class SettingsSection(
    public val titleRes: StringResource,
    public val subtitleRes: StringResource,
    public val icon: ImageVector,
) {
    APPEARANCE(
        titleRes = Res.string.settings_section_appearance_title,
        subtitleRes = Res.string.settings_section_appearance_subtitle,
        icon = Icons.Outlined.Palette,
    ),
    PLAYER(
        titleRes = Res.string.settings_section_player_title,
        subtitleRes = Res.string.settings_section_player_subtitle,
        icon = Icons.Outlined.PlayCircle,
    ),
    GESTURES(
        titleRes = Res.string.settings_section_gestures_title,
        subtitleRes = Res.string.settings_section_gestures_subtitle,
        icon = Icons.Outlined.Gesture,
    ),
    NOTIFICATIONS(
        titleRes = Res.string.settings_section_notifications_title,
        subtitleRes = Res.string.settings_section_notifications_subtitle,
        icon = Icons.Outlined.Notifications,
    ),
    PROVIDERS_FILTRATION(
        titleRes = Res.string.settings_section_providers_title,
        subtitleRes = Res.string.settings_section_providers_subtitle,
        icon = Icons.Outlined.Dns,
    ),
    ACCOUNT_STORAGE(
        titleRes = Res.string.settings_section_account_title,
        subtitleRes = Res.string.settings_section_account_subtitle,
        icon = Icons.Outlined.CloudDownload,
    ),
    ABOUT(
        titleRes = Res.string.settings_section_about_title,
        subtitleRes = Res.string.settings_section_about_subtitle,
        icon = Icons.Outlined.Info,
    ),
    DEBUG_DIAGNOSTICS(
        titleRes = Res.string.settings_section_debug_title,
        subtitleRes = Res.string.settings_section_debug_subtitle,
        icon = Icons.Outlined.BugReport,
    ),
}

@Composable
public fun SettingsSectionCard(
    section: SettingsSection,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CornerLarge,
    selected: Boolean = false,
    avatarContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    avatarContentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    compactDrawerStyle: Boolean = false,
) {
    val containerColor =
        when {
            selected -> MaterialTheme.colorScheme.secondaryContainer
            compactDrawerStyle -> Color.Transparent
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        }
    val titleColor =
        if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    val subtitleColor =
        if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    val effectiveShape = if (compactDrawerStyle) RoundedCornerShape(16.dp) else shape
    Surface(
        onClick = onClick,
        shape = effectiveShape,
        color = containerColor,
        modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).zenithPointerHand(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compactDrawerStyle) 14.dp else 16.dp,
                        vertical = if (compactDrawerStyle) 12.dp else 14.dp,
                    ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (compactDrawerStyle) {
                Icon(
                    imageVector = section.icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = stringResource(section.titleRes),
                    style =
                        if (selected) {
                            LocalEmphasizedTypography.current.titleSmall
                        } else {
                            MaterialTheme.typography.titleSmall
                        },
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                ExpressiveLeadingAvatar(
                    imageVector = section.icon,
                    containerColor = avatarContainerColor,
                    contentColor = avatarContentColor,
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(section.titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(section.subtitleRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = subtitleColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
