package com.pilldev.zenith.ui.haptic

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.repository.NotificationSettingsRepository
import me.tatarka.inject.annotations.Inject

@AppScope
public class AndroidHapticFeedbackManager
    @Inject
    constructor(
        private val context: Context,
        private val notificationSettingsRepository: NotificationSettingsRepository,
    ) : HapticFeedbackManager {
        private val vibrator: Vibrator? by lazy {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(VibratorManager::class.java)
                vibratorManager?.defaultVibrator
            } else {
                context.getSystemService(Vibrator::class.java)
            }
        }

        override fun performHapticFeedback(type: HapticType) {
            if (!notificationSettingsRepository.hapticFeedbackEnabled.value) return

            try {
                val vib = vibrator ?: return
                if (!vib.hasVibrator()) return

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect =
                        when (type) {
                            HapticType.CLICK ->
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                                } else {
                                    VibrationEffect.createOneShot(20L, VibrationEffect.DEFAULT_AMPLITUDE)
                                }
                            HapticType.GESTURE_HOLD, HapticType.LONG_PRESS ->
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                                } else {
                                    VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
                                }
                        }
                    vib.vibrate(effect)
                }
            } catch (_: Throwable) {
                // Safety guard for device-specific vibration service failures
            }
        }
    }
