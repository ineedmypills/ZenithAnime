package com.pilldev.zenith.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.pilldev.zenith.data.AndroidGoogleDriveAuthSession
import com.pilldev.zenith.data.AuthManager
import com.pilldev.zenith.data.GoogleDriveAuthSession
import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.data.launcher.AndroidExternalUrlLauncher
import com.pilldev.zenith.data.launcher.AndroidLauncherIconManager
import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.notification.AndroidAppNotificationManager
import com.pilldev.zenith.data.notification.AppNotificationManager
import com.pilldev.zenith.data.repository.AndroidDownloadNetworkObserverFactory
import com.pilldev.zenith.data.repository.DownloadNetworkObserverFactory
import com.pilldev.zenith.data.vpy.AndroidVapourSynthEnvironmentProber
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.domain.model.PlatformInfoProvider
import com.pilldev.zenith.domain.model.VapourSynthEnvironmentProber
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.NotificationSettingsRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.service.ExternalUrlLauncher
import com.pilldev.zenith.domain.service.LauncherIconManager
import com.pilldev.zenith.feature.player.player.AndroidZenithPlayer
import com.pilldev.zenith.feature.player.player.ZenithPlayer
import com.pilldev.zenith.navigation.di.NavigationComponent
import com.pilldev.zenith.ui.di.UiComponent
import com.pilldev.zenith.ui.permission.NotificationPermissionManager
import com.pilldev.zenith.ui.theme.CoverColorCalculator
import com.pilldev.zenith.ui.theme.DefaultCoverColorCalculator
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO
import me.tatarka.inject.annotations.Component
import me.tatarka.inject.annotations.Provides
import okio.Path.Companion.toPath

@Component
@AppScope
public abstract class ApplicationComponent(
    @get:Provides public val context: Context,
) : SharedComponent,
    SharedDataComponent,
    UiComponent,
    NavigationComponent {
    public abstract val tvChannelManager: com.pilldev.zenith.tv.TvChannelManager

    @Provides
    @AppScope
    public fun provideHttpClientEngine(): HttpClientEngine = CIO.create()

    @Provides
    @AppScope
    public fun provideImageCacheDir(context: Context): ImageCacheDir =
        ImageCacheDir(
            context.cacheDir
                .resolve("image_cache")
                .absolutePath
                .toPath(),
        )

    @Provides
    @AppScope
    public fun providePlatformContext(context: Context): PlatformContext = context

    @Provides
    @AppScope
    public fun provideCoilPlatformContext(context: Context): coil3.PlatformContext = context

    @Provides
    @AppScope
    public fun provideRoomDatabaseBuilder(context: Context): RoomDatabase.Builder<ZenithDatabase> {
        val dbFile = context.getDatabasePath("zenith.db")
        val dbDir = dbFile.parentFile
        if (dbDir != null && !dbDir.exists()) dbDir.mkdirs()
        return Room
            .databaseBuilder<ZenithDatabase>(
                context = context,
                name = dbFile.absolutePath,
            ).fallbackToDestructiveMigration(true)
    }

    @Provides
    @AppScope
    public fun provideLauncherIconManager(
        context: PlatformContext,
    ): LauncherIconManager = AndroidLauncherIconManager(context)

    @Provides
    @AppScope
    public fun provideExternalUrlLauncher(context: Context): ExternalUrlLauncher = AndroidExternalUrlLauncher(context)

    @Provides
    @AppScope
    public fun provideCoverColorCalculator(
        context: coil3.PlatformContext,
        appDispatchers: AppDispatchers,
    ): CoverColorCalculator = DefaultCoverColorCalculator(context, appDispatchers)

    @Provides
    @AppScope
    public fun provideGoogleDriveAuthSession(
        context: PlatformContext,
        httpClient: HttpClient,
        authManager: AuthManager,
        appDispatchers: AppDispatchers,
    ): GoogleDriveAuthSession =
        AndroidGoogleDriveAuthSession(
            context = context,
            httpClient = httpClient,
            authManager = authManager,
            appDispatchers = appDispatchers,
        )

    @Provides
    @AppScope
    public fun provideAppNotificationManager(
        context: Context,
        notificationSettingsRepository: NotificationSettingsRepository,
        appDispatchers: AppDispatchers,
    ): AppNotificationManager =
        AndroidAppNotificationManager(
            context = context,
            notificationSettingsRepository = notificationSettingsRepository,
            appDispatchers = appDispatchers,
        )

    @Provides
    @AppScope
    public fun provideNotificationPermissionManager(
        context: Context,
    ): NotificationPermissionManager =
        com.pilldev.zenith.ui.permission
            .AndroidNotificationPermissionManager(context)

    @Provides
    @AppScope
    public fun provideVapourSynthEnvironmentProber(): VapourSynthEnvironmentProber = AndroidVapourSynthEnvironmentProber()

    @Provides
    @AppScope
    public fun provideHapticFeedbackManager(
        context: Context,
        notificationSettingsRepository: NotificationSettingsRepository,
    ): com.pilldev.zenith.ui.haptic.HapticFeedbackManager =
        com.pilldev.zenith.ui.haptic
            .AndroidHapticFeedbackManager(context, notificationSettingsRepository)

    @Provides
    @AppScope
    public fun provideClipboardService(
        context: Context,
    ): com.pilldev.zenith.domain.service.ClipboardService =
        com.pilldev.zenith.data.service
            .AndroidClipboardService(context)

    @Provides
    @AppScope
    public fun provideDiagnosticSuiteRunner(
        client: HttpClient,
        playerSettings: PlayerSettingsRepository,
        appDispatchers: AppDispatchers,
        resolveEpisodeUrlUseCase: com.pilldev.zenith.domain.usecase.player.ResolveEpisodeUrlUseCase,
        context: Context,
        providerRegistry: com.pilldev.zenith.domain.repository.ProviderRegistry,
    ): com.pilldev.zenith.domain.repository.DiagnosticSuiteRunner =
        createDiagnosticSuiteRunner(
            client = client,
            playerSettings = playerSettings,
            appDispatchers = appDispatchers,
            resolveEpisodeUrlUseCase = resolveEpisodeUrlUseCase,
            context = context,
            providerRegistry = providerRegistry,
        )

    @Provides
    @AppScope
    public fun provideZenithPlayer(
        context: Context,
        appDispatchers: AppDispatchers,
        playerSettings: PlayerSettingsRepository,
    ): ZenithPlayer = AndroidZenithPlayer(context, appDispatchers, playerSettings)

    @Provides
    @AppScope
    public fun providePlatformMediaSession(
        context: Context,
        appDispatchers: AppDispatchers,
    ): com.pilldev.zenith.feature.player.session.PlatformMediaSession =
        com.pilldev.zenith.feature.player.ui
            .AndroidPlatformMediaSession(context, appDispatchers)

    @Provides
    @AppScope
    public fun provideDownloadNetworkObserverFactory(
        context: PlatformContext,
    ): DownloadNetworkObserverFactory = AndroidDownloadNetworkObserverFactory(context)

    @Provides
    @AppScope
    override fun providePlatformInfoProvider(): PlatformInfoProvider = AndroidPlatformInfoProvider(context)

    @Provides
    @AppScope
    public fun provideTvChannelManager(
        context: Context,
        platformInfoProvider: PlatformInfoProvider,
        bookmarkRepository: com.pilldev.zenith.domain.repository.BookmarkRepository,
        watchHistoryDao: com.pilldev.zenith.data.local.dao.ZenithWatchHistoryDao,
        animeCacheDao: com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao,
    ): com.pilldev.zenith.tv.TvChannelManager =
        com.pilldev.zenith.tv
            .TvChannelManager(context, platformInfoProvider, bookmarkRepository, watchHistoryDao, animeCacheDao)

    @Provides
    @AppScope
    override fun provideStoreFactory(): StoreFactory = createStoreFactory()
}

private class AndroidPlatformInfoProvider(
    private val context: Context,
) : PlatformInfoProvider {
    private val isTv: Boolean by lazy {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? android.app.UiModeManager
        uiModeManager?.currentModeType == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION ||
            context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)
    }

    override val platform: AppPlatform
        get() = if (isTv) AppPlatform.AndroidTV else AppPlatform.Android

    override fun getRunningPlatformName(): String = if (isTv) "Android TV" else "Android"
}
