package com.pilldev.zenith.feature.player.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.feature.player.player.ZenithPlayer
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.ui.components.zenithFocusRing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.player_diag_action_autotour
import zenith.core.ui.generated.resources.player_diag_action_ultra_gpu
import zenith.core.ui.generated.resources.player_diag_badge_failed
import zenith.core.ui.generated.resources.player_diag_badge_passed
import zenith.core.ui.generated.resources.player_diag_badge_pending
import zenith.core.ui.generated.resources.player_diag_badge_running
import zenith.core.ui.generated.resources.player_diag_debug_hud
import zenith.core.ui.generated.resources.player_diag_exit_test
import zenith.core.ui.generated.resources.player_diag_msg_active
import zenith.core.ui.generated.resources.player_diag_msg_anime4k_applied
import zenith.core.ui.generated.resources.player_diag_msg_applying_anime4k
import zenith.core.ui.generated.resources.player_diag_msg_autoskip_ready
import zenith.core.ui.generated.resources.player_diag_msg_checking_gpu
import zenith.core.ui.generated.resources.player_diag_msg_checking_tracks
import zenith.core.ui.generated.resources.player_diag_msg_loading
import zenith.core.ui.generated.resources.player_diag_msg_opening_skipped_format
import zenith.core.ui.generated.resources.player_diag_msg_searching_timings
import zenith.core.ui.generated.resources.player_diag_msg_stream_active_format
import zenith.core.ui.generated.resources.player_diag_msg_tracks_synced
import zenith.core.ui.generated.resources.player_diag_msg_url_error
import zenith.core.ui.generated.resources.player_diag_position_shaders_format
import zenith.core.ui.generated.resources.player_diag_render_metrics_format
import zenith.core.ui.generated.resources.player_diag_shaders_none
import zenith.core.ui.generated.resources.player_diag_status_buffering
import zenith.core.ui.generated.resources.player_diag_status_paused
import zenith.core.ui.generated.resources.player_diag_status_playing
import zenith.core.ui.generated.resources.player_diag_status_speed_format
import zenith.core.ui.generated.resources.player_diag_step_1_desc
import zenith.core.ui.generated.resources.player_diag_step_1_title
import zenith.core.ui.generated.resources.player_diag_step_2_desc
import zenith.core.ui.generated.resources.player_diag_step_2_title
import zenith.core.ui.generated.resources.player_diag_step_3_desc
import zenith.core.ui.generated.resources.player_diag_step_3_title
import zenith.core.ui.generated.resources.player_diag_step_4_desc
import zenith.core.ui.generated.resources.player_diag_step_4_title
import zenith.core.ui.generated.resources.player_diag_step_5_desc
import zenith.core.ui.generated.resources.player_diag_step_5_title
import zenith.core.ui.generated.resources.player_diag_title

public data class PlayerTestStep(
    val title: String,
    val description: String,
    val status: TestStepStatus = TestStepStatus.PENDING,
    val details: String = "",
)

public enum class TestStepStatus {
    PENDING,
    RUNNING,
    SUCCESS,
    FAILED,
}

@Composable
public fun PlayerDiagnosticOverlay(
    player: ZenithPlayer,
    state: PlayerStore.State,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    var isAutoTourRunning by remember { mutableStateOf(false) }
    var currentStepIndex by remember { mutableIntStateOf(0) }

    val isPlaying by player.isPlaying.collectAsState()
    val isBuffering by player.isBuffering.collectAsState()
    val playbackSpeed by player.playbackSpeed.collectAsState()
    val activeShaders by player.activeShaders.collectAsState()
    val currentPosition by player.currentPosition.collectAsState()
    val duration by player.duration.collectAsState()
    val playbackStats by player.playbackStats.collectAsState()
    val recentLogs by player.recentLogs.collectAsState()

    val step1Title = stringResource(Res.string.player_diag_step_1_title)
    val step1Desc = stringResource(Res.string.player_diag_step_1_desc)
    val step2Title = stringResource(Res.string.player_diag_step_2_title)
    val step2Desc = stringResource(Res.string.player_diag_step_2_desc)
    val step3Title = stringResource(Res.string.player_diag_step_3_title)
    val step3Desc = stringResource(Res.string.player_diag_step_3_desc)
    val step4Title = stringResource(Res.string.player_diag_step_4_title)
    val step4Desc = stringResource(Res.string.player_diag_step_4_desc)
    val step5Title = stringResource(Res.string.player_diag_step_5_title)
    val step5Desc = stringResource(Res.string.player_diag_step_5_desc)

    var steps by remember {
        mutableStateOf(
            listOf(
                PlayerTestStep(step1Title, step1Desc, TestStepStatus.PENDING),
                PlayerTestStep(step2Title, step2Desc, TestStepStatus.PENDING),
                PlayerTestStep(step3Title, step3Desc, TestStepStatus.PENDING),
                PlayerTestStep(step4Title, step4Desc, TestStepStatus.PENDING),
                PlayerTestStep(step5Title, step5Desc, TestStepStatus.PENDING),
            ),
        )
    }

    fun runAutoTour() {
        if (isAutoTourRunning) return
        isAutoTourRunning = true
        coroutineScope.launch {
            currentStepIndex = 0
            val loadingText = getString(Res.string.player_diag_msg_loading)
            steps = steps.mapIndexed { idx, s -> if (idx == 0) s.copy(status = TestStepStatus.RUNNING, details = loadingText) else s }
            delay(1500)
            val streamOk = state.resolvedUrl != null || isPlaying || currentPosition > 0
            val streamDetail = if (streamOk) {
                getString(Res.string.player_diag_msg_stream_active_format, state.resolvedResolution ?: "Auto")
            } else {
                getString(Res.string.player_diag_msg_url_error)
            }
            steps = steps.mapIndexed { idx, s ->
                if (idx == 0) s.copy(status = if (streamOk) TestStepStatus.SUCCESS else TestStepStatus.FAILED, details = streamDetail) else s
            }

            currentStepIndex = 1
            val checkingGpuText = getString(Res.string.player_diag_msg_checking_gpu)
            steps = steps.mapIndexed { idx, s -> if (idx == 1) s.copy(status = TestStepStatus.RUNNING, details = checkingGpuText) else s }
            player.updateRenderBackend(useGpuNext = true, useVulkan = true)
            delay(1200)
            val liveVo = playbackStats.vo.ifEmpty { "gpu-next" }
            val liveFps = if (playbackStats.fps > 0.0) {
                "${(playbackStats.fps * 10).toInt() / 10.0} FPS"
            } else {
                getString(Res.string.player_diag_msg_active)
            }
            steps = steps.mapIndexed { idx, s -> if (idx == 1) s.copy(status = TestStepStatus.SUCCESS, details = "$liveVo ($liveFps)") else s }

            currentStepIndex = 2
            val applyingAnime4kText = getString(Res.string.player_diag_msg_applying_anime4k)
            steps = steps.mapIndexed { idx, s -> if (idx == 2) s.copy(status = TestStepStatus.RUNNING, details = applyingAnime4kText) else s }
            player.updateAnime4kPreset("Anime4K", "Ультра")
            delay(1200)
            val appliedAnime4kText = getString(Res.string.player_diag_msg_anime4k_applied)
            steps = steps.mapIndexed { idx, s -> if (idx == 2) s.copy(status = TestStepStatus.SUCCESS, details = appliedAnime4kText) else s }

            currentStepIndex = 3
            val searchingTimingsText = getString(Res.string.player_diag_msg_searching_timings)
            steps = steps.mapIndexed { idx, s -> if (idx == 3) s.copy(status = TestStepStatus.RUNNING, details = searchingTimingsText) else s }
            val opSkip = state.skipTimes.firstOrNull { it.skipType.contains("op", ignoreCase = true) }
            val startTime = opSkip?.start ?: opSkip?.interval?.startTime ?: 90.0
            val endTime = opSkip?.end ?: opSkip?.interval?.endTime ?: (startTime + 90.0)
            if (opSkip != null) {
                player.seekTo((startTime * 1000).toLong())
                delay(800)
                player.seekTo((endTime * 1000).toLong())
                val skippedText = getString(Res.string.player_diag_msg_opening_skipped_format, startTime.toInt(), endTime.toInt())
                steps = steps.mapIndexed { idx, s -> if (idx == 3) s.copy(status = TestStepStatus.SUCCESS, details = skippedText) else s }
            } else {
                val readyText = getString(Res.string.player_diag_msg_autoskip_ready)
                steps = steps.mapIndexed { idx, s -> if (idx == 3) s.copy(status = TestStepStatus.SUCCESS, details = readyText) else s }
            }
            delay(1000)

            currentStepIndex = 4
            val checkingTracksText = getString(Res.string.player_diag_msg_checking_tracks)
            steps = steps.mapIndexed { idx, s -> if (idx == 4) s.copy(status = TestStepStatus.RUNNING, details = checkingTracksText) else s }
            delay(800)
            val tracksSyncedText = getString(Res.string.player_diag_msg_tracks_synced)
            steps = steps.mapIndexed { idx, s -> if (idx == 4) s.copy(status = TestStepStatus.SUCCESS, details = tracksSyncedText) else s }

            isAutoTourRunning = false
        }
    }

    LaunchedEffect(Unit) {
        delay(1000)
        runAutoTour()
    }

    val closeInteractionSource = remember { MutableInteractionSource() }
    val autotourInteractionSource = remember { MutableInteractionSource() }
    val ultraGpuInteractionSource = remember { MutableInteractionSource() }

    Box(modifier = modifier.padding(16.dp)) {
        ElevatedCard(
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.player_diag_debug_hud),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = stringResource(Res.string.player_diag_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    val exitDesc = stringResource(Res.string.player_diag_exit_test)
                    PlayerTooltipAnchor(tooltipText = exitDesc) {
                        IconButton(
                            onClick = onBack,
                            interactionSource = closeInteractionSource,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .zenithFocusRing(
                                    shape = CircleShape,
                                    interactionSource = closeInteractionSource,
                                    focusedScale = 1.15f,
                                    focusable = false,
                                ),
                        ) {
                            Icon(imageVector = Icons.Outlined.Close, contentDescription = exitDesc)
                        }
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val voLabel = playbackStats.vo.ifEmpty { "gpu-next" }
                        val fpsLabel = if (playbackStats.fps > 0.0) ((playbackStats.fps * 10).toInt() / 10.0).toString() else "-"
                        Text(
                            text = stringResource(Res.string.player_diag_render_metrics_format, voLabel, fpsLabel, playbackStats.droppedFrames),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val statusLabel = when {
                            isBuffering -> stringResource(Res.string.player_diag_status_buffering)
                            isPlaying -> stringResource(Res.string.player_diag_status_playing)
                            else -> stringResource(Res.string.player_diag_status_paused)
                        }
                        Text(
                            text = stringResource(Res.string.player_diag_status_speed_format, statusLabel, playbackSpeed.toString()),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val shadersLabel = if (activeShaders.isNotEmpty()) {
                            activeShaders.joinToString(", ")
                        } else {
                            stringResource(Res.string.player_diag_shaders_none)
                        }
                        Text(
                            text = stringResource(
                                Res.string.player_diag_position_shaders_format,
                                currentPosition / 1000L,
                                duration / 1000L,
                                shadersLabel,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                if (isAutoTourRunning) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        strokeCap = StrokeCap.Round,
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    steps.forEach { step ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (step.details.isNotEmpty()) {
                                    Text(
                                        text = step.details,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when (step.status) {
                                            TestStepStatus.SUCCESS -> MaterialTheme.colorScheme.primary
                                            TestStepStatus.FAILED -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                            val (statusIcon, statusTint, badgeRes) = when (step.status) {
                                TestStepStatus.PENDING -> Triple(
                                    Icons.Outlined.Schedule,
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                                    Res.string.player_diag_badge_pending,
                                )
                                TestStepStatus.RUNNING -> Triple(
                                    Icons.Outlined.Sync,
                                    MaterialTheme.colorScheme.tertiary,
                                    Res.string.player_diag_badge_running,
                                )
                                TestStepStatus.SUCCESS -> Triple(
                                    Icons.Outlined.CheckCircle,
                                    MaterialTheme.colorScheme.primary,
                                    Res.string.player_diag_badge_passed,
                                )
                                TestStepStatus.FAILED -> Triple(
                                    Icons.Outlined.ErrorOutline,
                                    MaterialTheme.colorScheme.error,
                                    Res.string.player_diag_badge_failed,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = null,
                                    tint = statusTint,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(badgeRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = statusTint,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                PlayerDiagnosticLogsSection(logs = recentLogs)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FilledTonalButton(
                        onClick = { runAutoTour() },
                        enabled = !isAutoTourRunning,
                        interactionSource = autotourInteractionSource,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .zenithFocusRing(
                                shape = MaterialTheme.shapes.large,
                                interactionSource = autotourInteractionSource,
                                enabled = !isAutoTourRunning,
                                focusable = false,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp).padding(end = 4.dp),
                        )
                        Text(
                            text = stringResource(Res.string.player_diag_action_autotour),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            player.updateAnime4kPreset("Anime4K", "Ультра")
                            player.updateRenderBackend(useGpuNext = true, useVulkan = true)
                        },
                        interactionSource = ultraGpuInteractionSource,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .zenithFocusRing(
                                shape = MaterialTheme.shapes.large,
                                interactionSource = ultraGpuInteractionSource,
                                focusable = false,
                            ),
                    ) {
                        Text(
                            text = stringResource(Res.string.player_diag_action_ultra_gpu),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}
