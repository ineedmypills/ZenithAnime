package com.pilldev.zenith.feature.player.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import androidx.core.content.ContextCompat
import co.touchlab.kermit.Logger

/** Manages Android AudioFocus and `ACTION_AUDIO_BECOMING_NOISY` interruptions for active playback. */
internal class AndroidAudioInterruptionController(
    private val context: Context,
    private val isPlayingProvider: () -> Boolean,
    private val onPause: () -> Unit,
    private val onResume: () -> Unit,
    private val onDuckChanged: (Boolean) -> Unit,
) {
    private val logger = Logger.withTag("AndroidAudioFocus")
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var hasFocus = false
    private var shouldResumeAfterTransientLoss = false
    private var noisyReceiverRegistered = false

    private val focusListener =
        AudioManager.OnAudioFocusChangeListener { focusChange ->
            when (focusChange) {
                AudioManager.AUDIOFOCUS_GAIN -> {
                    onDuckChanged(false)
                    if (shouldResumeAfterTransientLoss) {
                        shouldResumeAfterTransientLoss = false
                        onResume()
                    }
                }
                AudioManager.AUDIOFOCUS_LOSS -> {
                    shouldResumeAfterTransientLoss = false
                    hasFocus = false
                    onDuckChanged(false)
                    onPause()
                }
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                    shouldResumeAfterTransientLoss = isPlayingProvider()
                    onPause()
                }
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                    onDuckChanged(true)
                }
            }
        }

    private val focusRequest: AudioFocusRequest? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioFocusRequest
                .Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes
                        .Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build(),
                ).setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(focusListener)
                .build()
        } else {
            null
        }

    private val noisyReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                ctx: Context?,
                intent: Intent?,
            ) {
                if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && isPlayingProvider()) {
                    logger.d { "Audio becoming noisy: pausing playback" }
                    onPause()
                }
            }
        }

    fun requestFocusAndRegisterNoisy(): Boolean {
        registerNoisyReceiver()
        if (hasFocus) return true
        val am = audioManager ?: return true
        val result =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
                am.requestAudioFocus(focusRequest)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
            }
        hasFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasFocus
    }

    fun abandonFocusAndUnregister() {
        unregisterNoisyReceiver()
        shouldResumeAfterTransientLoss = false
        onDuckChanged(false)
        if (!hasFocus) return
        hasFocus = false
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
            am.abandonAudioFocusRequest(focusRequest)
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(focusListener)
        }
    }

    private fun registerNoisyReceiver() {
        if (noisyReceiverRegistered) return
        runCatching {
            ContextCompat.registerReceiver(
                context,
                noisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            noisyReceiverRegistered = true
        }.onFailure { error ->
            logger.w(error) { "Failed to register ACTION_AUDIO_BECOMING_NOISY receiver" }
        }
    }

    private fun unregisterNoisyReceiver() {
        if (!noisyReceiverRegistered) return
        runCatching { context.unregisterReceiver(noisyReceiver) }.let { }
        noisyReceiverRegistered = false
    }
}
