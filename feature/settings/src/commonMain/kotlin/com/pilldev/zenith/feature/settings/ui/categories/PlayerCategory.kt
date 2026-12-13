package com.pilldev.zenith.feature.settings.ui.categories

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.feature.settings.ui.SettingsHeader
import com.pilldev.zenith.feature.settings.ui.sections.PlayerSubtitlesSettingsCard
import com.pilldev.zenith.feature.settings.ui.sections.PlayerVideoProcessingSettings
import com.pilldev.zenith.ui.components.ZenithScaffold
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.NavigationSuiteType
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.rememberNavigationSuiteType
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.playback_mode_desc
import zenith.core.ui.generated.resources.playback_mode_streaming
import zenith.core.ui.generated.resources.playback_mode_title
import zenith.core.ui.generated.resources.playback_mode_torrents
import zenith.core.ui.generated.resources.settings_section_player_title

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun PlayerCategory(
    component: SettingsComponent,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val isNavRail = rememberNavigationSuiteType() == NavigationSuiteType.NavigationRail
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val bottomSpacerHeight by animateDpAsState(
        targetValue = com.pilldev.zenith.ui.layout
            .zenithBottomContentPadding(),
        animationSpec = MaterialTheme.zenithMotion.defaultSpatial(),
        label = "player_bottom_spacer",
    )

    ZenithScaffold(
        modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            SettingsHeader(
                title = stringResource(Res.string.settings_section_player_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = widthSizeClass.horizontalMargin),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Spacer(modifier = Modifier.height(padding.calculateTopPadding() + 8.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.playback_mode_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(Res.string.playback_mode_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val playbackMode by component.playerSettingsManager.playbackMode.collectAsState()
                        val modes = listOf(
                            PlaybackMode.STREAMING to stringResource(Res.string.playback_mode_streaming),
                            PlaybackMode.TORRENTS to stringResource(Res.string.playback_mode_torrents),
                        )
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            modes.forEachIndexed { index, (mode, label) ->
                                SegmentedButton(
                                    selected = playbackMode == mode,
                                    onClick = { component.playerSettingsManager.setPlaybackMode(mode) },
                                    modifier = Modifier.minimumInteractiveComponentSize().zenithPointerHand(),
                                    shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                                ) {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                PlayerVideoProcessingSettings(
                    component = component,
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(animationSpec = MaterialTheme.zenithMotion.defaultSpatial()),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        PlayerSubtitlesSettingsCard(
                            component = component,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(bottomSpacerHeight + padding.calculateBottomPadding()))
            }
        }
    }
}
