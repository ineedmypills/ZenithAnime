package com.pilldev.zenith.data

public object Secrets {
    public val GOOGLE_DRIVE_DESKTOP_CLIENT_ID: String get() = BuildSecrets.GOOGLE_DRIVE_DESKTOP_CLIENT_ID
    public val GOOGLE_DRIVE_WEB_CLIENT_ID: String get() = BuildSecrets.GOOGLE_DRIVE_WEB_CLIENT_ID
    public val GOOGLE_DRIVE_CLIENT_ID: String get() = GOOGLE_DRIVE_DESKTOP_CLIENT_ID
    public val GOOGLE_DRIVE_ANDROID_CLIENT_ID: String get() = BuildSecrets.GOOGLE_DRIVE_ANDROID_CLIENT_ID
    public val GOOGLE_DRIVE_DESKTOP_CLIENT_SECRET: String get() = BuildSecrets.GOOGLE_DRIVE_DESKTOP_CLIENT_SECRET
}
