package com.pilldev.zenith.feature.settings.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.pushNew
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackHandlerOwner
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.pilldev.zenith.domain.diagnostics.SessionDiagnosticReportFormatter
import com.pilldev.zenith.domain.diagnostics.SessionDiagnosticSnapshot
import com.pilldev.zenith.domain.diagnostics.SessionLogBuffer
import com.pilldev.zenith.domain.model.ThemeSettingsDelegate
import com.pilldev.zenith.domain.repository.DriveSyncRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.feature.settings.store.SettingsStore
import com.pilldev.zenith.feature.settings.store.SettingsStoreFactory
import com.pilldev.zenith.feature.settings.ui.SettingsSection
import com.pilldev.zenith.ui.decompose.asValue
import com.pilldev.zenith.ui.system.SystemStatusManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import me.tatarka.inject.annotations.Assisted
import me.tatarka.inject.annotations.Inject
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Interface representing the settings tab component.
 */
public interface SettingsComponent : BackHandlerOwner {
    /** The state model value. */
    public val models: Value<SettingsStore.State>

    /** Store labels flow. */
    public val labels: Flow<SettingsStore.Label>

    /** Child stack for settings categories. */
    public val childStack: Value<ChildStack<ChildConfig, Child>>

    /** Navigate to specific settings section. */
    public fun onSelectSection(section: SettingsSection)

    /** Pop current settings section back to main list. */
    public fun onBack()

    @Serializable
    public sealed interface ChildConfig {
        @Serializable
        public data object Main : ChildConfig

        @Serializable
        public data class Section(
            val section: SettingsSection
        ) : ChildConfig
    }

    public sealed interface Child {
        public data object Main : Child

        public data class Section(
            val section: SettingsSection
        ) : Child
    }

    /** Repository for accessing player and app settings. */
    public val playerSettingsManager: PlayerSettingsRepository

    /** Delegate for managing app theme settings. */
    public val themeManager: ThemeSettingsDelegate

    /** Repository for drive synchronization actions. */
    public val googleDriveManager: DriveSyncRepository

    /** System and network status manager. */
    public val systemStatusManager: SystemStatusManager

    /** Diagnostic suite runner. */
    public val diagnosticSuiteRunner: com.pilldev.zenith.domain.repository.DiagnosticSuiteRunner

    /** Report export repository for saving files. */
    public val reportExportRepository: com.pilldev.zenith.domain.repository.ReportExportRepository

    /** Anime repository for metadata, details, and poster resolutions. */
    public val animeRepository: com.pilldev.zenith.domain.repository.AnimeRepository

    /** Service for clipboard operations. */
    public val clipboardService: com.pilldev.zenith.domain.service.ClipboardService

    /** Repository for notification preferences. */
    public val notificationSettingsRepository: com.pilldev.zenith.domain.repository.NotificationSettingsRepository

    /** Notification permission and channel manager. */
    public val notificationPermissionManager: com.pilldev.zenith.ui.permission.NotificationPermissionManager

    /** Provider registry for discovering dynamic and built-in providers. */
    public val providerRegistry: com.pilldev.zenith.domain.repository.ProviderRegistry

    /** Provider loader for installing and uninstalling plugins. */
    public val providerLoader: com.pilldev.zenith.domain.repository.ProviderLoader

    /** Repository for managing extension repository URLs. */
    public val extensionRepoRepository: com.pilldev.zenith.domain.repository.ExtensionRepoRepository

    /** Repository for fetching catalog indexes from repository URLs. */
    public val providerCatalogRepository: com.pilldev.zenith.domain.repository.ProviderCatalogRepository

    /** Repository for accessing provider-specific settings. */
    public val providerSettingsRepository: com.pilldev.zenith.domain.repository.ProviderSettingsRepository

    /** Copies text to system clipboard. */
    public fun copyToClipboard(
        text: String,
        label: String = "Zenith"
    )

    /** Builds a sanitized Markdown diagnostic report of current settings and session logs. */
    public fun buildSessionDiagnosticReport(): String

    /** Exports a sanitized Markdown diagnostic report to storage and returns its path or null. */
    public suspend fun exportSessionDiagnosticReport(): String?

    /** Returns configured provider mode ("API", "SCRAPING", etc.). */
    public fun getProviderMode(
        providerId: String,
        defaultMode: String = "API",
    ): String

    /** Observes configured provider mode ("API", "SCRAPING", etc.). */
    public fun observeProviderMode(
        providerId: String,
        defaultMode: String = "API",
    ): Flow<String>

    /** Updates configured provider mode ("API", "SCRAPING", etc.). */
    public fun setProviderMode(
        providerId: String,
        mode: String,
    ) {}

    /** Accepts user intent to store. */
    public fun onIntent(intent: SettingsStore.Intent)
}

/**
 * Default implementation of [SettingsComponent].
 */
public class DefaultSettingsComponent
    @Inject
    constructor(
        @Assisted componentContext: ComponentContext,
        private val storeFactory: SettingsStoreFactory,
        private val deps: SettingsComponentDepsFactory,
    ) : SettingsComponent,
        ComponentContext by componentContext {
        private val store = instanceKeeper.getStore { storeFactory.create() }

        private val navigation = StackNavigation<SettingsComponent.ChildConfig>()

        override val childStack: Value<ChildStack<SettingsComponent.ChildConfig, SettingsComponent.Child>> =
            childStack(
                source = navigation,
                serializer = SettingsComponent.ChildConfig.serializer(),
                initialConfiguration = SettingsComponent.ChildConfig.Main,
                handleBackButton = false,
                childFactory = ::createChild,
            )

        private fun createChild(
            config: SettingsComponent.ChildConfig,
            context: ComponentContext,
        ): SettingsComponent.Child =
            when (config) {
                is SettingsComponent.ChildConfig.Main -> SettingsComponent.Child.Main
                is SettingsComponent.ChildConfig.Section -> SettingsComponent.Child.Section(config.section)
            }

        override fun onSelectSection(section: SettingsSection) {
            navigation.pushNew(SettingsComponent.ChildConfig.Section(section))
        }

        override fun onBack() {
            navigation.pop()
        }

        override val models: Value<SettingsStore.State> = asValue(store, deps.appDispatchers.main)

        override val labels: Flow<SettingsStore.Label> = store.labels

        override val playerSettingsManager: PlayerSettingsRepository
            get() = deps.playerSettingsRepository

        override val themeManager: ThemeSettingsDelegate
            get() = deps.themeManager

        override val googleDriveManager: DriveSyncRepository
            get() = deps.googleDriveManager

        override val systemStatusManager: SystemStatusManager
            get() = deps.systemStatusManager

        override val diagnosticSuiteRunner: com.pilldev.zenith.domain.repository.DiagnosticSuiteRunner
            get() = deps.diagnosticSuiteRunner

        override val reportExportRepository: com.pilldev.zenith.domain.repository.ReportExportRepository
            get() = deps.reportExportRepository

        override val animeRepository: com.pilldev.zenith.domain.repository.AnimeRepository
            get() = deps.animeRepository

        override val clipboardService: com.pilldev.zenith.domain.service.ClipboardService
            get() = deps.clipboardService

        override val notificationSettingsRepository: com.pilldev.zenith.domain.repository.NotificationSettingsRepository
            get() = deps.notificationSettingsRepository

        override val notificationPermissionManager: com.pilldev.zenith.ui.permission.NotificationPermissionManager
            get() = deps.notificationPermissionManager

        override val providerRegistry: com.pilldev.zenith.domain.repository.ProviderRegistry
            get() = deps.providerRegistry

        override val providerLoader: com.pilldev.zenith.domain.repository.ProviderLoader
            get() = deps.providerLoader

        override val extensionRepoRepository: com.pilldev.zenith.domain.repository.ExtensionRepoRepository
            get() = deps.extensionRepoRepository

        override val providerCatalogRepository: com.pilldev.zenith.domain.repository.ProviderCatalogRepository
            get() = deps.providerCatalogRepository

        override val providerSettingsRepository: com.pilldev.zenith.domain.repository.ProviderSettingsRepository
            get() = deps.providerSettingsRepository

        override fun getProviderMode(
            providerId: String,
            defaultMode: String,
        ): String =
            deps.providerSettingsRepository.getSetting(
                com.pilldev.zenith.provider.model
                    .ProviderId(providerId),
                "providerMode",
                defaultMode,
            ) ?: defaultMode

        override fun observeProviderMode(
            providerId: String,
            defaultMode: String,
        ): Flow<String> =
            deps.providerSettingsRepository
                .observeSetting(
                    com.pilldev.zenith.provider.model
                        .ProviderId(providerId),
                    "providerMode",
                    defaultMode,
                ).map { it ?: defaultMode }

        override fun setProviderMode(
            providerId: String,
            mode: String,
        ) {
            deps.providerSettingsRepository.setSetting(
                com.pilldev.zenith.provider.model
                    .ProviderId(providerId),
                "providerMode",
                mode,
            )
        }

        override fun copyToClipboard(
            text: String,
            label: String,
        ) {
            deps.clipboardService.copyText(text, label)
        }

        override fun buildSessionDiagnosticReport(): String {
            val settings = deps.playerSettingsRepository
            return SessionDiagnosticReportFormatter.format(
                SessionDiagnosticSnapshot(
                    platformName = "KMP",
                    isDebug = deps.systemStatusManager.isDebug,
                    metadataProviderId = settings.metadataProvider.value,
                    activeStreamingProviders = settings.activeStreamingSources.value.sorted(),
                    activeTorrentProviders = settings.activeTorrentSources.value.sorted(),
                    registeredProviderIds =
                        deps.providerRegistry.providers.value
                            .map { it.manifest.id.value },
                    hwdecMode = settings.decoderType.value,
                    gpuNext = settings.useGpuNext.value,
                    useVulkan = settings.useVulkan.value,
                    upscaleShader = "${settings.anime4kType.value}/${settings.anime4kMode.value}",
                    debandEnabled = settings.debandingEnabled.value,
                    audioNormEnabled = settings.volumeNormalization.value,
                    logs = SessionLogBuffer.shared.snapshot(),
                ),
            )
        }

        @OptIn(ExperimentalTime::class)
        override suspend fun exportSessionDiagnosticReport(): String? {
            val report = buildSessionDiagnosticReport()
            val timestamp = Clock.System.now().toEpochMilliseconds()
            return withContext(deps.appDispatchers.io) {
                deps.reportExportRepository.exportReport(
                    fileName = "zenith-session-report-$timestamp.md",
                    content = report,
                    mimeType = "text/markdown",
                )
            }
        }

        public override fun onIntent(intent: SettingsStore.Intent) {
            store.accept(intent)
        }
    }
