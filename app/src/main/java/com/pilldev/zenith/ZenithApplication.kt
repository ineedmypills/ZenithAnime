package com.pilldev.zenith

import android.app.Application
import android.os.Build
import android.os.Process
import co.touchlab.kermit.Logger
import coil3.SingletonImageLoader
import com.pilldev.zenith.di.ApplicationComponent
import com.pilldev.zenith.di.create
import com.pilldev.zenith.domain.diagnostics.SessionLogBuffer
import com.pilldev.zenith.worker.AnimeUpdatesWorker
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeFeatureFlags
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

public class ZenithApplication : Application() {
    public val appComponent: ApplicationComponent by lazy {
        ApplicationComponent::class.create(this)
    }

    public override fun onCreate() {
        super.onCreate()
        if (isIsolatedProviderWorkerProcess()) return
        SessionLogBuffer.installShared()
        Logger.i { "ZenithApplication: onCreate" }
        @OptIn(ExperimentalHazeApi::class)
        HazeFeatureFlags.isPlatformBackdropEnabled = true
        com.pilldev.zenith.data.notification.NotificationChannels
            .createNotificationChannels(this)

        setupImageLoader()

        AnimeUpdatesWorker.enqueuePeriodic(this)

        CoroutineScope(SupervisorJob() + appComponent.appDispatchers.io).launch {
            runCatching {
                Logger.d { "ZenithApplication: Loading installed dynamic providers" }
                appComponent.providerLoader.loadInstalled()
            }.onFailure { error ->
                Logger.e(error) { "ZenithApplication: Failed to load installed providers" }
            }
            runCatching {
                Logger.d { "ZenithApplication: Running cold-start anime updates check" }
                appComponent.checkAnimeUpdatesUseCase()
            }.onFailure { error ->
                Logger.e(error) { "ZenithApplication: Cold-start anime updates check failed" }
            }
            runCatching {
                Logger.d { "ZenithApplication: Initializing Android TV preview channel & Watch Next" }
                appComponent.tvChannelManager.startObserving(this)
                appComponent.tvChannelManager.syncFromDatabase()
            }.onFailure { error ->
                Logger.e(error) { "ZenithApplication: Failed to initialize Android TV channel" }
            }
        }
    }

    private fun setupImageLoader() {
        SingletonImageLoader.setSafe {
            appComponent.imageLoader
        }
    }

    private fun isIsolatedProviderWorkerProcess(): Boolean {
        if (Build.VERSION.SDK_INT >= 28 && Process.isIsolated()) return true
        val processName = File("/proc/self/cmdline")
            .readBytes()
            .takeWhile { it != 0.toByte() }
            .toByteArray()
            .decodeToString()
        return processName.endsWith(":provider_worker")
    }
}
