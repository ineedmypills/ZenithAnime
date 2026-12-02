package com.pilldev.zenith.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.pilldev.zenith.domain.model.AppBuildInfo
import com.pilldev.zenith.ui.layout.LocalWindowSizeClass
import com.pilldev.zenith.ui.layout.isAtLeastMediumWidth
import com.pilldev.zenith.ui.theme.CornerExtraLargeTop
import com.pilldev.zenith.ui.theme.CornerFull
import com.pilldev.zenith.ui.theme.CornerLarge
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.SegmentedListGap
import com.pilldev.zenith.ui.theme.segmentedItemShape
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.about_subtitle
import zenith.core.ui.generated.resources.about_support_title
import zenith.core.ui.generated.resources.action_later
import zenith.core.ui.generated.resources.action_never
import zenith.core.ui.generated.resources.feedback_boosty_desc
import zenith.core.ui.generated.resources.feedback_boosty_title
import zenith.core.ui.generated.resources.feedback_cloudtips_desc
import zenith.core.ui.generated.resources.feedback_cloudtips_title
import zenith.core.ui.generated.resources.feedback_github_desc
import zenith.core.ui.generated.resources.feedback_github_title
import zenith.core.ui.generated.resources.feedback_telegram_desc
import zenith.core.ui.generated.resources.feedback_telegram_title
import zenith.core.ui.generated.resources.ic_logo_boosty
import zenith.core.ui.generated.resources.ic_logo_cloudtips
import zenith.core.ui.generated.resources.ic_logo_github
import zenith.core.ui.generated.resources.ic_logo_telegram

private const val BOOSTY_URL = "https://boosty.to/zenithanime"
private const val CLOUDTIPS_URL = "https://pay.cloudtips.ru/p/4816bd22"
private const val TELEGRAM_URL = "https://t.me/zenith_anime"
private const val GITHUB_URL = AppBuildInfo.GITHUB_ISSUES_URL

private val FeedbackCardOuterPadding = 16.dp
private val FeedbackLogoInnerShape: Shape = CornerFull

/**
 * Adaptive Material 3 feedback & support surface: [ModalBottomSheet] on Compact widths and
 * centered [Dialog] on Medium+/Desktop widths.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun FeedbackAboutBottomSheet(
    onDismissRequest: () -> Unit,
    onPostpone: () -> Unit,
    onNeverShowAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowSizeClass = LocalWindowSizeClass.current

    if (windowSizeClass.isAtLeastMediumWidth) {
        Dialog(onDismissRequest = onDismissRequest) {
            Surface(
                modifier = modifier.fillMaxWidth().widthIn(max = 560.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 6.dp,
            ) {
                FeedbackAboutContent(
                    onDismissRequest = onDismissRequest,
                    onPostpone = onPostpone,
                    onNeverShowAgain = onNeverShowAgain,
                    cardContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                )
            }
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = CornerExtraLargeTop,
            modifier = modifier,
        ) {
            FeedbackAboutContent(
                onDismissRequest = onDismissRequest,
                onPostpone = onPostpone,
                onNeverShowAgain = onNeverShowAgain,
                cardContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .align(Alignment.CenterHorizontally)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 16.dp),
            )
        }
    }
}

@Composable
private fun FeedbackAboutContent(
    onDismissRequest: () -> Unit,
    onPostpone: () -> Unit,
    onNeverShowAgain: () -> Unit,
    cardContainerColor: Color,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current

    Column(modifier = modifier) {
        Text(
            text = stringResource(Res.string.about_support_title),
            style = LocalEmphasizedTypography.current.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(Res.string.about_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListGap)) {
            FeedbackActionCard(
                logo = { BoostyLogo() },
                title = stringResource(Res.string.feedback_boosty_title),
                subtitle = stringResource(Res.string.feedback_boosty_desc),
                onClick = { uriHandler.openUri(BOOSTY_URL) },
                containerColor = cardContainerColor,
                shape = segmentedItemShape(0, 4),
            )

            FeedbackActionCard(
                logo = { CloudTipsLogo() },
                title = stringResource(Res.string.feedback_cloudtips_title),
                subtitle = stringResource(Res.string.feedback_cloudtips_desc),
                onClick = { uriHandler.openUri(CLOUDTIPS_URL) },
                containerColor = cardContainerColor,
                shape = segmentedItemShape(1, 4),
            )

            FeedbackActionCard(
                logo = { TelegramLogo() },
                title = stringResource(Res.string.feedback_telegram_title),
                subtitle = stringResource(Res.string.feedback_telegram_desc),
                onClick = { uriHandler.openUri(TELEGRAM_URL) },
                containerColor = cardContainerColor,
                shape = segmentedItemShape(2, 4),
            )

            FeedbackActionCard(
                logo = { GitHubLogo() },
                title = stringResource(Res.string.feedback_github_title),
                subtitle = stringResource(Res.string.feedback_github_desc),
                onClick = { uriHandler.openUri(GITHUB_URL) },
                containerColor = cardContainerColor,
                shape = segmentedItemShape(3, 4),
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = {
                    onPostpone()
                    onDismissRequest()
                },
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                shape = CircleShape,
            ) {
                Text(
                    text = stringResource(Res.string.action_later),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FilledTonalButton(
                onClick = {
                    onNeverShowAgain()
                    onDismissRequest()
                },
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                shape = CircleShape,
            ) {
                Text(
                    text = stringResource(Res.string.action_never),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
public fun FeedbackActionCard(
    logo: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    brandColor: Color? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape: Shape = CornerLarge,
    trailingIcon: ImageVector? = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        color = containerColor,
        shape = shape,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = FeedbackCardOuterPadding, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            logo()

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(12.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
public fun BoostyLogo(
    modifier: Modifier = Modifier,
    shape: Shape = FeedbackLogoInnerShape,
) {
    ExpressiveLeadingAvatar(
        painter = painterResource(Res.drawable.ic_logo_boosty),
        contentDescription = "Boosty",
        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = modifier,
    )
}

@Composable
public fun CloudTipsLogo(
    modifier: Modifier = Modifier,
    shape: Shape = FeedbackLogoInnerShape,
) {
    ExpressiveLeadingAvatar(
        painter = painterResource(Res.drawable.ic_logo_cloudtips),
        contentDescription = "CloudTips",
        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = modifier,
    )
}

@Composable
public fun TelegramLogo(
    modifier: Modifier = Modifier,
    shape: Shape = FeedbackLogoInnerShape,
) {
    ExpressiveLeadingAvatar(
        painter = painterResource(Res.drawable.ic_logo_telegram),
        contentDescription = "Telegram",
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier,
    )
}

@Composable
public fun GitHubLogo(
    modifier: Modifier = Modifier,
    shape: Shape = FeedbackLogoInnerShape,
) {
    ExpressiveLeadingAvatar(
        painter = painterResource(Res.drawable.ic_logo_github),
        contentDescription = "GitHub",
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier,
    )
}
