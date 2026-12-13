package com.pilldev.zenith.feature.player.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.os.Build
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import co.touchlab.kermit.Logger
import coil3.SingletonImageLoader
import coil3.asDrawable
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.feature.player.session.AndroidMediaSessionMapper
import com.pilldev.zenith.feature.player.session.MediaSessionCommand
import com.pilldev.zenith.feature.player.session.MediaSessionMetadata
import com.pilldev.zenith.feature.player.session.MediaSessionPlaybackState
import com.pilldev.zenith.feature.player.session.PlatformMediaSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import android.media.session.PlaybackState as AndroidPlaybackState

/** Android platform [MediaSession] + `MediaStyle` notification + AudioFocus integration. */
public class AndroidPlatformMediaSession(
    private val context: Context,
    private val appDispatchers: AppDispatchers,
) : PlatformMediaSession {
    private val logger = Logger.withTag("AndroidMediaSession")
    private var scope: CoroutineScope? = null
    private var session: MediaSession? = null
    private var interruptionController: AndroidAudioInterruptionController? = null
    private var onCommand: ((MediaSessionCommand) -> Unit)? = null
    private var currentMetadata: MediaSessionMetadata? = null
    private var currentArtwork: Bitmap? = null
    private var artworkJob: Job? = null
    private var latestState: MediaSessionPlaybackState? = null
    private var actionReceiverRegistered = false

    private val actionReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                ctx: Context?,
                intent: Intent?,
            ) {
                when (intent?.action) {
                    ACTION_PLAY_PAUSE -> onCommand?.invoke(MediaSessionCommand.TogglePlayPause)
                    ACTION_PREVIOUS -> onCommand?.invoke(MediaSessionCommand.PreviousEpisode)
                    ACTION_NEXT -> onCommand?.invoke(MediaSessionCommand.NextEpisode)
                    ACTION_STOP -> onCommand?.invoke(MediaSessionCommand.Stop)
                }
            }
        }

    override fun activate(onCommand: (MediaSessionCommand) -> Unit) {
        if (session != null) {
            this.onCommand = onCommand
            return
        }
        this.onCommand = onCommand
        scope = CoroutineScope(SupervisorJob() + appDispatchers.main)
        ZenithMediaPlaybackService.ensureChannel(
            context = context,
            name = "Playback",
            description = "Playback controls and active media session",
        )
        registerActionReceiver()
        session =
            MediaSession(context, "ZenithMediaSession").apply {
                setCallback(createCallback())
                isActive = true
            }
        interruptionController =
            AndroidAudioInterruptionController(
                context = context,
                isPlayingProvider = { latestState?.isPlaying == true },
                onPause = { onCommand(MediaSessionCommand.Pause) },
                onResume = { onCommand(MediaSessionCommand.Play) },
                onDuckChanged = {},
            )
    }

    override fun updateMetadata(metadata: MediaSessionMetadata?) {
        currentMetadata = metadata
        if (metadata == null) {
            currentArtwork = null
            session?.setMetadata(null)
            return
        }
        publishMetadata(metadata, currentArtwork)
        val url = metadata.posterUrl?.takeIf { it.isNotBlank() } ?: return
        artworkJob?.cancel()
        artworkJob =
            scope?.launch {
                val bitmap = loadArtworkBitmap(url)
                if (currentMetadata?.posterUrl == url && bitmap != null) {
                    currentArtwork = bitmap
                    publishMetadata(metadata, bitmap)
                    latestState?.let(::publishNotification)
                }
            }
    }

    override fun updatePlaybackState(state: MediaSessionPlaybackState) {
        latestState = state
        if (state.isPlaying) {
            interruptionController?.requestFocusAndRegisterNoisy()
        }
        val androidState =
            AndroidPlaybackState
                .Builder()
                .setActions(AndroidMediaSessionMapper.toSupportedActions(state))
                .setState(
                    AndroidMediaSessionMapper.toAndroidStateCode(state),
                    state.positionMs,
                    state.speed,
                ).build()
        session?.setPlaybackState(androidState)
        publishNotification(state)
    }

    override fun deactivate() {
        artworkJob?.cancel()
        artworkJob = null
        scope?.cancel()
        scope = null
        interruptionController?.abandonFocusAndUnregister()
        interruptionController = null
        unregisterActionReceiver()
        runCatching {
            session?.isActive = false
            session?.release()
        }.let { }
        session = null
        onCommand = null
        currentMetadata = null
        currentArtwork = null
        latestState = null
        ZenithMediaPlaybackService.stop(context)
    }

    private fun createCallback(): MediaSession.Callback =
        object : MediaSession.Callback() {
            override fun onPlay() {
                onCommand?.invoke(MediaSessionCommand.Play)
            }

            override fun onPause() {
                onCommand?.invoke(MediaSessionCommand.Pause)
            }

            override fun onStop() {
                onCommand?.invoke(MediaSessionCommand.Stop)
            }

            override fun onSeekTo(pos: Long) {
                onCommand?.invoke(MediaSessionCommand.SeekTo(pos))
            }

            override fun onFastForward() {
                onCommand?.invoke(MediaSessionCommand.SeekBy(10_000L))
            }

            override fun onRewind() {
                onCommand?.invoke(MediaSessionCommand.SeekBy(-10_000L))
            }

            override fun onSkipToNext() {
                onCommand?.invoke(MediaSessionCommand.NextEpisode)
            }

            override fun onSkipToPrevious() {
                onCommand?.invoke(MediaSessionCommand.PreviousEpisode)
            }

            override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                val keyEvent = extractKeyEvent(mediaButtonIntent)
                if (keyEvent?.action == KeyEvent.ACTION_DOWN) {
                    val mapped = AndroidMediaSessionMapper.mapMediaKeyCode(keyEvent.keyCode)
                    if (mapped != null) {
                        onCommand?.invoke(mapped)
                        return true
                    }
                }
                return super.onMediaButtonEvent(mediaButtonIntent)
            }
        }

    private fun extractKeyEvent(intent: Intent): KeyEvent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
        }

    private fun publishMetadata(
        metadata: MediaSessionMetadata,
        artwork: Bitmap?,
    ) {
        val builder =
            MediaMetadata
                .Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, metadata.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, buildSubtitle(metadata))
        val dur = latestState?.durationMs ?: 0L
        if (dur > 0L) builder.putLong(MediaMetadata.METADATA_KEY_DURATION, dur)
        if (artwork != null) builder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, artwork)
        session?.setMetadata(builder.build())
    }

    private fun publishNotification(state: MediaSessionPlaybackState) {
        val activeSession = session ?: return
        val metadata = currentMetadata ?: return
        val notification =
            AndroidMediaNotificationBuilder.build(
                context = context,
                token = activeSession.sessionToken,
                metadata = metadata,
                state = state,
                artwork = currentArtwork,
                subtitleText = buildSubtitle(metadata),
                playPauseAction = ACTION_PLAY_PAUSE,
                previousAction = ACTION_PREVIOUS,
                nextAction = ACTION_NEXT,
                stopAction = ACTION_STOP,
            )
        ZenithMediaPlaybackService.updateForeground(context, notification, state.isPlaying)
    }

    private fun buildSubtitle(metadata: MediaSessionMetadata): String =
        if (metadata.subtitle.isNotBlank()) {
            "Ep. ${metadata.episodeNumber} • ${metadata.subtitle}"
        } else {
            "Ep. ${metadata.episodeNumber}"
        }

    private suspend fun loadArtworkBitmap(url: String): Bitmap? =
        runCatching {
            val request = ImageRequest.Builder(context).data(url).build()
            val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return null
            val drawable = result.image.asDrawable(context.resources)
            if (drawable is BitmapDrawable) {
                drawable.bitmap
            } else {
                val w = drawable.intrinsicWidth.coerceAtLeast(1)
                val h = drawable.intrinsicHeight.coerceAtLeast(1)
                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                }
            }
        }.getOrNull()

    private fun registerActionReceiver() {
        if (actionReceiverRegistered) return
        val filter =
            IntentFilter().apply {
                addAction(ACTION_PLAY_PAUSE)
                addAction(ACTION_PREVIOUS)
                addAction(ACTION_NEXT)
                addAction(ACTION_STOP)
            }
        runCatching {
            ContextCompat.registerReceiver(context, actionReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            actionReceiverRegistered = true
        }.onFailure { error ->
            logger.w(error) { "Failed to register media notification receiver" }
        }
    }

    private fun unregisterActionReceiver() {
        if (!actionReceiverRegistered) return
        runCatching { context.unregisterReceiver(actionReceiver) }.let { }
        actionReceiverRegistered = false
    }

    private companion object {
        const val ACTION_PLAY_PAUSE = "com.pilldev.zenith.media.PLAY_PAUSE"
        const val ACTION_PREVIOUS = "com.pilldev.zenith.media.PREVIOUS"
        const val ACTION_NEXT = "com.pilldev.zenith.media.NEXT"
        const val ACTION_STOP = "com.pilldev.zenith.media.STOP"
    }
}
