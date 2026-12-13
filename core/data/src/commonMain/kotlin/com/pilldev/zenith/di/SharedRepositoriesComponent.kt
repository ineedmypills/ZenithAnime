package com.pilldev.zenith.di

import com.pilldev.zenith.data.AnimeSkipManager
import com.pilldev.zenith.data.AuthManager
import com.pilldev.zenith.data.DefaultAppDispatchers
import com.pilldev.zenith.data.GoogleDriveAuthSession
import com.pilldev.zenith.data.GoogleDriveManager
import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.data.PlayerSettingsManager
import com.pilldev.zenith.data.ThemeManager
import com.pilldev.zenith.data.loader.DefaultProviderLoader
import com.pilldev.zenith.data.local.dao.ZenithBookmarkDao
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.data.local.dao.ZenithWatchHistoryDao
import com.pilldev.zenith.data.network.NetworkDiagnosticsManager
import com.pilldev.zenith.data.player.DynamicStreamProxy
import com.pilldev.zenith.data.quickjs.DefaultQuickJsRuntimePool
import com.pilldev.zenith.data.quickjs.QuickJsRuntimePool
import com.pilldev.zenith.data.repository.AnimeRepository
import com.pilldev.zenith.data.repository.BookmarkImportManagerImpl
import com.pilldev.zenith.data.repository.BookmarkRepositoryImpl
import com.pilldev.zenith.data.repository.CharacterRepositoryImpl
import com.pilldev.zenith.data.repository.CoverColorRepositoryImpl
import com.pilldev.zenith.data.repository.DefaultExtensionRepoRepository
import com.pilldev.zenith.data.repository.DefaultProviderCatalogRepository
import com.pilldev.zenith.data.repository.DefaultProviderRegistry
import com.pilldev.zenith.data.repository.DefaultProviderSettingsRepository
import com.pilldev.zenith.data.repository.DefaultReportExportRepositoryImpl
import com.pilldev.zenith.data.repository.DownloadRepositoryImpl
import com.pilldev.zenith.data.repository.MangaRepositoryImpl
import com.pilldev.zenith.data.repository.MirrorRepositoryImpl
import com.pilldev.zenith.data.repository.NotificationSettingsRepositoryImpl
import com.pilldev.zenith.data.repository.PersonRepositoryImpl
import com.pilldev.zenith.data.subtitles.CompositeSubtitleRepository
import com.pilldev.zenith.data.torrent.TorrentSearcher
import com.pilldev.zenith.data.usecase.anime.DefaultCheckAnimeUpdatesUseCase
import com.pilldev.zenith.data.usecase.player.DefaultResolveEpisodeUrlUseCase
import com.pilldev.zenith.domain.model.ThemeSettingsDelegate
import com.pilldev.zenith.domain.model.VapourSynthEnvironmentProber
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.AuthRepository
import com.pilldev.zenith.domain.repository.BookmarkImportManager
import com.pilldev.zenith.domain.repository.BookmarkRepository
import com.pilldev.zenith.domain.repository.CharacterRepository
import com.pilldev.zenith.domain.repository.CoverColorRepository
import com.pilldev.zenith.domain.repository.DownloadRepository
import com.pilldev.zenith.domain.repository.DriveSyncRepository
import com.pilldev.zenith.domain.repository.ExtensionRepoRepository
import com.pilldev.zenith.domain.repository.MangaRepository
import com.pilldev.zenith.domain.repository.MirrorRepository
import com.pilldev.zenith.domain.repository.NetworkDiagnosticsRepository
import com.pilldev.zenith.domain.repository.NotificationSettingsRepository
import com.pilldev.zenith.domain.repository.PersonRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderCatalogRepository
import com.pilldev.zenith.domain.repository.ProviderLoader
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.domain.repository.ProviderSettingsRepository
import com.pilldev.zenith.domain.repository.ReportExportRepository
import com.pilldev.zenith.domain.repository.StorageManager
import com.pilldev.zenith.domain.repository.SubtitleRepository
import com.pilldev.zenith.domain.repository.TorrentClient
import com.pilldev.zenith.domain.service.LauncherIconManager
import com.pilldev.zenith.domain.usecase.player.GroupSourcesUseCase
import com.pilldev.zenith.domain.usecase.anime.CheckAnimeUpdatesUseCase
import com.pilldev.zenith.domain.usecase.player.ResolveEpisodeUrlUseCase
import com.pilldev.zenith.provider.DefaultStreamExtractorRegistry
import com.pilldev.zenith.provider.StreamExtractorRegistry
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.json.Json
import me.tatarka.inject.annotations.Provides

public interface SharedRepositoriesComponent {
    public val themeManager: ThemeManager
    public val playerSettingsManager: PlayerSettingsManager
    public val googleDriveManager: GoogleDriveManager

    @Provides
    @AppScope
    public fun provideThemeSettingsDelegate(themeManager: ThemeManager): ThemeSettingsDelegate = themeManager

    @Provides
    @AppScope
    public fun provideThemeManager(
        launcherIconManager: LauncherIconManager,
        settingsDao: ZenithSettingsDao,
        playerSettingsManagerLazy: () -> PlayerSettingsManager,
        appDispatchers: AppDispatchers,
    ): ThemeManager = ThemeManager(launcherIconManager, settingsDao, playerSettingsManagerLazy, appDispatchers)

    @Provides
    @AppScope
    public fun provideCoverColorRepository(
        impl: CoverColorRepositoryImpl,
    ): CoverColorRepository = impl

    @Provides
    @AppScope
    public fun provideAuthManager(settingsDao: ZenithSettingsDao): AuthManager = AuthManager(settingsDao)

    @Provides
    @AppScope
    public fun provideGoogleDriveManager(
        authSession: GoogleDriveAuthSession,
        authManager: AuthManager,
        bookmarkDao: ZenithBookmarkDao,
        watchHistoryDao: ZenithWatchHistoryDao,
        settingsDao: ZenithSettingsDao,
        client: HttpClient,
        json: Json,
        appDispatchers: AppDispatchers,
        extensionRepoRepository: ExtensionRepoRepository,
        themeManagerLazy: () -> ThemeManager,
        providerLoaderLazy: () -> ProviderLoader,
    ): GoogleDriveManager {
        val manager =
            GoogleDriveManager(
                authSession = authSession,
                authManager = authManager,
                bookmarkDao = bookmarkDao,
                watchHistoryDao = watchHistoryDao,
                settingsDao = settingsDao,
                httpClient = client,
                json = json,
                appDispatchers = appDispatchers,
                extensionRepoRepository = extensionRepoRepository,
            )
        manager.setThemeSettingsDelegate { themeManagerLazy() }
        manager.setProviderLoader { providerLoaderLazy() }
        return manager
    }

    @Provides
    @AppScope
    public fun providePreferencesDataStore(
        platformContext: PlatformContext,
        applicationScope: CoroutineScope,
    ): androidx.datastore.core.DataStore<com.pilldev.zenith.domain.model.AppPreferences> =
        com.pilldev.zenith.data.preferences.createPreferencesDataStore(
            platformContext = platformContext,
            scope = applicationScope,
        )

    @Provides
    @AppScope
    public fun providePlayerSettingsManager(
        dataStore: androidx.datastore.core.DataStore<com.pilldev.zenith.domain.model.AppPreferences>,
        watchHistoryDao: ZenithWatchHistoryDao,
        themeSettingsDelegate: ThemeSettingsDelegate,
        googleDriveManagerLazy: () -> GoogleDriveManager,
        applicationScope: CoroutineScope,
        appDispatchers: AppDispatchers,
        vapourSynthProber: VapourSynthEnvironmentProber,
    ): PlayerSettingsManager =
        PlayerSettingsManager(
            dataStore = dataStore,
            watchHistoryDao = watchHistoryDao,
            themeSettingsDelegateLazy = { themeSettingsDelegate },
            googleDriveManagerLazy = googleDriveManagerLazy,
            applicationScope = applicationScope,
            appDispatchers = appDispatchers,
            vapourSynthProber = vapourSynthProber,
        )

    @Provides
    @AppScope
    public fun provideDomainAnimeRepository(
        impl: AnimeRepository,
    ): com.pilldev.zenith.domain.repository.AnimeRepository = impl

    @Provides
    @AppScope
    public fun provideCharacterRepository(
        httpClient: HttpClient,
        appDispatchers: AppDispatchers,
        providerRegistry: ProviderRegistry,
        playerSettingsManager: PlayerSettingsManager,
    ): CharacterRepository =
        CharacterRepositoryImpl(
            httpClient = httpClient,
            appDispatchers = appDispatchers,
            providerRegistry = providerRegistry,
            playerSettingsManager = playerSettingsManager,
        )

    @Provides
    @AppScope
    public fun providePersonRepository(
        httpClient: HttpClient,
        appDispatchers: AppDispatchers,
        providerRegistry: ProviderRegistry,
        playerSettingsManager: PlayerSettingsManager,
    ): PersonRepository =
        PersonRepositoryImpl(
            httpClient = httpClient,
            appDispatchers = appDispatchers,
            providerRegistry = providerRegistry,
            playerSettingsManager = playerSettingsManager,
        )

    @Provides
    @AppScope
    public fun provideMangaRepository(
        httpClient: HttpClient,
        appDispatchers: AppDispatchers,
        providerRegistry: ProviderRegistry,
        playerSettingsManager: PlayerSettingsManager,
    ): MangaRepository =
        MangaRepositoryImpl(
            httpClient = httpClient,
            appDispatchers = appDispatchers,
            providerRegistry = providerRegistry,
            playerSettingsManager = playerSettingsManager,
        )

    @Provides
    @AppScope
    public fun provideBookmarkRepository(impl: BookmarkRepositoryImpl): BookmarkRepository = impl

    @Provides
    @AppScope
    public fun providePlayerSettingsRepository(impl: PlayerSettingsManager): PlayerSettingsRepository = impl

    @Provides
    @AppScope
    public fun providePlaybackSettingsRepository(impl: PlayerSettingsRepository): com.pilldev.zenith.domain.repository.PlaybackSettingsRepository = impl

    @Provides
    @AppScope
    public fun provideVideoQualitySettingsRepository(impl: PlayerSettingsRepository): com.pilldev.zenith.domain.repository.VideoQualitySettingsRepository = impl

    @Provides
    @AppScope
    public fun provideAudioSettingsRepository(impl: PlayerSettingsRepository): com.pilldev.zenith.domain.repository.AudioSettingsRepository = impl

    @Provides
    @AppScope
    public fun provideSubtitleSettingsRepository(impl: PlayerSettingsRepository): com.pilldev.zenith.domain.repository.SubtitleSettingsRepository = impl

    @Provides
    @AppScope
    public fun provideNetworkSettingsRepository(impl: PlayerSettingsRepository): com.pilldev.zenith.domain.repository.NetworkSettingsRepository = impl

    @Provides
    @AppScope
    public fun provideAppearanceSettingsRepository(impl: PlayerSettingsRepository): com.pilldev.zenith.domain.repository.AppearanceSettingsRepository = impl

    @Provides
    @AppScope
    public fun provideSourceSettingsRepository(impl: PlayerSettingsRepository): com.pilldev.zenith.domain.repository.SourceSettingsRepository = impl

    @Provides
    @AppScope
    public fun provideFeedbackSettingsRepository(impl: PlayerSettingsRepository): com.pilldev.zenith.domain.repository.FeedbackSettingsRepository = impl

    @Provides
    @AppScope
    public fun provideAuthRepository(impl: AuthManager): AuthRepository = impl

    @Provides
    @AppScope
    public fun provideDriveSyncRepository(impl: GoogleDriveManager): DriveSyncRepository = impl

    @Provides
    @AppScope
    public fun provideAnimeSkipManager(
        impl: AnimeSkipManager,
    ): com.pilldev.zenith.domain.repository.AnimeSkipManager = impl

    @Provides
    @AppScope
    public fun provideAppDispatchers(impl: DefaultAppDispatchers): AppDispatchers = impl

    @Provides
    @AppScope
    public fun provideNetworkDiagnosticsRepository(impl: NetworkDiagnosticsManager): NetworkDiagnosticsRepository = impl

    @Provides
    @AppScope
    public fun provideReportExportRepository(
        impl: DefaultReportExportRepositoryImpl,
    ): ReportExportRepository = impl

    @Provides
    @AppScope
    public fun provideNotificationSettingsRepository(
        impl: NotificationSettingsRepositoryImpl,
    ): NotificationSettingsRepository = impl

    @Provides
    @AppScope
    public fun provideCheckAnimeUpdatesUseCase(
        impl: DefaultCheckAnimeUpdatesUseCase,
    ): CheckAnimeUpdatesUseCase = impl

    @Provides
    @AppScope
    public fun provideResolveEpisodeUrlUseCase(
        repository: com.pilldev.zenith.domain.repository.AnimeRepository,
        torrentEngine: TorrentClient,
        appDispatchers: AppDispatchers,
        httpClient: HttpClient,
        providerRegistry: ProviderRegistry,
        streamExtractorRegistry: StreamExtractorRegistry,
        dynamicStreamProxy: DynamicStreamProxy,
    ): ResolveEpisodeUrlUseCase =
        DefaultResolveEpisodeUrlUseCase(
            repository = repository,
            torrentEngine = torrentEngine,
            appDispatchers = appDispatchers,
            httpClient = httpClient,
            providerRegistry = providerRegistry,
            streamExtractorRegistry = streamExtractorRegistry,
            dynamicStreamProxy = dynamicStreamProxy,
        )

    @Provides
    public fun provideGroupSourcesUseCase(
        playerSettingsManager: PlayerSettingsRepository,
        appDispatchers: AppDispatchers,
        providerRegistry: ProviderRegistry,
    ): GroupSourcesUseCase =
        GroupSourcesUseCase(
            playerSettingsManager = playerSettingsManager,
            appDispatchers = appDispatchers,
            providerRegistry = providerRegistry,
        )

    @Provides
    @AppScope
    public fun provideTorrentSearcher(
        settings: PlayerSettingsRepository,
        providerRegistry: ProviderRegistry,
    ): TorrentSearcher =
        TorrentSearcher(
            settings = settings,
            providerRegistry = providerRegistry,
        )

    @Provides
    @AppScope
    public fun provideProviderRegistry(
        client: HttpClient,
        settings: ProviderSettingsRepository,
    ): ProviderRegistry =
        DefaultProviderRegistry(
            initialProviders = emptyList(),
            client = client,
            settings = settings,
        )

    @Provides
    @AppScope
    public fun provideStreamExtractorRegistry(): StreamExtractorRegistry = DefaultStreamExtractorRegistry(emptyList())

    @Provides
    @AppScope
    public fun provideProviderSettingsRepository(
        impl: DefaultProviderSettingsRepository,
    ): ProviderSettingsRepository = impl

    @Provides
    @AppScope
    public fun provideProviderLoader(
        platformContext: PlatformContext,
        quickJsRuntimePool: QuickJsRuntimePool,
        providerRegistry: ProviderRegistry,
        httpClient: HttpClient,
        appDispatchers: AppDispatchers,
        settingsRepository: ProviderSettingsRepository,
        playerSettingsRepository: PlayerSettingsRepository,
        streamExtractorRegistry: StreamExtractorRegistry,
    ): ProviderLoader =
        DefaultProviderLoader(
            platformContext = platformContext,
            quickJsRuntimePool = quickJsRuntimePool,
            providerRegistry = providerRegistry,
            httpClient = httpClient,
            appDispatchers = appDispatchers,
            settingsRepository = settingsRepository,
            playerSettingsRepository = playerSettingsRepository,
            streamExtractorRegistry = streamExtractorRegistry,
        )

    @Provides
    @AppScope
    public fun provideExtensionRepoRepository(
        impl: DefaultExtensionRepoRepository,
    ): ExtensionRepoRepository = impl

    @Provides
    @AppScope
    public fun provideProviderCatalogRepository(
        impl: DefaultProviderCatalogRepository,
    ): ProviderCatalogRepository = impl

    @Provides
    @AppScope
    public fun provideDownloadRepository(impl: DownloadRepositoryImpl): DownloadRepository = impl

    @Provides
    @AppScope
    public fun provideDomainStorageManager(
        impl: com.pilldev.zenith.data.StorageManager,
    ): StorageManager = impl

    @Provides
    @AppScope
    public fun provideSubtitleRepository(
        impl: CompositeSubtitleRepository,
    ): SubtitleRepository = impl

    @Provides
    @AppScope
    public fun provideMirrorRepository(
        impl: MirrorRepositoryImpl,
    ): MirrorRepository = impl

    @Provides
    @AppScope
    public fun provideBookmarkImportManager(
        impl: BookmarkImportManagerImpl,
    ): BookmarkImportManager = impl

    @Provides
    @AppScope
    public fun provideQuickJsRuntimePool(
        appDispatchers: AppDispatchers,
        applicationScope: CoroutineScope,
    ): QuickJsRuntimePool =
        DefaultQuickJsRuntimePool(
            appDispatchers = appDispatchers,
            coroutineScope = applicationScope,
        )
}
