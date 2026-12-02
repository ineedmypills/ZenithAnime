package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.feature.player.model.AspectRatioMode
import com.pilldev.zenith.ui.components.ZenithRollingDigits
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalWindowSizeClass
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.ZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.isCompactHeight
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_controls_back
import zenith.core.ui.generated.resources.player_controls_format
import zenith.core.ui.generated.resources.player_controls_lock
import zenith.core.ui.generated.resources.player_controls_pip
import zenith.core.ui.generated.resources.player_controls_settings
import zenith.core.ui.generated.resources.player_episode_format
import zenith.core.ui.generated.resources.player_speed_title
import zenith.core.ui.generated.resources.player_tab_audio

@Composable
public fun PlayerControlsTopBar(
    title: String,
    episodeNumber: Int,
    aspectRatioMode: AspectRatioMode,
    onBack: () -> Unit,
    onOpenEpisodes: () -> Unit,
    onToggleAspectRatio: () -> Unit,
    onToggleLock: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    playbackSpeed: Float = 1.0f,
    onOpenSpeed: () -> Unit = {},
    onOpenAudio: () -> Unit = {},
    isPipSupported: Boolean = false,
    onEnterPip: () -> Unit = {},
) {
    val motion = MaterialTheme.zenithMotion
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val isCompactHeight = LocalWindowSizeClass.current.isCompactHeight
    val isCompact = widthSizeClass == ZenithWidthSizeClass.Compact && !isCompactHeight

    val isCustomSpeed = kotlin.math.abs(playbackSpeed - 1.0f) >= 0.02f
    val speedContainerColor by animateColorAsState(
        targetValue = if (isCustomSpeed) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.50f)
        },
        animationSpec = motion.fastEffects(),
        label = "SpeedContainerColor",
    )
    val speedContentColor by animateColorAsState(
        targetValue = if (isCustomSpeed) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        animationSpec = motion.fastEffects(),
        label = "SpeedContentColor",
    )

    val isZoomMode = aspectRatioMode == AspectRatioMode.ZOOM
    val aspectContainerColor by animateColorAsState(
        targetValue = if (isZoomMode) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.50f)
        },
        animationSpec = motion.fastEffects(),
        label = "AspectContainerColor",
    )
    val aspectContentColor by animateColorAsState(
        targetValue = if (isZoomMode) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
        animationSpec = motion.fastEffects(),
        label = "AspectContentColor",
    )

    val defaultContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.50f)
    val defaultContentColor = MaterialTheme.colorScheme.onSurface
    val episodesInteractionSource = remember { MutableInteractionSource() }
    val hudRequesters = LocalPlayerHudFocusRequesters.current

    val backLabel = stringResource(Res.string.player_controls_back)
    val speedLabel = stringResource(Res.string.player_speed_title)
    val aspectLabel = stringResource(Res.string.player_controls_format, aspectRatioMode.name)
    val lockLabel = stringResource(Res.string.player_controls_lock)
    val audioLabel = stringResource(Res.string.player_tab_audio)
    val pipLabel = stringResource(Res.string.player_controls_pip)
    val settingsLabel = stringResource(Res.string.player_controls_settings)
    val episodeText = stringResource(Res.string.player_episode_format, episodeNumber)

    @Composable
    fun EpisodeBadge() {
        AssistChip(
            onClick = onOpenEpisodes,
            interactionSource = episodesInteractionSource,
            shape = CircleShape,
            modifier = Modifier
                .wrapContentWidth()
                .zenithPointerHand()
                .let { base ->
                    if (hudRequesters != null) {
                        base
                            .focusRequester(hudRequesters.episodes)
                            .focusProperties {
                                up = FocusRequester.Cancel
                                down = hudRequesters.playPause
                                left = hudRequesters.back
                                right = hudRequesters.speed
                            }
                    } else {
                        base
                    }
                }.zenithFocusRing(
                    shape = CircleShape,
                    interactionSource = episodesInteractionSource,
                    focusedScale = 1.05f,
                    focusable = false,
                ),
            label = {
                ZenithRollingDigits(
                    text = episodeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f),
                labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            border = null,
        )
    }

    @Composable
    fun ActionButtonsRow(rowModifier: Modifier = Modifier) {
        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TopBarMorphingIconButton(
                icon = Icons.Default.Speed,
                contentDescription = speedLabel,
                containerColor = speedContainerColor,
                contentColor = speedContentColor,
                onClick = onOpenSpeed,
                buttonFocusRequester = hudRequesters?.speed,
                leftFocusRequester = hudRequesters?.episodes,
                rightFocusRequester = hudRequesters?.aspect,
                downFocusRequester = hudRequesters?.playPause,
            )
            TopBarMorphingIconButton(
                icon = Icons.Default.AspectRatio,
                contentDescription = aspectLabel,
                containerColor = aspectContainerColor,
                contentColor = aspectContentColor,
                onClick = onToggleAspectRatio,
                buttonFocusRequester = hudRequesters?.aspect,
                leftFocusRequester = hudRequesters?.speed,
                rightFocusRequester = hudRequesters?.lock,
                downFocusRequester = hudRequesters?.playPause,
            )
            TopBarMorphingIconButton(
                icon = Icons.Default.LockOpen,
                contentDescription = lockLabel,
                containerColor = defaultContainerColor,
                contentColor = defaultContentColor,
                onClick = onToggleLock,
                buttonFocusRequester = hudRequesters?.lock,
                leftFocusRequester = hudRequesters?.aspect,
                rightFocusRequester = hudRequesters?.audio,
                downFocusRequester = hudRequesters?.playPause,
            )
            TopBarMorphingIconButton(
                icon = Icons.Default.GraphicEq,
                contentDescription = audioLabel,
                containerColor = defaultContainerColor,
                contentColor = defaultContentColor,
                onClick = onOpenAudio,
                buttonFocusRequester = hudRequesters?.audio,
                leftFocusRequester = hudRequesters?.lock,
                rightFocusRequester = hudRequesters?.settings,
                downFocusRequester = hudRequesters?.playPause,
            )
            if (isPipSupported) {
                TopBarMorphingIconButton(
                    icon = Icons.Default.PictureInPictureAlt,
                    contentDescription = pipLabel,
                    containerColor = defaultContainerColor,
                    contentColor = defaultContentColor,
                    onClick = onEnterPip,
                    downFocusRequester = hudRequesters?.playPause,
                )
            }
            TopBarMorphingIconButton(
                icon = Icons.Default.Settings,
                contentDescription = settingsLabel,
                containerColor = defaultContainerColor,
                contentColor = defaultContentColor,
                onClick = onOpenSettings,
                buttonFocusRequester = hudRequesters?.settings,
                leftFocusRequester = hudRequesters?.audio,
                rightFocusRequester = FocusRequester.Cancel,
                downFocusRequester = hudRequesters?.playPause,
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.85f),
                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.50f),
                        Color.Transparent,
                    ),
                ),
            ).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (isCompact) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TopBarMorphingIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = backLabel,
                        containerColor = defaultContainerColor,
                        contentColor = defaultContentColor,
                        onClick = onBack,
                        buttonFocusRequester = hudRequesters?.back,
                        leftFocusRequester = FocusRequester.Cancel,
                        rightFocusRequester = hudRequesters?.episodes,
                        downFocusRequester = hudRequesters?.playPause,
                    )
                    Text(
                        text = title,
                        style = LocalEmphasizedTypography.current.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    EpisodeBadge()
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ActionButtonsRow()
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                ) {
                    TopBarMorphingIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = backLabel,
                        containerColor = defaultContainerColor,
                        contentColor = defaultContentColor,
                        onClick = onBack,
                        buttonFocusRequester = hudRequesters?.back,
                        leftFocusRequester = FocusRequester.Cancel,
                        rightFocusRequester = hudRequesters?.episodes,
                        downFocusRequester = hudRequesters?.playPause,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = LocalEmphasizedTypography.current.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        EpisodeBadge()
                    }
                }
                ActionButtonsRow()
            }
        }
    }
}

@Composable
private fun TopBarMorphingIconButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    buttonFocusRequester: FocusRequester? = null,
    leftFocusRequester: FocusRequester? = null,
    rightFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
) {
    val motion = MaterialTheme.zenithMotion
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 12.dp else 20.dp,
        animationSpec = motion.fastSpatial<Dp>(),
        label = "TopBarIconCornerRadius",
    )
    val shape = RoundedCornerShape(cornerRadius)

    PlayerHudTooltip(tooltipText = contentDescription) {
        IconButton(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .zenithPointerHand()
                .let { base ->
                    if (buttonFocusRequester != null) base.focusRequester(buttonFocusRequester) else base
                }.focusProperties {
                    up = FocusRequester.Cancel
                    if (leftFocusRequester != null) left = leftFocusRequester
                    if (rightFocusRequester != null) right = rightFocusRequester
                    if (downFocusRequester != null) down = downFocusRequester
                }.zenithFocusRing(
                    shape = shape,
                    interactionSource = interactionSource,
                    focusedScale = 1.15f,
                    focusable = false,
                ).clip(shape),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = containerColor,
                contentColor = contentColor,
            ),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
            )
        }
    }
}
