package com.pilldev.zenith.ui.haptic

import com.pilldev.zenith.di.AppScope
import me.tatarka.inject.annotations.Inject

@AppScope
public open class NoOpHapticFeedbackManager
    @Inject
    constructor() : HapticFeedbackManager {
        override fun performHapticFeedback(type: HapticType) {
            // No-op for platforms without a hardware vibrator
        }
    }
