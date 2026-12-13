package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.zenithMotion
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_controls_close
import zenith.core.ui.generated.resources.player_settings_sheet_title
import zenith.core.ui.generated.resources.player_tab_audio
import zenith.core.ui.generated.resources.player_tab_shaders
import zenith.core.ui.generated.resources.player_tab_stats
import zenith.core.ui.generated.resources.player_tab_subtitles
import zenith.core.ui.generated.resources.player_tab_torrents
import zenith.core.ui.generated.resources.player_tab_video

public enum class PlayerSettingsTab(
    public val titleRes: StringResource,
    public val icon: ImageVector,
) {
    VIDEO(Res.string.player_tab_video, Icons.Rounded.HighQuality),
    AUDIO(Res.string.player_tab_audio, Icons.Rounded.GraphicEq),
    SUBTITLES(Res.string.player_tab_subtitles, Icons.Rounded.Subtitles),
    SHADERS(Res.string.player_tab_shaders, Icons.Rounded.AutoAwesome),
    STATS(Res.string.player_tab_stats, Icons.Rounded.QueryStats),
    TORRENTS(Res.string.player_tab_torrents, Icons.Rounded.Download),
}

@Composable
public fun PlayerSettingsSheet(
    component: PlayerComponent,
    state: PlayerStore.State,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    initialTab: PlayerSettingsTab = PlayerSettingsTab.VIDEO,
    hazeState: HazeState? = null,
    onOpenStore: (() -> Unit)? = null,
    isPortrait: Boolean = false,
) {
    var selectedTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
    val isTorrentsAvailable = state.playbackMode == PlaybackMode.TORRENTS || state.torrentSources.isNotEmpty()
    val tabs = remember(isTorrentsAvailable) {
        if (isTorrentsAvailable) {
            PlayerSettingsTab.entries
        } else {
            PlayerSettingsTab.entries.filter { it != PlayerSettingsTab.TORRENTS }
        }
    }

    val motion = MaterialTheme.zenithMotion
    val closeInteractionSource = remember { MutableInteractionSource() }
    val tabListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(selectedTab, tabs) {
        val index = tabs.indexOf(selectedTab)
        if (index >= 0) {
            tabListState.animateScrollToItem(index)
        }
    }

    PlayerAdaptiveSheetContainer(
        isPortrait = isPortrait,
        hazeState = hazeState,
        modifier = modifier,
    ) {
        val usesHaze = LocalPlayerSheetUsesHaze.current

        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 20.dp,
                        end = 12.dp,
                        top = if (isPortrait) 4.dp else 16.dp,
                        bottom = 10.dp,
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.player_settings_sheet_title),
                    style = LocalEmphasizedTypography.current.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                val closeDesc = stringResource(Res.string.player_controls_close)
                PlayerTooltipAnchor(tooltipText = closeDesc) {
                    FilledTonalIconButton(
                        onClick = onDismissRequest,
                        interactionSource = closeInteractionSource,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (usesHaze) {
                                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .zenithPointerHand()
                            .zenithFocusRing(
                                shape = CircleShape,
                                interactionSource = closeInteractionSource,
                                focusedScale = 1.10f,
                                focusable = false,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = closeDesc,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Expressive pill tab strip (supports vertical mouse wheel scrolling on Desktop)
            LazyRow(
                state = tabListState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
                    .pointerInput(tabListState) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.type == PointerEventType.Scroll) {
                                    val deltaY = event.changes
                                        .firstOrNull()
                                        ?.scrollDelta
                                        ?.y ?: 0f
                                    if (deltaY != 0f) {
                                        event.changes.forEach { it.consume() }
                                        coroutineScope.launch {
                                            tabListState.scrollBy(deltaY * 56f)
                                        }
                                    }
                                }
                            }
                        }
                    },
            ) {
                items(tabs, key = { it.name }) { tab ->
                    PlayerSettingsTabPill(
                        tab = tab,
                        selected = tab == selectedTab,
                        onClick = { selectedTab = tab },
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
            )

            Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(animationSpec = motion.fastEffects()) togetherWith
                            fadeOut(animationSpec = motion.fastEffects())
                    },
                    label = "PlayerSettingsTabContent",
                ) { activeTab ->
                    when (activeTab) {
                        PlayerSettingsTab.VIDEO -> PlayerVideoSettingsTab(component = component, state = state, onOpenStore = onOpenStore)
                        PlayerSettingsTab.AUDIO -> PlayerAudioSettingsTab(component = component, state = state)
                        PlayerSettingsTab.SUBTITLES -> PlayerSubtitleSettingsTab(component = component, state = state, onOpenStore = onOpenStore)
                        PlayerSettingsTab.SHADERS -> PlayerShaderSettingsTab(component = component, state = state)
                        PlayerSettingsTab.STATS -> PlayerStatsTab(component = component, state = state)
                        PlayerSettingsTab.TORRENTS -> PlayerTorrentSettingsTab(component = component, state = state)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerSettingsTabPill(
    tab: PlayerSettingsTab,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val motion = MaterialTheme.zenithMotion
    val usesHaze = LocalPlayerSheetUsesHaze.current

    val containerColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.secondaryContainer
            usesHaze -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.50f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = motion.fastEffects(),
        label = "SettingsTabPillContainerColor",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = motion.fastEffects(),
        label = "SettingsTabPillContentColor",
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 20.dp else 12.dp,
        animationSpec = motion.fastSpatial(),
        label = "SettingsTabPillCornerRadius",
    )
    val shape = RoundedCornerShape(cornerRadius)
    val border = if (selected) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
    } else if (usesHaze) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
    } else {
        null
    }

    Surface(
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = Modifier
            .clip(shape)
            .zenithPointerHand()
            .zenithFocusRing(shape = shape, focusable = false)
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = tab.icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(tab.titleRes),
                style = if (selected) {
                    LocalEmphasizedTypography.current.labelLarge
                } else {
                    MaterialTheme.typography.labelLarge
                },
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
