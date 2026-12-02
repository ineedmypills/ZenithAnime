package com.pilldev.zenith.desktop.di

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.pilldev.zenith.data.AuthManager
import com.pilldev.zenith.data.DesktopPlatformContext
import com.pilldev.zenith.data.GoogleDriveAuthSession
import com.pilldev.zenith.data.JvmGoogleDriveAuthSession
import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.data.PlayerSettingsManager
import com.pilldev.zenith.data.diagnostics.DefaultDiagnosticSuiteRunner
import com.pilldev.zenith.data.diagnostics.DiagnosticMetadataProber
import com.pilldev.zenith.data.diagnostics.DiagnosticPlayerProber
import com.pilldev.zenith.data.diagnostics.DiagnosticPostersProber
import com.pilldev.zenith.data.diagnostics.DiagnosticSourcesProber
import com.pilldev.zenith.data.diagnostics.DiagnosticSubtitlesProber
import com.pilldev.zenith.data.diagnostics.DiagnosticTimecodesProber
import com.pilldev.zenith.data.diagnostics.DiagnosticTorrentsProber
import com.pilldev.zenith.data.diagnostics.HeadlessMediaProbeEngine
import com.pilldev.zenith.data.filesDir
import com.pilldev.zenith.data.launcher.DesktopExternalUrlLauncher
import com.pilldev.zenith.data.launcher.JvmLauncherIconManager
import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.notification.AppNotificationManager
import com.pilldev.zenith.data.notification.DefaultAppNotificationManager
import com.pilldev.zenith.data.repository.DownloadNetworkObserverFactory
import com.pilldev.zenith.data.repository.JvmDownloadNetworkObserverFactory
import com.pilldev.zenith.data.service.JvmClipboardService
import com.pilldev.zenith.data.vpy.JvmVapourSynthEnvironmentProber
import com.pilldev.zenith.desktop.updater.NucleusAppUpdater
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.di.ImageCacheDir
import com.pilldev.zenith.di.SharedComponent
import com.pilldev.zenith.di.SharedDataComponent
import com.pilldev.zenith.domain.model.VapourSynthEnvironmentProber
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.DiagnosticSuiteRunner
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.domain.service.ClipboardService
import com.pilldev.zenith.domain.service.ExternalUrlLauncher
import com.pilldev.zenith.domain.service.LauncherIconManager
import com.pilldev.zenith.domain.usecase.player.ResolveEpisodeUrlUseCase
import com.pilldev.zenith.feature.player.diagnostics.DefaultShaderDiagnosticsProber
import com.pilldev.zenith.feature.player.player.DesktopZenithPlayer
import com.pilldev.zenith.feature.player.player.ZenithPlayer
import com.pilldev.zenith.feature.player.player.mpv.MpvShaderLibrary
import com.pilldev.zenith.navigation.di.NavigationComponent
import com.pilldev.zenith.ui.di.UiComponent
import com.pilldev.zenith.ui.haptic.HapticFeedbackManager
import com.pilldev.zenith.ui.haptic.JvmHapticFeedbackManager
import com.pilldev.zenith.ui.permission.JvmNotificationPermissionManager
import com.pilldev.zenith.ui.permission.NotificationPermissionManager
import com.pilldev.zenith.ui.system.SystemStatusManager
import com.pilldev.zenith.ui.theme.CoverColorCalculator
import com.pilldev.zenith.ui.theme.DefaultCoverColorCalculator
import com.pilldev.zenith.ui.updater.AppUpdater
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO
import me.tatarka.inject.annotations.Component
import me.tatarka.inject.annotations.Provides
import okio.Path.Companion.toPath
import java.io.File

@Component
@AppScope
public abstract class DesktopApplicationComponent :
    SharedComponent,
    SharedDataComponent,
    UiComponent,
    NavigationComponent {
    public abstract val diagnosticSuiteRunner: com.pilldev.zenith.domain.repository.DiagnosticSuiteRunner
    public abstract val appUpdater: AppUpdater

    @Provides
    @AppScope
    public fun provideHttpClientEngine(): HttpClientEngine = CIO.create()

    @Provides
    @AppScope
    public fun provideImageCacheDir(): ImageCacheDir {
        val userHome = System.getProperty("user.home", ".")
        return ImageCacheDir("$userHome/.zenith/cache/image_cache".toPath())
    }

    @Provides
    @AppScope
    public fun providePlatformContext(): PlatformContext = DesktopPlatformContext()

    @Provides
    @AppScope
    public fun provideCoilPlatformContext(): coil3.PlatformContext = coil3.PlatformContext.INSTANCE

    @Provides
    @AppScope
    public fun provideCoverColorCalculator(
        context: coil3.PlatformContext,
        appDispatchers: AppDispatchers,
    ): CoverColorCalculator = DefaultCoverColorCalculator(context, appDispatchers)

    @Provides
    @AppScope
    public fun provideRoomDatabaseBuilder(platformContext: PlatformContext): RoomDatabase.Builder<ZenithDatabase> {
        val dbFile = File(platformContext.filesDir.toFile(), "zenith.db")
        val dbDir = dbFile.parentFile
        if (dbDir != null && !dbDir.exists()) dbDir.mkdirs()
        return Room
            .databaseBuilder<ZenithDatabase>(
                name = dbFile.absolutePath,
            ).fallbackToDestructiveMigration(true)
    }

    @Provides
    @AppScope
    public fun provideExternalUrlLauncher(): ExternalUrlLauncher = DesktopExternalUrlLauncher()

    @Provides
    @AppScope
    public fun provideLauncherIconManager(): LauncherIconManager = JvmLauncherIconManager()

    @Provides
    @AppScope
    public fun provideAppUpdater(appDispatchers: AppDispatchers): AppUpdater = NucleusAppUpdater(appDispatchers)

    @Provides
    @AppScope
    public fun provideZenithPlayer(
        appDispatchers: AppDispatchers,
        playerSettings: PlayerSettingsRepository,
    ): ZenithPlayer = DesktopZenithPlayer(appDispatchers, playerSettings)

    @Provides
    @AppScope
    public fun providePlatformMediaSession(): com.pilldev.zenith.feature.player.session.PlatformMediaSession =
        com.pilldev.zenith.feature.player.session
            .createDesktopPlatformMediaSession()

    @Provides
    @AppScope
    public fun provideGoogleDriveAuthSession(
        platformContext: PlatformContext,
        httpClient: HttpClient,
        authManager: AuthManager,
        appDispatchers: AppDispatchers,
    ): GoogleDriveAuthSession =
        JvmGoogleDriveAuthSession(
            context = platformContext,
            httpClient = httpClient,
            authManager = authManager,
            appDispatchers = appDispatchers,
        )

    @Provides
    @AppScope
    public fun provideAppNotificationManager(): AppNotificationManager = DefaultAppNotificationManager()

    @Provides
    @AppScope
    public fun provideNotificationPermissionManager(): NotificationPermissionManager = JvmNotificationPermissionManager()

    @Provides
    @AppScope
    public fun provideHapticFeedbackManager(): HapticFeedbackManager = JvmHapticFeedbackManager()

    @Provides
    @AppScope
    public fun provideClipboardService(): ClipboardService = JvmClipboardService()

    @Provides
    @AppScope
    public fun provideDownloadNetworkObserverFactory(): DownloadNetworkObserverFactory = JvmDownloadNetworkObserverFactory()

    @Provides
    @AppScope
    public fun provideVapourSynthEnvironmentProber(
        appDispatchers: AppDispatchers,
    ): VapourSynthEnvironmentProber = JvmVapourSynthEnvironmentProber(appDispatchers)

    @Provides
    @AppScope
    public fun provideSystemStatusManager(): SystemStatusManager =
        SystemStatusManager(
            powerManagerProvider = { System.getProperty("zenith.lowPerf").equals("true", ignoreCase = true) },
            isDebug =
                System.getProperty("zenith.debug") == "true" ||
                    (System.getProperty("zenith.release") != "true" && System.getProperty("jpackage.app-version") == null),
        )

    @Provides
    @AppScope
    public fun provideDiagnosticSuiteRunner(
        httpClient: HttpClient,
        playerSettingsManager: PlayerSettingsManager,
        providerRegistry: ProviderRegistry,
        resolveEpisodeUrlUseCase: ResolveEpisodeUrlUseCase,
        appDispatchers: AppDispatchers,
    ): DiagnosticSuiteRunner {
        val prober = HeadlessMediaProbeEngine(httpClient)
        val shaderLibrary =
            MpvShaderLibrary(
                targetDir = (System.getProperty("user.home", ".") + "/.zenith/shaders").toPath(),
                sourceProvider = { fileName ->
                    DesktopApplicationComponent::class.java.classLoader
                        ?.getResourceAsStream("shaders/$fileName")
                        ?.bufferedReader()
                        ?.use { it.readText() }
                },
                isMobile = false,
            )
        val shaderProber =
            DefaultShaderDiagnosticsProber(
                shaderMapProvider = { shaderLibrary.getShaderMap() },
                appliedShaderProvider = { name, strength -> shaderLibrary.resolve(name, strength) },
                isMobilePlatform = false,
            )
        val playerProber = DiagnosticPlayerProber(playerSettingsManager, shaderProber)
        return DefaultDiagnosticSuiteRunner(
            metadataProber = DiagnosticMetadataProber(providerRegistry, playerSettingsManager),
            postersProber = DiagnosticPostersProber(httpClient, providerRegistry, playerSettingsManager),
            timecodesProber = DiagnosticTimecodesProber(providerRegistry),
            subtitlesProber = DiagnosticSubtitlesProber(null),
            torrentsProber = DiagnosticTorrentsProber(playerSettingsManager, null),
            sourcesProber = DiagnosticSourcesProber(resolveEpisodeUrlUseCase, prober),
            resolveEpisodeUrlUseCase = resolveEpisodeUrlUseCase,
            headlessMediaProbeEngine = prober,
            playerProber = playerProber,
            appDispatchers = appDispatchers,
        )
    }

    public companion object
}

public fun createDesktopZenithDatabase(
    platformContext: PlatformContext,
    dbFile: File = File(platformContext.filesDir.toFile(), "zenith.db"),
): ZenithDatabase {
    val dbDir = dbFile.parentFile
    if (dbDir != null && !dbDir.exists()) dbDir.mkdirs()
    return Room
        .databaseBuilder<ZenithDatabase>(
            name = dbFile.absolutePath,
        ).setDriver(BundledSQLiteDriver())
        .fallbackToDestructiveMigration(true)
        .build()
}
