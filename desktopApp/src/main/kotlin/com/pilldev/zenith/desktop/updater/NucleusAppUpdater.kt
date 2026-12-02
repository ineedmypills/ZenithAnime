package com.pilldev.zenith.desktop.updater

import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.model.AppBuildInfo
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.ui.updater.AppUpdateState
import com.pilldev.zenith.ui.updater.AppUpdater
import dev.nucleusframework.updater.NucleusUpdater
import dev.nucleusframework.updater.UpdateInfo
import dev.nucleusframework.updater.UpdateResult
import dev.nucleusframework.updater.UpdaterConfig
import dev.nucleusframework.updater.provider.GitHubProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * Desktop [AppUpdater] implementation backed by Nucleus `updater-runtime`.
 */
public class NucleusAppUpdater(
    private val appDispatchers: AppDispatchers,
    private val updater: NucleusUpdater =
        NucleusUpdater(
            UpdaterConfig().apply {
                provider = GitHubProvider(owner = "ineedmypills", repo = "ZenithAnime")
                currentVersion = AppBuildInfo.VERSION_NAME
                allowPrerelease = AppBuildInfo.VERSION_NAME.contains("-")
            },
        ),
) : AppUpdater {
    private val logger = Logger.withTag("NucleusAppUpdater")
    private val scope = CoroutineScope(SupervisorJob() + appDispatchers.io)

    private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    override val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    override val isSupported: Boolean
        get() = updater.isUpdateSupported()

    private var availableUpdate: UpdateInfo? = null
    private var downloadedInstaller: File? = null

    override fun checkForUpdates() {
        if (_state.value is AppUpdateState.Checking || _state.value is AppUpdateState.Downloading) return
        scope.launch {
            _state.value = AppUpdateState.Checking
            val result =
                runCatching { updater.checkForUpdates() }.getOrElse { error ->
                    if (error is CancellationException) throw error
                    logger.w(error) { "Update check failed" }
                    _state.value = AppUpdateState.Error(error.message ?: "Unknown error")
                    return@launch
                }
            when (result) {
                is UpdateResult.Available -> {
                    availableUpdate = result.info
                    downloadedInstaller = null
                    _state.value =
                        AppUpdateState.Available(
                            version = result.info.version,
                            releaseDate = result.info.releaseDate,
                        )
                }

                UpdateResult.NotAvailable -> {
                    availableUpdate = null
                    _state.value = AppUpdateState.UpToDate
                }

                is UpdateResult.Error -> {
                    logger.w(result.exception) { "Update check returned error" }
                    _state.value = AppUpdateState.Error(result.exception.message ?: "Update check failed")
                }
            }
        }
    }

    override fun downloadAndInstall() {
        val info = availableUpdate ?: return
        if (_state.value is AppUpdateState.Downloading) return
        scope.launch {
            runCatching {
                var installerFile: File? = null
                updater.downloadUpdate(info).collect { progress ->
                    _state.value =
                        AppUpdateState.Downloading(
                            percent = progress.percent.toInt().coerceIn(0, 100),
                            bytesDownloaded = progress.bytesDownloaded,
                            totalBytes = progress.totalBytes,
                        )
                    progress.file?.let { installerFile = it }
                }
                val file = installerFile
                if (file != null && file.exists()) {
                    downloadedInstaller = file
                    _state.value = AppUpdateState.ReadyToInstall(info.version)
                } else {
                    _state.value = AppUpdateState.Error("Downloaded installer file is missing")
                }
            }.onFailure { error ->
                if (error is CancellationException) throw error
                logger.e(error) { "Failed to download update" }
                _state.value = AppUpdateState.Error(error.message ?: "Download failed")
            }
        }
    }

    override fun installAndRestart() {
        val file = downloadedInstaller ?: return
        runCatching {
            updater.installAndRestart(file)
        }.onFailure { error ->
            logger.e(error) { "Failed to launch update installer" }
            _state.value = AppUpdateState.Error(error.message ?: "Install failed")
        }
    }
}
