package com.pilldev.zenith.feature.player.ui

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Rect
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import co.touchlab.kermit.Logger
import com.pilldev.zenith.feature.player.model.AspectRatioMode
import com.pilldev.zenith.feature.player.player.AndroidZenithPlayer
import com.pilldev.zenith.feature.player.player.PlaybackState
import com.pilldev.zenith.feature.player.player.ZenithPlayer
import com.pilldev.zenith.feature.player.player.computeClampedPipAspect

private const val PIP_ACTION_REWIND = "com.pilldev.zenith.pip.REWIND"
private const val PIP_ACTION_PLAY_PAUSE = "com.pilldev.zenith.pip.PLAY_PAUSE"
private const val PIP_ACTION_FORWARD = "com.pilldev.zenith.pip.FORWARD"
private const val PIP_SEEK_STEP_MS = 10_000L

@Composable
public actual fun VideoPlayerHost(
    player: ZenithPlayer,
    aspectRatioMode: AspectRatioMode,
    modifier: Modifier,
    onUserActivity: (() -> Unit)?,
    onToggleControls: (() -> Unit)?,
    overlay: (@Composable () -> Unit)?,
) {
    val androidPlayer = player as? AndroidZenithPlayer
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val videoSize by player.videoSize.collectAsState()
    val isPlaying by player.isPlaying.collectAsState()
    val playbackState by player.playbackState.collectAsState()
    var sourceRect by remember { mutableStateOf<Rect?>(null) }

    // Pause playback when backgrounded outside Picture-in-Picture; MediaSession notification remains resumable
    DisposableEffect(lifecycleOwner, activity, player) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) {
                    val inPip =
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                            activity?.isInPictureInPictureMode == true
                    val changingConfig = activity?.isChangingConfigurations == true
                    if (!inPip && !changingConfig && player.isPlaying.value) {
                        player.pause()
                    }
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Handle PiP RemoteAction broadcasts
    DisposableEffect(context, player) {
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    ctx: Context?,
                    intent: Intent?,
                ) {
                    when (intent?.action) {
                        PIP_ACTION_REWIND -> {
                            val target = (player.currentPosition.value - PIP_SEEK_STEP_MS).coerceAtLeast(0L)
                            player.seekTo(target)
                        }
                        PIP_ACTION_PLAY_PAUSE -> {
                            if (player.isPlaying.value) player.pause() else player.play()
                        }
                        PIP_ACTION_FORWARD -> {
                            val dur = player.duration.value
                            val maxBound = if (dur > 0L) dur else Long.MAX_VALUE
                            val target = (player.currentPosition.value + PIP_SEEK_STEP_MS).coerceIn(0L, maxBound)
                            player.seekTo(target)
                        }
                    }
                }
            }
        val filter =
            IntentFilter().apply {
                addAction(PIP_ACTION_REWIND)
                addAction(PIP_ACTION_PLAY_PAUSE)
                addAction(PIP_ACTION_FORWARD)
            }
        runCatching {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }.onFailure { error ->
            Logger.withTag("AndroidPip").w(error) { "Failed to register PiP action receiver" }
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }.let { }
        }
    }

    // Sync PictureInPictureParams whenever video size, play state, or SurfaceView bounds change
    LaunchedEffect(activity, videoSize, isPlaying, playbackState, sourceRect) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || activity == null) return@LaunchedEffect
        if (!activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return@LaunchedEffect
        runCatching {
            val (num, den) = computeClampedPipAspect(videoSize.first, videoSize.second)
            val builder =
                PictureInPictureParams
                    .Builder()
                    .setAspectRatio(Rational(num, den))
                    .setActions(buildPipActions(context, isPlaying))
            sourceRect?.takeIf { !it.isEmpty }?.let(builder::setSourceRectHint)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setAutoEnterEnabled(isPlaying && playbackState == PlaybackState.READY)
                builder.setSeamlessResizeEnabled(true)
            }
            activity.setPictureInPictureParams(builder.build())
        }.onFailure { error ->
            Logger.withTag("AndroidPip").w(error) { "Failed to update PictureInPictureParams" }
        }
    }

    LaunchedEffect(player, aspectRatioMode) {
        player.setAspectRatio(aspectRatioMode)
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                SurfaceView(ctx).apply {
                    isClickable = false
                    isFocusable = false
                    isFocusableInTouchMode = false
                    holder.setFormat(android.graphics.PixelFormat.RGBX_8888)
                    addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
                        sourceRect = computeGlobalRect(view)
                    }
                    holder.addCallback(
                        object : SurfaceHolder.Callback {
                            override fun surfaceCreated(holder: SurfaceHolder) {
                                androidPlayer?.attachSurface(holder.surface)
                            }

                            override fun surfaceChanged(
                                holder: SurfaceHolder,
                                format: Int,
                                width: Int,
                                height: Int,
                            ) {
                                sourceRect = computeGlobalRect(this@apply)
                            }

                            override fun surfaceDestroyed(holder: SurfaceHolder) {
                                androidPlayer?.detachSurface()
                            }
                        },
                    )
                    if (holder.surface.isValid) {
                        androidPlayer?.attachSurface(holder.surface)
                    }
                }
            },
            update = { _ -> },
            modifier =
                Modifier
                    .fillMaxSize()
                    .focusProperties { canFocus = false },
        )

        overlay?.invoke()
    }
}

private fun computeGlobalRect(view: View): Rect {
    val rect = Rect()
    view.getGlobalVisibleRect(rect)
    return rect
}

@androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
private fun buildPipActions(
    context: Context,
    isPlaying: Boolean,
): List<RemoteAction> {
    fun action(
        iconRes: Int,
        title: String,
        broadcastAction: String,
        requestCode: Int,
    ): RemoteAction {
        val pendingIntent =
            PendingIntent.getBroadcast(
                context,
                requestCode,
                Intent(broadcastAction).setPackage(context.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        return RemoteAction(
            Icon.createWithResource(context, iconRes),
            title,
            title,
            pendingIntent,
        )
    }
    return listOf(
        action(android.R.drawable.ic_media_rew, "Rewind", PIP_ACTION_REWIND, 201),
        action(
            if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
            if (isPlaying) "Pause" else "Play",
            PIP_ACTION_PLAY_PAUSE,
            202,
        ),
        action(android.R.drawable.ic_media_ff, "Forward", PIP_ACTION_FORWARD, 203),
    )
}
