package com.pilldev.zenith.ui.haptic

import androidx.compose.runtime.compositionLocalOf

public enum class HapticType {
    CLICK,
    GESTURE_HOLD,
    LONG_PRESS,
}

public interface HapticFeedbackManager {
    public fun performHapticFeedback(type: HapticType = HapticType.GESTURE_HOLD)
}

public val LocalHapticManager =
    compositionLocalOf<HapticFeedbackManager> {
        object : HapticFeedbackManager {
            override fun performHapticFeedback(type: HapticType) {
                // No-op fallback
            }
        }
    }
