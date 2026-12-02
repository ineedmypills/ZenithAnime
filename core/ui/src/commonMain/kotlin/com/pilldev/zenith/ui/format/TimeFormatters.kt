package com.pilldev.zenith.ui.format

import kotlin.time.Duration.Companion.milliseconds

public fun formatPlayerTime(millis: Long): String {
    if (millis <= 0) return "00:00"
    return millis.milliseconds.toComponents { hours, minutes, seconds, _ ->
        val padSec = seconds.toString().padStart(2, '0')
        val padMin = minutes.toString().padStart(2, '0')
        if (hours > 0) "$hours:$padMin:$padSec" else "$padMin:$padSec"
    }
}
