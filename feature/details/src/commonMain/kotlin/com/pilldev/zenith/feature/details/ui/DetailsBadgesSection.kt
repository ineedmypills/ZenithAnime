package com.pilldev.zenith.feature.details.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.ui.components.ZenithBadge
import com.pilldev.zenith.ui.components.ZenithSelectableItem
import com.pilldev.zenith.ui.components.formatAnimeScore
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.action_cancel
import zenith.core.ui.generated.resources.action_copy
import zenith.core.ui.generated.resources.content_desc_bookmarks
import zenith.core.ui.generated.resources.kind_movie
import zenith.core.ui.generated.resources.kind_music
import zenith.core.ui.generated.resources.kind_ona
import zenith.core.ui.generated.resources.kind_ova
import zenith.core.ui.generated.resources.kind_special
import zenith.core.ui.generated.resources.kind_tv
import zenith.core.ui.generated.resources.link_source_page
import zenith.core.ui.generated.resources.remove_bookmark
import zenith.core.ui.generated.resources.select_status
import zenith.core.ui.generated.resources.share_title
import zenith.core.ui.generated.resources.status_anons
import zenith.core.ui.generated.resources.status_completed
import zenith.core.ui.generated.resources.status_dropped
import zenith.core.ui.generated.resources.status_on_hold
import zenith.core.ui.generated.resources.status_ongoing
import zenith.core.ui.generated.resources.status_planned
import zenith.core.ui.generated.resources.status_released
import zenith.core.ui.generated.resources.status_watching

@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun DetailsBadgesSection(
    anime: Anime,
    isBookmarked: Boolean,
    bookmarkStatus: String?,
    onBookmarkStatusChange: (String?) -> Unit,
    detailPrimary: Color,
    onDetailPrimary: Color,
    detailContainer: Color,
    showShareDialog: Boolean,
    onDismissShareDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showStatusDialog by rememberSaveable { mutableStateOf(false) }
    val isAnons = anime.status?.lowercase() == "anons"
    val motion = MaterialTheme.zenithMotion
    val uriHandler = LocalUriHandler.current

    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val shareUrl = remember(anime.id, anime.mediaRef.externalIds) { resolveAnimeShareUrl(anime) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FlowRow(
            modifier = Modifier.weight(1f, fill = false),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!isAnons) {
                val displayScore = formatAnimeScore(anime.score)
                if (displayScore != null) {
                    ZenithBadge(
                        text = displayScore,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            anime.kind?.let {
                val localizedKind =
                    when (it.lowercase()) {
                        "tv" -> stringResource(Res.string.kind_tv)
                        "movie" -> stringResource(Res.string.kind_movie)
                        "ova" -> stringResource(Res.string.kind_ova)
                        "ona" -> stringResource(Res.string.kind_ona)
                        "special" -> stringResource(Res.string.kind_special)
                        "music" -> stringResource(Res.string.kind_music)
                        else -> it
                    }
                ZenithBadge(
                    text = localizedKind,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            anime.status?.let {
                val localizedStatus =
                    when (it.lowercase()) {
                        "released" -> stringResource(Res.string.status_released)
                        "ongoing" -> stringResource(Res.string.status_ongoing)
                        "anons" -> stringResource(Res.string.status_anons)
                        else -> it
                    }
                ZenithBadge(
                    text = localizedStatus,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }

        val bookmarkContainerColor by animateColorAsState(
            targetValue = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
            animationSpec = motion.fastEffects(),
            label = "BookmarkButtonContainerColor",
        )
        val bookmarkContentColor by animateColorAsState(
            targetValue = if (isBookmarked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = motion.fastEffects(),
            label = "BookmarkButtonContentColor",
        )
        val bookmarkInteraction = remember { MutableInteractionSource() }

        val bookmarkStatusLabel = when (bookmarkStatus?.lowercase()) {
            "planned" -> stringResource(Res.string.status_planned)
            "watching" -> stringResource(Res.string.status_watching)
            "completed" -> stringResource(Res.string.status_completed)
            "on_hold" -> stringResource(Res.string.status_on_hold)
            "dropped" -> stringResource(Res.string.status_dropped)
            else -> stringResource(Res.string.content_desc_bookmarks)
        }

        Surface(
            onClick = { showStatusDialog = true },
            interactionSource = bookmarkInteraction,
            shape = CircleShape,
            color = bookmarkContainerColor,
            contentColor = bookmarkContentColor,
            modifier =
                Modifier
                    .height(32.dp)
                    .zenithPointerHand()
                    .zenithFocusRing(
                        shape = CircleShape,
                        interactionSource = bookmarkInteraction,
                        focusable = false,
                    ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                AnimatedContent(
                    targetState = isBookmarked,
                    transitionSpec = {
                        (
                            scaleIn(motion.defaultSpatial()) + fadeIn(motion.fastEffects())
                        ).togetherWith(
                            scaleOut(motion.defaultSpatial()) + fadeOut(motion.fastEffects()),
                        ).using(SizeTransform(clip = false))
                    },
                    label = "BookmarkIconTransition",
                ) { bookmarked ->
                    Icon(
                        imageVector = if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Text(
                    text = bookmarkStatusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        if (showShareDialog) {
            val copyInteraction = remember { MutableInteractionSource() }
            val openInteraction = remember { MutableInteractionSource() }
            val cancelInteraction = remember { MutableInteractionSource() }
            AlertDialog(
                onDismissRequest = onDismissShareDialog,
                title = {
                    Text(
                        text = stringResource(Res.string.share_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = anime.russian ?: anime.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val copyPayload = shareUrl ?: (anime.russian ?: anime.name)
                        if (shareUrl != null) {
                            Text(
                                text = shareUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(copyPayload))
                                onDismissShareDialog()
                            },
                            interactionSource = copyInteraction,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .zenithPointerHand()
                                    .zenithFocusRing(
                                        shape = CircleShape,
                                        interactionSource = copyInteraction,
                                        focusable = false,
                                    ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(text = stringResource(Res.string.action_copy))
                        }
                    }
                },
                confirmButton = {
                    val externalShareUrl = resolveAnimeShareUrl(anime)
                    if (externalShareUrl != null) {
                        TextButton(
                            onClick = {
                                uriHandler.openUri(externalShareUrl)
                                onDismissShareDialog()
                            },
                            interactionSource = openInteraction,
                            modifier =
                                Modifier
                                    .zenithPointerHand()
                                    .zenithFocusRing(
                                        shape = CircleShape,
                                        interactionSource = openInteraction,
                                        focusable = false,
                                    ),
                        ) {
                            Text(text = stringResource(Res.string.link_source_page))
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = onDismissShareDialog,
                        interactionSource = cancelInteraction,
                        modifier =
                            Modifier
                                .zenithPointerHand()
                                .zenithFocusRing(
                                    shape = CircleShape,
                                    interactionSource = cancelInteraction,
                                    focusable = false,
                                ),
                    ) {
                        Text(text = stringResource(Res.string.action_cancel))
                    }
                },
            )
        }

        if (showStatusDialog) {
            val statusDismissInteraction = remember { MutableInteractionSource() }
            AlertDialog(
                onDismissRequest = { showStatusDialog = false },
                confirmButton = {
                    TextButton(
                        onClick = { showStatusDialog = false },
                        interactionSource = statusDismissInteraction,
                        modifier =
                            Modifier
                                .zenithPointerHand()
                                .zenithFocusRing(
                                    shape = CircleShape,
                                    interactionSource = statusDismissInteraction,
                                    focusable = false,
                                ),
                    ) {
                        Text(text = stringResource(Res.string.action_cancel))
                    }
                },
                title = {
                    Text(
                        text = stringResource(Res.string.select_status),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                },
                text = {
                    Column {
                        val statuses =
                            listOf(
                                "planned" to stringResource(Res.string.status_planned),
                                "watching" to stringResource(Res.string.status_watching),
                                "completed" to stringResource(Res.string.status_completed),
                                "on_hold" to stringResource(Res.string.status_on_hold),
                                "dropped" to stringResource(Res.string.status_dropped),
                            )
                        statuses.forEachIndexed { index, (status, label) ->
                            ZenithSelectableItem(
                                selected = bookmarkStatus == status,
                                onClick = {
                                    onBookmarkStatusChange(status)
                                    showStatusDialog = false
                                },
                                label = label,
                                index = index,
                                count = statuses.size,
                                modifier = Modifier.padding(vertical = 2.dp),
                                primaryColor = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (isBookmarked) {
                            Spacer(modifier = Modifier.height(16.dp))
                            val removeInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    onBookmarkStatusChange(null)
                                    showStatusDialog = false
                                },
                                interactionSource = removeInteraction,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .zenithPointerHand()
                                        .zenithFocusRing(
                                            shape = CircleShape,
                                            interactionSource = removeInteraction,
                                            focusable = false,
                                        ),
                                colors =
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    ),
                            ) {
                                Text(text = stringResource(Res.string.remove_bookmark))
                            }
                        }
                    }
                },
            )
        }
    }
}

internal fun resolveAnimeShareUrl(anime: Anime): String? =
    anime.mediaRef.externalIds.values.firstOrNull { value ->
        value.startsWith("https://") || value.startsWith("http://")
    }
