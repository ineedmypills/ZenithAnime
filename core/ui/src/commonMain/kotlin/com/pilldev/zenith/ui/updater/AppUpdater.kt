package com.pilldev.zenith.ui.updater

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Represents the current state of an in-app desktop update check or download.
 */
public sealed interface AppUpdateState {
    public data object Idle : AppUpdateState

    public data object Checking : AppUpdateState

    public data object UpToDate : AppUpdateState

    public data class Available(
        public val version: String,
        public val releaseDate: String? = null,
    ) : AppUpdateState

    public data class Downloading(
        public val percent: Int,
        public val bytesDownloaded: Long,
        public val totalBytes: Long,
    ) : AppUpdateState

    public data class ReadyToInstall(
        public val version: String,
    ) : AppUpdateState

    public data class Error(
        public val message: String,
    ) : AppUpdateState
}

/**
 * Platform-agnostic contract for checking, downloading, and installing app updates.
 */
public interface AppUpdater {
    public val isSupported: Boolean
    public val state: StateFlow<AppUpdateState>

    public fun checkForUpdates()

    public fun downloadAndInstall()

    public fun installAndRestart()
}

private object NoOpAppUpdater : AppUpdater {
    override val isSupported: Boolean = false
    override val state: StateFlow<AppUpdateState> = MutableStateFlow(AppUpdateState.Idle)

    override fun checkForUpdates() {}

    override fun downloadAndInstall() {}

    override fun installAndRestart() {}
}

public val LocalAppUpdater: ProvidableCompositionLocal<AppUpdater> =
    compositionLocalOf { NoOpAppUpdater }
