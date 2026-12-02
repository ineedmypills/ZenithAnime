package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import dev.chrisbanes.haze.HazeState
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
) {
    VIDEO(Res.string.player_tab_video),
    AUDIO(Res.string.player_tab_audio),
    SUBTITLES(Res.string.player_tab_subtitles),
    SHADERS(Res.string.player_tab_shaders),
    STATS(Res.string.player_tab_stats),
    TORRENTS(Res.string.player_tab_torrents),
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

    val closeInteractionSource = remember { MutableInteractionSource() }

    PlayerAdaptiveSheetContainer(
        isPortrait = isPortrait,
        hazeState = hazeState,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.player_settings_sheet_title),
                    style = LocalEmphasizedTypography.current.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                val closeDesc = stringResource(Res.string.player_controls_close)
                PlayerTooltipAnchor(tooltipText = closeDesc) {
                    IconButton(
                        onClick = onDismissRequest,
                        interactionSource = closeInteractionSource,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .zenithPointerHand()
                            .zenithFocusRing(
                                shape = CircleShape,
                                interactionSource = closeInteractionSource,
                                focusedScale = 1.15f,
                                focusable = false,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = closeDesc,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            SecondaryScrollableTabRow(
                selectedTabIndex = tabs.indexOf(selectedTab).coerceAtLeast(0),
                edgePadding = 0.dp,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {},
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    Tab(
                        selected = isSelected,
                        onClick = { selectedTab = tab },
                        modifier = Modifier.zenithPointerHand(),
                        text = {
                            Text(
                                text = stringResource(tab.titleRes),
                                style = if (isSelected) {
                                    LocalEmphasizedTypography.current.titleSmall
                                } else {
                                    MaterialTheme.typography.titleSmall
                                },
                            )
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                when (selectedTab) {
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
