package com.pilldev.zenith.feature.player.player

import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import co.touchlab.kermit.Logger

@Composable
public actual fun rememberPlatformPlayerBridge(player: ZenithPlayer): PlatformPlayerBridge {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val audioManager =
        remember(context) {
            context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        }
    var inPipMode by remember(activity) {
        mutableStateOf(
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                activity?.isInPictureInPictureMode == true,
        )
    }

    DisposableEffect(activity) {
        if (activity == null) {
            onDispose {}
        } else {
            val listener =
                Consumer<PictureInPictureModeChangedInfo> { info ->
                    inPipMode = info.isInPictureInPictureMode
                }
            activity.addOnPictureInPictureModeChangedListener(listener)
            onDispose {
                activity.removeOnPictureInPictureModeChangedListener(listener)
            }
        }
    }

    val pipSupported =
        remember(activity) {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                activity?.packageManager?.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) == true
        }

    return remember(activity, audioManager, player, pipSupported) {
        object : PlatformPlayerBridge {
            override val isPipSupported: Boolean get() = pipSupported
            override val isInPipMode: Boolean get() = inPipMode

            override fun enterPip(): Boolean {
                if (!pipSupported || activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                    return false
                }
                return runCatching {
                    val (vw, vh) = player.videoSize.value
                    val (num, den) = computeClampedPipAspect(vw, vh)
                    val params =
                        PictureInPictureParams
                            .Builder()
                            .setAspectRatio(Rational(num, den))
                            .build()
                    activity.enterPictureInPictureMode(params)
                }.onFailure { error ->
                    Logger.withTag("AndroidPip").w(error) { "Failed to enter Picture-in-Picture mode" }
                }.getOrDefault(false)
            }

            override fun setAutoPipEnabled(enabled: Boolean) {
                if (!pipSupported || activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    return
                }
                runCatching {
                    val (vw, vh) = player.videoSize.value
                    val (num, den) = computeClampedPipAspect(vw, vh)
                    val params =
                        PictureInPictureParams
                            .Builder()
                            .setAspectRatio(Rational(num, den))
                            .setAutoEnterEnabled(enabled)
                            .build()
                    activity.setPictureInPictureParams(params)
                }.let { }
            }

            override fun getBrightness(): Float {
                val windowBrightness = activity?.window?.attributes?.screenBrightness ?: -1f
                return if (windowBrightness >= 0f) windowBrightness else 0.5f
            }

            override fun setBrightness(brightness: Float) {
                val clamped = brightness.coerceIn(0.01f, 1.0f)
                activity?.window?.let { window ->
                    val layoutParams = window.attributes
                    layoutParams.screenBrightness = clamped
                    window.attributes = layoutParams
                }
            }

            override fun getVolume(): Float {
                val am = audioManager ?: return 1.0f
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat()
                if (max <= 0f) return 1.0f
                val current = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
                return (current / max).coerceIn(0f, 1f)
            }

            override fun setVolume(volume: Float) {
                val am = audioManager ?: return
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val target = (volume.coerceIn(0f, 1f) * max).toInt()
                am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            }

            override fun setScreenOrientation(landscapeOnly: Boolean) {
                activity?.requestedOrientation =
                    if (landscapeOnly) {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
            }

            override fun setKeepScreenOn(enabled: Boolean) {
                val window = activity?.window ?: return
                if (enabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            override fun setSystemBarsVisible(visible: Boolean) {
                val window = activity?.window ?: return
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (visible) {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
    }
}
