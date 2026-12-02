@file:JvmName("VideoPlayerHostKt")

package com.pilldev.zenith.feature.player.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.feature.player.model.AspectRatioMode
import com.pilldev.zenith.feature.player.player.DesktopZenithPlayer
import com.pilldev.zenith.feature.player.player.ZenithPlayer
import com.pilldev.zenith.feature.player.player.mpv.MpvInstallGuide
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.theme.ZenithPlayerScrim
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.action_copied
import zenith.core.ui.generated.resources.action_copy
import zenith.core.ui.generated.resources.action_recheck
import zenith.core.ui.generated.resources.mpv_missing_os_format
import zenith.core.ui.generated.resources.mpv_missing_title
import java.awt.Canvas
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.MouseMotionAdapter

@OptIn(ExperimentalComposeUiApi::class)
@Composable
public actual fun VideoPlayerHost(
    player: ZenithPlayer,
    aspectRatioMode: AspectRatioMode,
    modifier: Modifier,
    onUserActivity: (() -> Unit)?,
    onToggleControls: (() -> Unit)?,
    overlay: (@Composable () -> Unit)?,
) {
    val currentOnUserActivity by rememberUpdatedState(onUserActivity)
    val currentOnToggleControls by rememberUpdatedState(onToggleControls)
    val desktopPlayer = player as? DesktopZenithPlayer
    val mpvGuide by (desktopPlayer?.mpvGuide ?: remember { mutableStateOf(null) }).let {
        if (desktopPlayer != null) desktopPlayer.mpvGuide.collectAsState() else remember { mutableStateOf(null) }
    }
    val isBuffering by player.isBuffering.collectAsState()
    val isRenderApiActive by (desktopPlayer?.isRenderApiActive ?: remember { mutableStateOf(false) }).let {
        if (desktopPlayer != null) desktopPlayer.isRenderApiActive.collectAsState() else remember { mutableStateOf(false) }
    }
    val renderedFrame by (desktopPlayer?.renderedFrame ?: remember { mutableStateOf(null) }).let {
        if (desktopPlayer != null) desktopPlayer.renderedFrame.collectAsState() else remember { mutableStateOf(null) }
    }
    var redrawSignal by remember { mutableLongStateOf(0L) }
    var renderInitAttempted by remember(desktopPlayer) { mutableStateOf(false) }
    val density = LocalDensity.current.density

    DisposableEffect(desktopPlayer) {
        desktopPlayer?.attachRenderer {
            redrawSignal++
        }
        renderInitAttempted = true
        onDispose {
            renderInitAttempted = false
            desktopPlayer?.detachRenderer()
        }
    }

    LaunchedEffect(player, aspectRatioMode) {
        player.setAspectRatio(aspectRatioMode)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ZenithPlayerScrim),
        contentAlignment = Alignment.Center,
    ) {
        val guide = mpvGuide
        if (guide != null && !guide.isInstalled) {
            MpvInstallOverlay(
                guide = guide,
                onRefresh = { desktopPlayer?.checkMpvAvailability() },
            )
        } else if (desktopPlayer == null || !renderInitAttempted || isRenderApiActive) {
            // Milestone 21 Phase 1 Tiered Rendering: Pure Composable without heavyweight window embedding
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { currentOnToggleControls?.invoke() },
                        )
                    }.onPointerEvent(PointerEventType.Move) {
                        currentOnUserActivity?.invoke()
                    },
                contentAlignment = Alignment.Center,
            ) {
                val widthPx = (maxWidth.value * density).toInt().coerceAtLeast(32)
                val heightPx = (maxHeight.value * density).toInt().coerceAtLeast(32)

                LaunchedEffect(widthPx, heightPx, redrawSignal) {
                    desktopPlayer?.renderFrame(widthPx, heightPx)
                }

                val frame = renderedFrame
                if (frame != null) {
                    Image(
                        bitmap = frame,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = if (aspectRatioMode == AspectRatioMode.FIT) ContentScale.Fit else ContentScale.Crop,
                    )
                }

                if (isBuffering) {
                    PlayerLoadingIndicator(size = 56.dp)
                }

                overlay?.invoke()
            }
        } else {
            // Tier 3 compatibility fallback for unaccelerated legacy environments
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                var canvasRef by remember { mutableStateOf<Canvas?>(null) }

                SwingPanel(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .focusProperties { canFocus = false },
                    factory = {
                        object : Canvas() {
                            override fun addNotify() {
                                super.addNotify()
                                desktopPlayer.attachCanvas(this)
                            }

                            override fun removeNotify() {
                                desktopPlayer.detachCanvas()
                                super.removeNotify()
                            }

                            override fun paint(g: java.awt.Graphics) {
                                // libmpv renders directly into this Canvas's native surface
                            }

                            override fun update(g: java.awt.Graphics) {
                                // Suppress background clearing to avoid flicker
                            }
                        }.apply {
                            background = java.awt.Color.BLACK
                            isFocusable = false
                            canvasRef = this
                            addMouseListener(object : MouseAdapter() {
                                override fun mouseClicked(e: MouseEvent) {
                                    currentOnToggleControls?.invoke()
                                }
                            })
                            addMouseMotionListener(object : MouseMotionAdapter() {
                                override fun mouseMoved(e: MouseEvent) {
                                    currentOnUserActivity?.invoke()
                                }

                                override fun mouseDragged(e: MouseEvent) {
                                    currentOnUserActivity?.invoke()
                                }
                            })
                        }
                    },
                    update = { canvas ->
                        if (canvasRef != canvas) {
                            canvasRef = canvas
                            if (canvas.isDisplayable) {
                                desktopPlayer.attachCanvas(canvas)
                            }
                        }
                    },
                )

                DisposableEffect(player) {
                    onDispose {
                        desktopPlayer.detachCanvas()
                    }
                }

                if (isBuffering) {
                    PlayerLoadingIndicator(size = 56.dp)
                }

                overlay?.invoke()
            }
        }
    }
}

@Composable
private fun MpvInstallOverlay(
    guide: MpvInstallGuide,
    onRefresh: () -> Unit,
) {
    var copied by remember { mutableStateOf(false) }
    val copyInteractionSource = remember { MutableInteractionSource() }
    val refreshInteractionSource = remember { MutableInteractionSource() }
    val motion = MaterialTheme.zenithMotion

    Card(
        modifier = Modifier
            .padding(24.dp)
            .widthIn(max = 520.dp)
            .fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(48.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.mpv_missing_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = guide.manualInstructions,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.mpv_missing_os_format, guide.osName),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = guide.installCommand,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = {
                            try {
                                val selection = java.awt.datatransfer.StringSelection(guide.installCommand)
                                java.awt.Toolkit
                                    .getDefaultToolkit()
                                    .systemClipboard
                                    .setContents(selection, selection)
                            } catch (_: Throwable) {
                            }
                            copied = true
                        },
                        interactionSource = copyInteractionSource,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .zenithFocusRing(
                                shape = MaterialTheme.shapes.small,
                                interactionSource = copyInteractionSource,
                                focusable = false,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = stringResource(Res.string.action_copy),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        AnimatedContent(
                            targetState = copied,
                            transitionSpec = {
                                fadeIn(motion.fastEffects())
                                    .togetherWith(fadeOut(motion.fastEffects()))
                                    .using(SizeTransform(clip = false))
                            },
                            label = "MpvCopyButtonText",
                        ) { isCopied ->
                            Text(
                                text = stringResource(if (isCopied) Res.string.action_copied else Res.string.action_copy),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onRefresh,
                interactionSource = refreshInteractionSource,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .zenithFocusRing(
                        shape = MaterialTheme.shapes.large,
                        interactionSource = refreshInteractionSource,
                        focusable = false,
                    ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(Res.string.action_recheck))
            }
        }
    }
}
