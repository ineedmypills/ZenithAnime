package com.pilldev.zenith.data.notification

public object NotificationFormat {
    public fun formatSpeed(bytesPerSec: Long): String =
        when {
            bytesPerSec <= 0 -> "0 КБ/с"
            bytesPerSec >= 1024 * 1024 -> "${((bytesPerSec / 1024.0 / 1024.0) * 10).toInt() / 10.0} МБ/с"
            else -> "${bytesPerSec / 1024} КБ/с"
        }

    public fun formatEta(seconds: Long): String =
        when {
            seconds <= 0 -> "--"
            seconds < 60 -> "${seconds}с"
            seconds < 3600 -> "${seconds / 60}м ${seconds % 60}с"
            else -> "${seconds / 3600}ч ${(seconds % 3600) / 60}м"
        }
}
