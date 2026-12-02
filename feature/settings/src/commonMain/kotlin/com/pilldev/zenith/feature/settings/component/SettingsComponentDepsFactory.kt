package com.pilldev.zenith.feature.settings.component

import com.pilldev.zenith.domain.model.ThemeSettingsDelegate
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.DriveSyncRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.ui.system.SystemStatusManager
import me.tatarka.inject.annotations.Inject

/**
 * Dependencies specifically for settings feature components.
 */
public class SettingsComponentDepsFactory
    @Inject
    constructor(
        /** Repository for accessing player and app settings. */
        public val playerSettingsRepository: PlayerSettingsRepository,
        /** Delegate for managing app theme settings. */
        public val themeManager: ThemeSettingsDelegate,
        /** Repository for drive synchronization actions. */
        public val googleDriveManager: DriveSyncRepository,
        /** System and network status manager. */
        public val systemStatusManager: SystemStatusManager,
        /** Diagnostic suite runner for testing all APIs and streams. */
        public val diagnosticSuiteRunner: com.pilldev.zenith.domain.repository.DiagnosticSuiteRunner,
        /** Report export repository for saving diagnostic and test files. */
        public val reportExportRepository: com.pilldev.zenith.domain.repository.ReportExportRepository,
        /** Anime repository for metadata, details, and poster resolutions. */
        public val animeRepository: com.pilldev.zenith.domain.repository.AnimeRepository,
        /** Service for clipboard operations. */
        public val clipboardService: com.pilldev.zenith.domain.service.ClipboardService,
        /** Application Coroutine dispatchers. */
        public val appDispatchers: AppDispatchers,
        /** Repository for notification preferences. */
        public val notificationSettingsRepository: com.pilldev.zenith.domain.repository.NotificationSettingsRepository,
        /** Notification permission and channel manager. */
        public val notificationPermissionManager: com.pilldev.zenith.ui.permission.NotificationPermissionManager,
        /** Provider registry for discovering dynamic and built-in providers. */
        public val providerRegistry: com.pilldev.zenith.domain.repository.ProviderRegistry,
        /** Provider loader for installing, loading and uninstalling plugins. */
        public val providerLoader: com.pilldev.zenith.domain.repository.ProviderLoader,
        /** Repository for managing extension repository URLs. */
        public val extensionRepoRepository: com.pilldev.zenith.domain.repository.ExtensionRepoRepository,
        /** Repository for fetching catalog indexes from repository URLs. */
        public val providerCatalogRepository: com.pilldev.zenith.domain.repository.ProviderCatalogRepository,
        /** Repository for managing provider-specific settings. */
        public val providerSettingsRepository: com.pilldev.zenith.domain.repository.ProviderSettingsRepository,
    )
